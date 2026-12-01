package com.horsecoder.common.whuTalent.core.flow;

import com.horsecoder.common.status.Status;
import com.horsecoder.common.whuTalent.core.flow.bridge.SkillPaths;
import com.horsecoder.common.whuTalent.core.flow.codegen.CompileResult;
import com.horsecoder.common.whuTalent.core.flow.codegen.DynamicTaskLoader;
import com.horsecoder.common.whuTalent.core.flow.codegen.JavaTaskCompiler;
import com.horsecoder.common.whuTalent.core.flow.codegen.selftest.SelfCheckSources;
import com.horsecoder.common.whuTalent.core.flow.codegen.catalog.SkillMethodCatalog;
import com.horsecoder.common.whuTalent.core.flow.experience.AntiPatternCard;
import com.horsecoder.common.whuTalent.core.flow.experience.ExperienceCard;
import com.horsecoder.common.whuTalent.core.flow.experience.ExperienceRetriever;
import com.horsecoder.common.whuTalent.core.flow.experience.ExperienceStore;
import com.horsecoder.common.whuTalent.core.flow.llm.LlmClient;
import com.horsecoder.common.whuTalent.core.flow.llm.LlmException;
import com.horsecoder.common.whuTalent.core.flow.llm.LlmProperties;
import com.horsecoder.common.whuTalent.core.flow.llm.PromptBuilder;
import com.horsecoder.common.whuTalent.core.flow.Skill.code.FlowCodeSkillPdfExcelDiffPdf;
import com.horsecoder.common.whuTalent.core.flow.Skill.code.tools.ToolClassifyDocs;
import com.horsecoder.common.whuTalent.core.flow.Skill.code.tools.ToolPptxEmbed;
import com.horsecoder.common.whuTalent.core.flow.Skill.code.tools.ToolTableDiff;
import com.horsecoder.common.whuTalent.core.flow.report.ChainReport;
import com.horsecoder.common.whuTalent.core.flow.task.TaskOrchestration;
import com.horsecoder.common.whuTalent.core.flow.task.TaskRegistry;
import com.horsecoder.common.whuTalent.core.flow.task.selftest.SelfCheckDynTask;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.RestController;

import javax.tools.ToolProvider;
import java.io.File;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 分阶段自检接口。
 * <p>
 * 每个阶段提供一个可执行的验收：{@code GET /api/engine/selfcheck?stage=N}，
 * 返回结构化的检查项列表，{@code failed == 0} 即通过。
 * <p>
 * 阶段是<b>累计</b>的：stage=2 会同时跑 stage=1 的检查，便于回归。
 * <ul>
 *   <li>stage=1 动态注册</li>
 *   <li>stage=2 编译与加载</li>
 *   <li>stage=3 源码安全校验</li>
 *   <li>stage=4 工具包装与方法清单</li>
 *   <li>stage=5 经验库</li>
 *   <li>stage=6 LLM 接入</li>
 *   <li>stage=7 自动修复</li>
 * </ul>
 */
@Api(value = "selfcheck", tags = "分阶段自检")
@RestController
@RequestMapping("api/engine/selfcheck")
public class SelfCheckController {

    private static final String DYN_TASK_NAME = "selfcheck-dyn-task";

    @Autowired
    private TaskRegistry taskRegistry;

    @Autowired
    private ExperienceStore experienceStore;

    @Autowired
    private ExperienceRetriever experienceRetriever;

    @Autowired
    private LlmProperties llmProperties;

    @Autowired
    private LlmClient llmClient;

    @Autowired
    private PromptBuilder promptBuilder;

    private final JavaTaskCompiler compiler = new JavaTaskCompiler();
    private final DynamicTaskLoader loader = new DynamicTaskLoader();

    @ApiOperation(value = "分阶段自检", notes = "返回检查项列表，failed==0 表示该阶段通过")
    @RequestMapping(value = "", method = RequestMethod.GET)
    @ResponseBody
    public Map<String, Object> check(@RequestParam(value = "stage", defaultValue = "1") int stage) {
        List<Map<String, Object>> checks = new ArrayList<Map<String, Object>>();
        if (stage >= 1) {
            checks.addAll(stage1());
        }
        if (stage >= 2) {
            checks.addAll(stage2());
        }
        if (stage >= 4) {
            checks.addAll(stage4());
        }
        if (stage >= 5) {
            checks.addAll(stage5());
        }
        if (stage >= 6) {
            checks.addAll(stage6());
        }
        // stage 3~7 在各自阶段实现后追加

        int passed = 0;
        int failed = 0;
        for (Map<String, Object> c : checks) {
            if (Boolean.TRUE.equals(c.get("pass"))) {
                passed++;
            } else {
                failed++;
            }
        }

        Map<String, Object> data = new LinkedHashMap<String, Object>();
        data.put("stage", stage);
        data.put("passed", passed);
        data.put("failed", failed);
        data.put("ok", failed == 0);
        data.put("checks", checks);
        return Status.successBuilder().addDataValue(data).map();
    }

    // ==================== 阶段 1：动态注册 ====================

    private List<Map<String, Object>> stage1() {
        List<Map<String, Object>> list = new ArrayList<Map<String, Object>>();

        // 1.1 静态任务未受影响
        Collection<TaskOrchestration> all = taskRegistry.all();
        boolean hasCore = taskRegistry.get("court-form-filling") != null;
        boolean countOk = all.size() >= 8;
        add(list, "静态任务未受影响", countOk && hasCore,
                "任务总数=" + all.size() + "，court-form-filling 存在=" + hasCore);

        // 1.2 运行期注册
        taskRegistry.register(new SelfCheckDynTask(DYN_TASK_NAME));
        boolean registered = taskRegistry.get(DYN_TASK_NAME) != null
                && taskRegistry.names().contains(DYN_TASK_NAME)
                && taskRegistry.isDynamic(DYN_TASK_NAME);
        add(list, "运行期可注册新任务", registered,
                "isDynamic=" + taskRegistry.isDynamic(DYN_TASK_NAME)
                        + "，names 含该任务=" + taskRegistry.names().contains(DYN_TASK_NAME));

        // 1.3 动态任务可执行出报告
        String verdict = null;
        int nodes = -1;
        String error = null;
        try {
            TaskOrchestration dyn = taskRegistry.get(DYN_TASK_NAME);
            ChainReport report = dyn.run();
            verdict = report.getVerdict();
            nodes = report.getTotalNodes();
        } catch (Exception e) {
            error = e.getClass().getSimpleName() + ": " + e.getMessage();
        }
        add(list, "新任务可执行出报告",
                "passed".equals(verdict) && nodes >= 1,
                "verdict=" + verdict + "，nodes=" + nodes + (error == null ? "" : "，error=" + error));

        // 1.4 注销后不再可见（清理，保证自检可重复执行）
        taskRegistry.unregister(DYN_TASK_NAME);
        add(list, "动态任务可注销", taskRegistry.get(DYN_TASK_NAME) == null,
                "注销后 get 返回 null=" + (taskRegistry.get(DYN_TASK_NAME) == null));

        return list;
    }

    // ==================== 阶段 2：编译与加载 ====================

    private List<Map<String, Object>> stage2() {
        List<Map<String, Object>> list = new ArrayList<Map<String, Object>>();
        File workDir = new File(new File(SkillPaths.root(), "generated"), "selfcheck-stage2");

        // 2.1 JDK 编译器可用
        boolean hasCompiler = ToolProvider.getSystemJavaCompiler() != null;
        add(list, "JDK 编译器可用", hasCompiler,
                hasCompiler ? "ToolProvider.getSystemJavaCompiler() 不为空"
                        : "为 null：当前是 JRE 运行，请用 JDK 启动");

        // 2.2 合法源码编译成功
        CompileResult ok = compiler.compile(
                SelfCheckSources.VALID_CLASS_NAME, SelfCheckSources.VALID_SOURCE, workDir);
        add(list, "合法源码编译成功", ok.isOk(), ok.brief());

        // 2.3 编译产物可加载为任务
        TaskOrchestration loaded = null;
        String loadError = null;
        try {
            loaded = loader.load(ok.getClassDir(), SelfCheckSources.VALID_CLASS_NAME);
        } catch (Exception e) {
            loadError = e.getClass().getSimpleName() + ": " + e.getMessage();
        }
        add(list, "编译产物可加载为任务", loaded != null,
                loaded != null ? ("实例: " + loaded.getClass().getName() + "，name=" + loaded.name())
                        : ("加载失败: " + loadError));

        // 2.4 注册后可执行出报告
        String verdict = null;
        int nodes = -1;
        String runError = null;
        if (loaded != null) {
            taskRegistry.register(loaded);
            try {
                ChainReport report = loaded.run();
                verdict = report.getVerdict();
                nodes = report.getTotalNodes();
            } catch (Exception e) {
                runError = e.getClass().getSimpleName() + ": " + e.getMessage();
            }
            taskRegistry.unregister(loaded.name());
        }
        add(list, "编译出的任务可执行出报告",
                "passed".equals(verdict) && nodes >= 1,
                "verdict=" + verdict + "，nodes=" + nodes
                        + (runError == null ? "" : "，error=" + runError));

        // 2.5 非法源码编译失败且能定位行号
        CompileResult broken = compiler.compile(
                SelfCheckSources.BROKEN_CLASS_NAME, SelfCheckSources.BROKEN_SOURCE, workDir);
        boolean located = !broken.isOk()
                && broken.getDiagnostics() != null
                && broken.getDiagnostics().contains("第 3 行");
        add(list, "非法源码报错并定位行号", located,
                "ok=" + broken.isOk() + "，诊断=" + safe(broken.getDiagnostics()));

        return list;
    }

    // ==================== 阶段 4：工具包装与方法清单 ====================

    private List<Map<String, Object>> stage4() {
        List<Map<String, Object>> list = new ArrayList<Map<String, Object>>();
        File work = new File(new File(SkillPaths.root(), "generated"), "selfcheck-stage4");
        work.mkdirs();

        // 4.1 清单条目完整
        List<Map<String, Object>> catalog = SkillMethodCatalog.all();
        boolean complete = catalog.size() >= 13;
        for (Map<String, Object> e : catalog) {
            if (e.get("id") == null || e.get("className") == null
                    || e.get("method") == null || e.get("params") == null) {
                complete = false;
                break;
            }
        }
        add(list, "方法清单完整", complete, "条目数=" + catalog.size());

        // 4.2 清单里的类与方法真实存在（反射校验，防止清单写错）
        List<String> missing = new ArrayList<String>();
        for (Map<String, Object> e : catalog) {
            String method = String.valueOf(e.get("method"));
            int argc = ((List<?>) e.get("params")).size();
            List<String> classes = new ArrayList<String>();
            classes.add(String.valueOf(e.get("className")));
            Object variants = e.get("variants");
            if (variants instanceof List) {
                for (Object v : (List<?>) variants) {
                    classes.add(String.valueOf(v));
                }
            }
            for (String cn : classes) {
                try {
                    Class<?> c = Class.forName(cn);
                    boolean found = false;
                    for (java.lang.reflect.Method m : c.getMethods()) {
                        if (m.getName().equals(method) && m.getParameterCount() == argc) {
                            found = true;
                            break;
                        }
                    }
                    if (!found) {
                        missing.add(cn + "." + method + "(" + argc + " 个参数)");
                    }
                } catch (ClassNotFoundException ex) {
                    missing.add(cn + "（类不存在）");
                }
            }
        }
        add(list, "清单里的类与方法真实存在", missing.isEmpty(),
                missing.isEmpty() ? "全部可解析" : "缺失: " + missing);

        // 4.3 ToolTableDiff 可执行
        String tableSummary = null;
        String tableError = null;
        try {
            String pdf = new File(SkillPaths.root(), "samples/pdf-excel-diff/old_records.pdf").getAbsolutePath();
            String xlsx = new File(SkillPaths.root(), "samples/pdf-excel-diff/current.xlsx").getAbsolutePath();
            String tables = new File(work, "tables.json").getAbsolutePath();
            String diff = new File(work, "diff.json").getAbsolutePath();
            FlowCodeSkillPdfExcelDiffPdf.extractTables(pdf, tables);
            tableSummary = ToolTableDiff.compare(tables, xlsx, diff);
        } catch (Exception e) {
            tableError = e.getClass().getSimpleName() + ": " + e.getMessage();
        }
        add(list, "ToolTableDiff 可执行",
                tableSummary != null && tableSummary.contains("删除"),
                tableError == null ? ("summary=" + tableSummary) : ("error=" + tableError));

        // 4.4 ToolPptxEmbed 提取 + 回写
        String embedInfo = null;
        String embedError = null;
        try {
            String pptx = new File(SkillPaths.root(),
                    "dataset/environment/exceltable-in-ppt/input.pptx").getAbsolutePath();
            String embedDir = new File(work, "embedded").getAbsolutePath();
            String outPptx = new File(work, "input-updated.pptx").getAbsolutePath();
            String xlsx = ToolPptxEmbed.extract(pptx, embedDir);
            String written = ToolPptxEmbed.replace(pptx, xlsx, outPptx);
            embedInfo = "提取=" + new File(xlsx).getName() + "，回写=" + new File(written).getName()
                    + "，大小=" + (new File(written).length() / 1024) + "KB";
            if (!new File(written).isFile()) {
                embedError = "回写文件不存在";
            }
        } catch (Exception e) {
            embedError = e.getClass().getSimpleName() + ": " + e.getMessage();
        }
        add(list, "ToolPptxEmbed 可执行", embedError == null, embedError == null ? embedInfo : ("error=" + embedError));

        // 4.5 ToolClassifyDocs 可执行
        String classifyInfo = null;
        String classifyError = null;
        try {
            String src = new File(SkillPaths.root(), "samples/organize-messy-files").getAbsolutePath();
            String out = new File(work, "classified").getAbsolutePath();
            ToolClassifyDocs.organize(src, out);
            File[] dirs = new File(out).listFiles();
            int topicDirs = 0;
            int files = 0;
            if (dirs != null) {
                for (File d : dirs) {
                    if (d.isDirectory()) {
                        topicDirs++;
                        File[] fs = d.listFiles();
                        files += fs == null ? 0 : fs.length;
                    }
                }
            }
            classifyInfo = "主题目录=" + topicDirs + "，归档文件=" + files;
            if (topicDirs < 5) {
                classifyError = "主题目录少于 5 个";
            }
        } catch (Exception e) {
            classifyError = e.getClass().getSimpleName() + ": " + e.getMessage();
        }
        add(list, "ToolClassifyDocs 可执行", classifyError == null,
                classifyError == null ? classifyInfo : ("error=" + classifyError));

        return list;
    }

    // ==================== 阶段 5：经验库 ====================

    private List<Map<String, Object>> stage5() {
        List<Map<String, Object>> list = new ArrayList<Map<String, Object>>();
        List<ExperienceCard> patterns = experienceStore.getPatterns();
        List<AntiPatternCard> antis = experienceStore.getAntiPatterns();

        // 5.1 数量
        add(list, "经验库数量达标",
                patterns.size() >= 6 && antis.size() >= 4,
                "正例=" + patterns.size() + "，反例=" + antis.size()
                        + (experienceStore.getLastError().isEmpty() ? "" : "，加载错误=" + experienceStore.getLastError()));

        // 5.2 字段完整
        List<String> incomplete = new ArrayList<String>();
        for (ExperienceCard c : patterns) {
            if (c.getId() == null || c.getTitle() == null || c.getSteps().isEmpty()
                    || c.getKeywords().isEmpty()) {
                incomplete.add("正例:" + c.getId());
            }
        }
        for (AntiPatternCard c : antis) {
            if (c.getId() == null || c.getFindingCategory() == null || c.getCauses().isEmpty()) {
                incomplete.add("反例:" + c.getId());
            }
        }
        add(list, "卡片字段完整", incomplete.isEmpty(),
                incomplete.isEmpty() ? "全部完整" : "不完整: " + incomplete);

        // 5.3 正例步骤引用的方法都在方法清单里
        java.util.Set<String> known = new java.util.HashSet<String>();
        for (Map<String, Object> e : SkillMethodCatalog.all()) {
            known.add(String.valueOf(e.get("id")));
        }
        List<String> unknownOps = new ArrayList<String>();
        for (ExperienceCard c : patterns) {
            for (ExperienceCard.Step s : c.getSteps()) {
                String op = s.getOp();
                if (op != null && op.contains(".") && !known.contains(op)) {
                    unknownOps.add(c.getId() + " -> " + op);
                }
            }
        }
        add(list, "正例步骤都在方法清单中", unknownOps.isEmpty(),
                unknownOps.isEmpty() ? "全部可解析" : "未知方法: " + unknownOps);

        // 5.4 检索排序：PDF+Excel 比对需求应命中 exp-pdf-excel-diff
        String req = "帮我把旧的员工名单 PDF 和现在 Excel 对比，找出谁被删了、谁的工资改了";
        List<ExperienceCard> hit = experienceRetriever.topPatterns(req, 1);
        String topId = hit.isEmpty() ? null : hit.get(0).getId();
        add(list, "正例检索命中正确", "exp-pdf-excel-diff".equals(topId),
                "top1=" + topId + "，命中数=" + experienceRetriever.topPatterns(req, 3).size());

        // 5.5 反例检索：错误描述应命中反例
        String errReq = "报告说输入文件不存在";
        List<AntiPatternCard> antiHit = experienceRetriever.topAntiPatterns(errReq, 1);
        String antiId = antiHit.isEmpty() ? null : antiHit.get(0).getId();
        add(list, "反例检索命中正确", "anti-input-missing".equals(antiId),
                "top1=" + antiId);

        // 5.6 热加载后数量不变
        int p0 = patterns.size();
        int a0 = antis.size();
        experienceStore.reload();
        boolean stable = experienceStore.getPatterns().size() == p0
                && experienceStore.getAntiPatterns().size() == a0;
        add(list, "热加载可用且稳定", stable,
                "重载前 " + p0 + "/" + a0 + "，重载后 "
                        + experienceStore.getPatterns().size() + "/" + experienceStore.getAntiPatterns().size());

        return list;
    }

    // ==================== 阶段 6：LLM 接入 ====================

    private List<Map<String, Object>> stage6() {
        List<Map<String, Object>> list = new ArrayList<Map<String, Object>>();

        // 6.1 配置已加载
        add(list, "大模型配置已加载", llmProperties.isConfigured(),
                "base-url=" + safe(llmProperties.getBaseUrl())
                        + "，model=" + safe(llmProperties.getModel())
                        + "，密钥=" + (llmProperties.hasApiKey() ? "已配置" : "未配置（无法真实调用）"));

        // 6.2 提示词段落完整
        PromptBuilder.Prompt prompt = promptBuilder.build(
                "帮我把旧的员工名单 PDF 和现在 Excel 对比，找出谁被删了、谁的工资改了",
                "AutoTaskPreview", "auto-preview");
        String text = prompt.getSystem() + "\n" + prompt.getUser();
        List<String> missing = new ArrayList<String>();
        String[] sections = {"通用规则", "可调用方法清单", "输出要求", "Java 模板骨架",
                "可用输入文件", "参考经验", "需要避免的错误", "用户需求"};
        for (String s : sections) {
            if (!text.contains(s)) {
                missing.add(s);
            }
        }
        add(list, "提示词段落完整", missing.isEmpty(),
                missing.isEmpty() ? "8 个段落齐全，总长=" + prompt.length()
                        : "缺少段落: " + missing);

        // 6.3 经验已注入
        boolean injected = prompt.getPatternCount() >= 1 && prompt.getAntiPatternCount() >= 2;
        add(list, "经验已注入提示词", injected,
                "正例=" + prompt.getPatternCount() + " 张，反例=" + prompt.getAntiPatternCount() + " 张");

        // 6.4 类名与任务名出现在提示词中
        add(list, "类名与任务名已注入",
                text.contains("AutoTaskPreview") && text.contains("auto-preview"),
                "类名出现=" + text.contains("AutoTaskPreview") + "，任务名出现=" + text.contains("auto-preview"));

        // 6.5 提示词长度可控
        add(list, "提示词长度可控", prompt.length() <= 20000,
                prompt.length() + " 字符（上限 20000）");

        // 6.6 未配置密钥时给出明确错误，而不是空指针
        if (!llmProperties.hasApiKey()) {
            try {
                llmClient.chat("system", "user");
                add(list, "缺密钥时报错明确", false, "未配置密钥却调用成功了（不应该）");
            } catch (LlmException e) {
                add(list, "缺密钥时报错明确", e.getMessage() != null && e.getMessage().contains("LLM_API_KEY"),
                        e.getMessage());
            } catch (Exception e) {
                add(list, "缺密钥时报错明确", false, "抛出了非预期异常: " + e.getClass().getSimpleName());
            }
        } else {
            add(list, "缺密钥时报错明确", true, "密钥已配置，跳过该检查");
        }

        return list;
    }

    // ==================== 工具 ====================

    private static void add(List<Map<String, Object>> list, String name, boolean pass, String detail) {
        Map<String, Object> m = new LinkedHashMap<String, Object>();
        m.put("name", name);
        m.put("pass", pass);
        m.put("detail", detail);
        list.add(m);
    }

    private static String safe(String s) {
        if (s == null) {
            return "";
        }
        String t = s.replace("\n", " | ").trim();
        return t.length() <= 160 ? t : t.substring(0, 160) + "...";
    }
}
