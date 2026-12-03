package com.horsecoder.common.whuTalent.core.flow.codegen;

import cc.eamon.open.flow.config.builder.flow.FlowConfigBuilder;
import cc.eamon.open.flow.config.flow.FlowConfig;
import cc.eamon.open.flow.config.flow.FlowNodeConfig;
import cc.eamon.open.flow.config.flow.node.FlowParamConfig;
import cc.eamon.open.flow.config.flow.node.FlowResultConfig;
import cc.eamon.open.flow.core.FlowEngine;
import cc.eamon.open.flow.core.context.initializer.InitializerEnums;
import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.horsecoder.common.whuTalent.core.flow.AppContext;
import com.horsecoder.common.whuTalent.core.flow.bridge.SkillPaths;
import com.horsecoder.common.whuTalent.core.flow.llm.LlmClient;
import org.springframework.stereotype.Component;

import java.io.File;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 失败修复环：运行生成的流程，失败就把「错误 + 当前 flow JSON + 需求 + 技能清单」回喂模型，
 * 让它只修问题处，再注册新版本、再运行，最多 N 轮。
 * <p>
 * 每轮结果都会记录（含失败原因），最终返回完整轮次，供前端展示 v1→v2→v3。
 */
@Component
public class FlowRepairer {

    private static final String PREFIX = "@com.horsecoder.common.whuTalent.skillTesting.core/";
    private static final String RETRIEVE_FLOW = PREFIX + "FLOW_RETRIEVE";

    private static final String SYSTEM =
            "你是流程编排修复器。输入一个运行失败的 flow JSON 和失败原因，输出修复后的完整 flow JSON。\n"
            + "规则：\n"
            + "1) 只修改导致失败的部分；能保留的节点尽量保留；\n"
            + "2) 可以新增节点、修改节点的 params 名字或 reference；\n"
            + "3) 节点 type 必须是 \"flow\"，reference 必须是已注册的流程 id；\n"
            + "4) 下游节点 param 的 name 必须等于上游节点 result 的 name；\n"
            + "5) 只输出 JSON，不要解释、不要 markdown 代码块。\n";

    /** 修复并重跑 */
    public Map<String, Object> repair(String flowId, int maxRounds) {
        Map<String, Object> out = new LinkedHashMap<String, Object>();
        List<Map<String, Object>> rounds = new ArrayList<Map<String, Object>>();

        String currentId = flowId;
        String requirement = metaRequirement(flowId);
        boolean ok = false;
        Object lastResult = null;
        String lastError = null;

        for (int round = 1; round <= Math.max(1, maxRounds); round++) {
            Map<String, Object> rec = new LinkedHashMap<String, Object>();
            rec.put("round", round);
            rec.put("flowId", currentId);

            FlowConfig flow = FlowEngine.instance().getFlows().get(currentId);
            if (flow == null) {
                rec.put("ok", false);
                rec.put("error", "流程不存在: " + currentId);
                rounds.add(rec);
                break;
            }

            // 1) 先跑
            long t0 = System.currentTimeMillis();
            Object result = null;
            String error = null;
            try {
                Map<String, Object> params = defaults(flow, currentId);
                FlowEngine engine = FlowEngine.instance();
                for (Map.Entry<String, Object> e : params.entrySet()) {
                    engine.register(e.getKey(), e.getValue());
                }
                result = engine.run(currentId).retrieve(firstResultName(flow));
                if (result == null) {
                    error = "运行结束但没有取到结果（可能节点输出名与 flow.results 不一致）";
                }
            } catch (Exception e) {
                error = e.getClass().getName() + ": " + e.getMessage();
            }
            rec.put("result", result);
            rec.put("error", error);
            rec.put("elapsedMs", System.currentTimeMillis() - t0);
            rec.put("ok", error == null);

            if (error == null) {
                ok = true;
                lastResult = result;
                rounds.add(rec);
                break;
            }
            lastError = error;
            rounds.add(rec);

            if (round == maxRounds) {
                break;
            }

            // 2) 修复：错误回喂模型
            try {
                String fixedJson = regenerate(flow, requirement, error);
                FlowConfig fixed = JSON.parseObject(fixedJson, FlowConfig.class);
                if (fixed == null || fixed.getNodes() == null || fixed.getNodes().isEmpty()) {
                    rec.put("repairError", "模型返回的修复结果不合法");
                    break;
                }
                if (!referencesValid(fixed)) {
                    rec.put("repairError", "修复结果引用了不存在的流程");
                    break;
                }
                String newId = nextId(flowId, round + 1);
                fixed.setId(newId);
                fixed.setName(shortName(newId));
                FlowEngine.instance().addFlow(JSON.toJSONString(fixed));
                if (InitializerEnums.getFlowHolder(newId) == null) {
                    rec.put("repairError", "修复版本注册后没有执行器");
                    break;
                }
                try {
                    AppContext.getBean(GeneratedFlowStore.class).save(newId, JSON.toJSONString(fixed));
                    AppContext.getBean(GeneratedFlowStore.class).saveMeta(newId, requirement);
                } catch (Exception ignored) {
                }
                System.out.println("[Repair] 第 " + round + " 轮失败，已生成修复版本 " + newId);
                currentId = newId;
            } catch (Exception e) {
                rec.put("repairError", e.getClass().getSimpleName() + ": " + e.getMessage());
                break;
            }
        }

        out.put("ok", ok);
        out.put("rounds", rounds);
        out.put("finalFlowId", currentId);
        out.put("finalResult", lastResult);
        out.put("finalError", ok ? null : lastError);
        return out;
    }

    // ==================== 修复 ====================

    private String regenerate(FlowConfig flow, String requirement, String error) throws Exception {
        String currentJson = FlowConfigBuilder.toJSONString(flow);
        String skills = String.valueOf(FlowEngine.instance()
                .register("structure", "{}")
                .run(RETRIEVE_FLOW)
                .retrieve("skills"));

        StringBuilder sb = new StringBuilder();
        sb.append("需求：").append(requirement == null ? "（未记录）" : requirement).append("\n\n");
        sb.append("当前流程 JSON：\n").append(currentJson).append("\n\n");
        sb.append("运行失败：").append(error).append("\n\n");
        sb.append("可用技能（reference 用第一列的流程 id）：\n").append(skills).append("\n");
        sb.append("请输出修复后的完整 flow JSON。\n");

        LlmClient llm = AppContext.getBean(LlmClient.class);
        return llm.chat(SYSTEM, sb.toString());
    }

    private boolean referencesValid(FlowConfig flow) {
        java.util.Set<String> known = FlowEngine.instance().getFlows().keySet();
        for (FlowNodeConfig n : flow.getNodes()) {
            if (n.getReference() == null || !known.contains(n.getReference())) {
                return false;
            }
            if (!"flow".equals(n.getType())) {
                n.setType("flow");
            }
        }
        return true;
    }

    // ==================== 工具 ====================

    private static String metaRequirement(String flowId) {
        try {
            return AppContext.getBean(GeneratedFlowStore.class).readRequirement(flowId);
        } catch (Exception e) {
            return null;
        }
    }

    private static Map<String, Object> defaults(FlowConfig flow, String tag) {
        Map<String, Object> params = new LinkedHashMap<String, Object>();
        File work = new File(new File(SkillPaths.root(), "reports"), "repair-" + shortName(tag));
        work.mkdirs();
        if (flow.getParams() != null) {
            for (FlowParamConfig p : flow.getParams()) {
                params.put(p.getName(), defaultValue(p.getName(), work));
            }
        }
        return params;
    }

    private static Object defaultValue(String name, File work) {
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

    private static String firstResultName(FlowConfig flow) {
        List<FlowResultConfig> results = flow.getResults();
        if (results != null && !results.isEmpty() && results.get(0).getName() != null) {
            return results.get(0).getName();
        }
        return "result";
    }

    private static String nextId(String baseId, int round) {
        String base = baseId;
        int idx = base.lastIndexOf("_r");
        if (idx > 0 && base.length() - idx <= 3) {
            base = base.substring(0, idx);
        }
        return base + "_r" + round;
    }

    private static String shortName(String flowId) {
        int idx = flowId.lastIndexOf('/');
        return idx >= 0 ? flowId.substring(idx + 1) : flowId;
    }
}
