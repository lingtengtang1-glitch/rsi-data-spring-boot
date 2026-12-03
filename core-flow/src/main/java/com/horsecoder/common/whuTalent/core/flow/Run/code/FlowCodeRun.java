package com.horsecoder.common.whuTalent.core.flow.Run.code;

import cc.eamon.open.flow.config.builder.flow.FlowConfigBuilder;
import cc.eamon.open.flow.config.flow.FlowConfig;
import cc.eamon.open.flow.config.flow.node.FlowParamConfig;
import cc.eamon.open.flow.config.flow.node.FlowResultConfig;
import cc.eamon.open.flow.core.FlowEngine;
import cc.eamon.open.flow.core.stereotype.Flow;
import cc.eamon.open.flow.spring.FlowComponent;
import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.horsecoder.common.whuTalent.core.flow.AppContext;
import com.horsecoder.common.whuTalent.core.flow.bridge.SkillPaths;
import com.horsecoder.common.whuTalent.core.flow.llm.LlmClient;
import com.horsecoder.common.whuTalent.core.flow.report.ChainReport;
import com.horsecoder.common.whuTalent.core.flow.report.ReportRenderer;
import com.horsecoder.common.whuTalent.core.flow.task.TaskOrchestration;
import com.horsecoder.common.whuTalent.core.flow.task.TaskRegistry;

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Map;

/**
 * 运行入口（FLOW_RUN）。
 * <p>
 * 两条路径：
 * <ol>
 *   <li><b>人工编排</b>：structure 里带 {@code taskName} → 直接跑 {@link TaskOrchestration}（保持旧行为）</li>
 *   <li><b>LLM 生成编排</b>：structure 里带 {@code requirement} →
 *       取示例 flow → 检索技能 → 调模型生成 flow JSON → {@code addFlow} 注册 → 运行取结果</li>
 * </ol>
 * 与视频里的流程一致：示例 → 需求 → 检索 → 生成 → 注册 → 运行 → 取结果。
 */
@FlowComponent
public class FlowCodeRun {

    private static final String PREFIX = "@com.horsecoder.common.whuTalent.skillTesting.core/";
    private static final String RETRIEVE_FLOW = PREFIX + "FLOW_RETRIEVE";
    private static final String EXAMPLE_FLOW = PREFIX + "FLOW_OP_CHAIN_V2";

    @Flow("FLOW_CODE_RUN")
    public void flowCodeRun(String structure) {
        String result;
        long start = System.currentTimeMillis();
        try {
            System.out.println("[FLOW_RUN] 收到请求，structure=" + brief(structure));
            JSONObject input = parse(structure);

            String taskName = findTaskName(input);
            TaskRegistry registry = TaskRegistry.getInstance();
            if (taskName != null && registry != null && registry.get(taskName) != null) {
                System.out.println("[FLOW_RUN] 走人工编排: " + taskName);
                ChainReport report = registry.get(taskName).run();
                result = ReportRenderer.toJson(report);
                System.out.println("[FLOW_RUN] 完成，结论=" + report.getVerdict()
                        + "，耗时 " + (System.currentTimeMillis() - start) + "ms");
                printReport(report);
            } else {
                String requirement = input.getString("requirement");
                String existingFlowId = input.getString("flowId");
                if (existingFlowId != null && FlowEngine.instance().getFlows().containsKey(existingFlowId)) {
                    result = runExisting(input, existingFlowId, start);
                } else if (requirement == null || requirement.trim().isEmpty()) {
                    result = err("请提供 requirement（自然语言需求）或 taskName（已有任务）");
                } else {
                    result = generateAndRun(input, requirement, start);
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
            result = err("运行失败: " + e.getClass().getSimpleName() + ": " + e.getMessage());
        }
        FlowEngine.instance().register("result", result);
    }

    /** 直接运行一个已注册的流程（例如上一轮生成的） */
    private String runExisting(JSONObject input, String flowId, long start) {
        JSONObject out = new JSONObject(true);
        try {
            FlowConfig flow = FlowEngine.instance().getFlows().get(flowId);
            Map<String, Object> params = collectParams(input, flow, flowId.substring(flowId.lastIndexOf('/') + 1));
            JSONObject given = input.getJSONObject("params");
            if (given != null) {
                for (String k : given.keySet()) {
                    params.put(k, given.get(k));
                }
            }
            FlowEngine engine = FlowEngine.instance();
            for (Map.Entry<String, Object> e : params.entrySet()) {
                engine.register(e.getKey(), e.getValue());
            }
            String resultName = firstResultName(flow);
            Object result = engine.run(flowId).retrieve(resultName);
            out.put("ok", true);
            out.put("flowId", flowId);
            out.put("params", params);
            out.put("result", result);
            out.put("elapsedMs", System.currentTimeMillis() - start);
        } catch (Exception e) {
            out.put("ok", false);
            out.put("flowId", flowId);
            out.put("error", e.getClass().getSimpleName() + ": " + e.getMessage());
            out.put("elapsedMs", System.currentTimeMillis() - start);
        }
        return out.toJSONString();
    }

    // ==================== 生成并运行 ====================

    private String generateAndRun(JSONObject input, String requirement, long start) {
        JSONObject out = new JSONObject(true);
        try {
            String stamp = new SimpleDateFormat("yyyyMMdd_HHmmss").format(new Date());
            String shortId = "FLOW_GEN_" + stamp;
            String flowId = PREFIX + shortId;

            // 1. 取示例
            FlowConfig example = FlowEngine.instance().getFlows().get(EXAMPLE_FLOW);
            if (example == null) {
                return err("找不到示例流程: " + EXAMPLE_FLOW);
            }
            String exampleJson = FlowConfigBuilder.toJSONString(example);

            // 2. 检索技能（走引擎）
            String skills = String.valueOf(FlowEngine.instance()
                    .register("structure", input.toJSONString())
                    .run(RETRIEVE_FLOW)
                    .retrieve("skills"));

            // 3. 拼提示词
            String prompt = buildPrompt(exampleJson, requirement, skills, flowId, shortId);
            System.out.println("[FLOW_RUN] 提示词长度=" + prompt.length()
                    + "，技能清单行数=" + countLines(skills));

            // 4. 调模型
            LlmClient llm = AppContext.getBean(LlmClient.class);
            String flowJson = llm.chat(SYSTEM_PROMPT, prompt);
            System.out.println("[FLOW_RUN] 模型返回 " + (flowJson == null ? 0 : flowJson.length()) + " 字符");

            // 5. 校验 + 注册
            FlowConfig generated = JSON.parseObject(flowJson, FlowConfig.class);
            if (generated == null || generated.getNodes() == null || generated.getNodes().isEmpty()) {
                return err("模型生成的 flow 不合法（没有节点）: " + brief(flowJson));
            }
            java.util.Set<String> knownRefs = FlowEngine.instance().getFlows().keySet();
            List<String> badRefs = new java.util.ArrayList<String>();
            for (cc.eamon.open.flow.config.flow.FlowNodeConfig n : generated.getNodes()) {
                String ref = n.getReference();
                if (ref == null || !knownRefs.contains(ref)) {
                    badRefs.add(String.valueOf(ref));
                } else if (!"flow".equals(n.getType())) {
                    n.setType("flow");
                }
            }
            if (!badRefs.isEmpty()) {
                return err("模型引用了不存在的技能: " + badRefs + "（可用技能见日志）");
            }
            generated.setId(flowId);
            generated.setName(shortId);
            if (generated.getTitle() == null) {
                generated.setTitle(requirement);
            }
            FlowEngine.instance().addFlow(JSON.toJSONString(generated));
            boolean holderReady = cc.eamon.open.flow.core.context.initializer.InitializerEnums
                    .getFlowHolder(flowId) != null;
            System.out.println("[FLOW_RUN] 已注册 " + flowId + "，当前流程数="
                    + FlowEngine.instance().getFlows().size() + "，执行器就绪=" + holderReady);
            if (!holderReady) {
                return err("流程注册后没有生成执行器（节点 reference 解析失败）: " + brief(flowJson));
            }
            // 落盘，供前端画流程图 / 重启恢复
            try {
                com.horsecoder.common.whuTalent.core.flow.codegen.GeneratedFlowStore store =
                        AppContext.getBean(com.horsecoder.common.whuTalent.core.flow.codegen.GeneratedFlowStore.class);
                store.save(flowId, JSON.toJSONString(generated));
                store.saveMeta(flowId, requirement);
            } catch (Exception e) {
                System.out.println("[FLOW_RUN] 保存流程失败: " + e.getMessage());
            }

            // 6. 返回（不在本次调用里嵌套运行：嵌套会覆盖外层 flow 的 scope，导致外层取不到结果）
            Map<String, Object> params = collectParams(input, generated, shortId);
            flowJson = JSON.toJSONString(generated);
            out.put("ok", true);
            out.put("flowId", flowId);
            out.put("flowJson", flowJson);
            out.put("params", params);
            out.put("resultName", firstResultName(generated));
            out.put("skillsCount", countLines(skills));
            out.put("promptLength", prompt.length());
            out.put("elapsedMs", System.currentTimeMillis() - start);
            System.out.println("[FLOW_RUN] 生成完成，已注册 " + flowId + "，等待运行");
        } catch (Exception e) {
            e.printStackTrace();
            out.put("ok", false);
            out.put("error", e.getClass().getSimpleName() + ": " + e.getMessage());
            out.put("elapsedMs", System.currentTimeMillis() - start);
        }
        return out.toJSONString();
    }

    /** 收集运行参数：用户给的优先，缺的按参数名给默认样例文件 */
    private Map<String, Object> collectParams(JSONObject input, FlowConfig flow, String stamp) {
        Map<String, Object> params = new java.util.LinkedHashMap<String, Object>();
        File work = new File(new File(SkillPaths.root(), "reports"), "flow-" + stamp);
        work.mkdirs();
        JSONObject given = input.getJSONObject("params");
        List<FlowParamConfig> declared = flow.getParams();
        if (declared != null) {
            for (FlowParamConfig p : declared) {
                String name = p.getName();
                Object value = given != null && given.containsKey(name) ? given.get(name) : defaultFor(name, work);
                params.put(name, value);
            }
        }
        return params;
    }

    private Object defaultFor(String name, File work) {
        String n = name == null ? "" : name;
        if ("pdfPath".equals(n)) {
            return new File(SkillPaths.root(), "samples/pdf-excel-diff/old_records.pdf").getAbsolutePath();
        }
        if ("xlsxPath".equals(n)) {
            return new File(SkillPaths.root(), "samples/pdf-excel-diff/current.xlsx").getAbsolutePath();
        }
        if ("pptx".equals(n) || "pptxPath".equals(n)) {
            return new File(SkillPaths.root(), "dataset/environment/exceltable-in-ppt/input.pptx").getAbsolutePath();
        }
        if ("docxPath".equals(n)) {
            return new File(SkillPaths.root(), "samples/sample.docx").getAbsolutePath();
        }
        if ("srcDir".equals(n)) {
            return new File(SkillPaths.root(), "samples/organize-messy-files").getAbsolutePath();
        }
        if ("sex".equals(n)) {
            return "M";
        }
        if ("bodyweightKg".equals(n)) {
            return "83";
        }
        if ("totalKg".equals(n)) {
            return "600";
        }
        return new File(work, n).getAbsolutePath();
    }

    private String firstResultName(FlowConfig flow) {
        List<FlowResultConfig> results = flow.getResults();
        if (results != null && !results.isEmpty() && results.get(0).getName() != null) {
            return results.get(0).getName();
        }
        return "result";
    }

    // ==================== 提示词 ====================

    private static final String SYSTEM_PROMPT =
            "你是一个流程编排器。你只能输出一个 JSON 对象，不能输出解释或 markdown 代码块。\n"
            + "JSON 结构必须与示例完全一致，字段包括：id,name,type,title,description,params,results,nodes,routes。\n"
            + "规则：\n"
            + "1) type 固定为 \"flow\"；\n"
            + "2) 每个 node 的 type 必须是 \"flow\"，reference 必须是技能清单第一列的流程 id（形如 @.../FLOW_OP_...）；\n"
            + "3) 连线靠参数名：下游节点 param 的 name 必须等于上游节点 result 的 name（或 flow 的 param 名）；\n"
            + "4) 只使用清单里存在的技能，不要发明新的 reference；\n"
            + "5) routes 从 start 开始、到 end 结束，形如 {\"source\":\"start\",\"target\":\"N1\",\"condition\":\"true\"}。\n";

    private String buildPrompt(String exampleJson, String requirement, String skills,
                               String flowId, String shortId) {
        String baseFlowId = findBaseFlowId(requirement);
        StringBuilder sb = new StringBuilder();
        sb.append("示例编排（参考它的结构）：\n").append(exampleJson).append("\n\n");
        sb.append("需求：").append(requirement.trim()).append("\n");
        if (baseFlowId != null) {
            sb.append("【硬性要求】必须包含一个节点，type=\"flow\"，reference=\"").append(baseFlowId)
              .append("\"，把它当作一个整体步骤使用；不要展开它的内部步骤，不要重复实现它已经做的事。\n");
        }
        sb.append("生成的新编排 id 必须是：").append(flowId).append("，name 必须是：").append(shortId).append("\n");
        sb.append("参数对应关系很重要：节点参数里，前面节点的输出名必须对应后面节点的输入名。\n");
        sb.append("可用技能如下。每个节点写 type=\"flow\"，reference 用第一列的流程 id：\n");
        sb.append(skills);
        return sb.toString();
    }

    // ==================== 工具 ====================

    /** 从需求文本里找出一个已注册的 flow id，作为"必须复用"的基础流程 */
    private static String findBaseFlowId(String requirement) {
        if (requirement == null) {
            return null;
        }
        java.util.regex.Matcher m = java.util.regex.Pattern
                .compile("@[A-Za-z0-9_.\\-]+/FLOW_[A-Za-z0-9_]+")
                .matcher(requirement);
        java.util.Set<String> known = FlowEngine.instance().getFlows().keySet();
        while (m.find()) {
            String id = m.group();
            if (known.contains(id)) {
                return id;
            }
        }
        return null;
    }

    private static JSONObject parse(String structure) {
        if (structure == null || structure.trim().isEmpty()) {
            return new JSONObject(true);
        }
        try {
            JSONObject obj = JSON.parseObject(structure);
            return obj == null ? new JSONObject(true) : obj;
        } catch (Exception e) {
            return new JSONObject(true);
        }
    }

    private static String findTaskName(JSONObject input) {
        if (input == null) {
            return null;
        }
        for (String key : new String[]{"taskName", "task", "name", "title", "id"}) {
            String v = input.getString(key);
            if (v != null && !v.trim().isEmpty()) {
                return v;
            }
        }
        return null;
    }

    private static int countLines(String s) {
        if (s == null || s.isEmpty()) {
            return 0;
        }
        int n = 0;
        for (String line : s.split("\n")) {
            if (!line.trim().isEmpty()) {
                n++;
            }
        }
        return n;
    }

    private static String err(String message) {
        JSONObject e = new JSONObject(true);
        e.put("error", message);
        return e.toJSONString();
    }

    private static String brief(String s) {
        if (s == null) {
            return "null";
        }
        String t = s.replace("\n", " ").trim();
        return t.length() <= 160 ? t : t.substring(0, 160) + "...";
    }

    private static void printReport(ChainReport report) {
        String text;
        try {
            text = ReportRenderer.toText(report);
        } catch (Exception e) {
            return;
        }
        String[] lines = text.split("\n");
        int max = Math.min(lines.length, 30);
        System.out.println("---------- 报告 ----------");
        for (int i = 0; i < max; i++) {
            System.out.println(lines[i]);
        }
        System.out.println("--------------------------");
    }
}
