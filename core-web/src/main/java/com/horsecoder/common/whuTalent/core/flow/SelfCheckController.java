package com.horsecoder.common.whuTalent.core.flow;

import com.horsecoder.common.status.Status;
import com.horsecoder.common.whuTalent.core.flow.bridge.SkillPaths;
import com.horsecoder.common.whuTalent.core.flow.codegen.CompileResult;
import com.horsecoder.common.whuTalent.core.flow.codegen.DynamicTaskLoader;
import com.horsecoder.common.whuTalent.core.flow.codegen.JavaTaskCompiler;
import com.horsecoder.common.whuTalent.core.flow.codegen.selftest.SelfCheckSources;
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
