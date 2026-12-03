package com.horsecoder.common.whuTalent.core.flow.Run.code;

import cc.eamon.open.flow.config.flow.FlowConfig;
import cc.eamon.open.flow.config.flow.node.FlowParamConfig;
import cc.eamon.open.flow.config.flow.node.FlowResultConfig;
import cc.eamon.open.flow.core.FlowEngine;
import cc.eamon.open.flow.core.stereotype.Flow;
import cc.eamon.open.flow.spring.FlowComponent;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 检索技能：遍历引擎里已注册的所有流程，生成给大模型看的技能清单。
 * <p>
 * 每条格式：
 * <pre>
 * &lt;flowId&gt; 说明: &lt;description&gt; 入参N个: &lt;name:type, ...&gt; 出参M个: &lt;name:type, ...&gt;
 * </pre>
 * 与视频里的 {@code FLOW_CODE_RETRIEVE} 一致，额外带上了<b>参数名</b>，
 * 因为我们的技能靠"参数名对应"来连线，只有类型不够。
 */
@FlowComponent
public class FlowCodeSkillRetrieve {

    /** 不当作技能暴露的内部流程 */
    private static final String[] EXCLUDE_SUFFIX = {
            "/FLOW_RUN", "/FLOW_RETRIEVE", "/FLOW_DYN_TEST_PL"
    };

    @Flow("FLOW_CODE_RETRIEVE")
    public void flowCodeRetrieve(String structure) {
        StringBuilder skills = new StringBuilder();
        Map<String, FlowConfig> flows = FlowEngine.instance().getFlows();
        int count = 0;
        for (FlowConfig config : flows.values()) {
            String id = config.getId();
            if (isExcluded(id)) {
                continue;
            }
            StringBuilder line = new StringBuilder();
            line.append(id)
                    .append(" | 说明: ").append(nvl(config.getDescription()))
                    .append(" | 入参").append(size(config.getParams())).append("个: ")
                    .append(renderParams(config.getParams()))
                    .append(" | 出参").append(size(config.getResults())).append("个: ")
                    .append(renderResults(config.getResults()));
            skills.append(line).append("\n");
            count++;
        }
        FlowEngine.instance().register("skills", skills.toString());
        FlowEngine.instance().register("skillCount", count);
    }

    /**
     * 只暴露"新技能流程"（FLOW_OP_*）和历史生成的流程（FLOW_GEN_*）。
     * 旧的 FLOW_SKILL_*（单 input 参数）不暴露，避免和 FLOW_OP_* 重复、干扰模型选择。
     */
    private static boolean isExcluded(String id) {
        if (id == null) {
            return true;
        }
        for (String suffix : EXCLUDE_SUFFIX) {
            if (id.endsWith(suffix)) {
                return true;
            }
        }
        return !(id.contains("/FLOW_OP_") || id.contains("/FLOW_GEN_"));
    }

    private static int size(List<?> list) {
        return list == null ? 0 : list.size();
    }

    private static String renderParams(List<FlowParamConfig> params) {
        StringBuilder sb = new StringBuilder();
        if (params != null) {
            for (int i = 0; i < params.size(); i++) {
                FlowParamConfig p = params.get(i);
                if (i > 0) {
                    sb.append(", ");
                }
                sb.append(p.getName()).append(":").append(p.getType());
            }
        }
        return sb.toString();
    }

    private static String renderResults(List<FlowResultConfig> results) {        StringBuilder sb = new StringBuilder();
        if (results != null) {
            for (int i = 0; i < results.size(); i++) {
                FlowResultConfig r = results.get(i);
                if (i > 0) {
                    sb.append(", ");
                }
                sb.append(r.getName()).append(":").append(r.getType());
            }
        }
        return sb.toString();
    }

    private static String nvl(String s) {
        return s == null ? "" : s.replace("\n", " ").trim();
    }

    /** 取该 flow 第一个节点的 FlowCode 引用（技能流通常只有一个节点） */
    private static String referenceOf(FlowConfig config) {
        if (config.getNodes() == null || config.getNodes().isEmpty()) {
            return "";
        }
        String ref = config.getNodes().get(0).getReference();
        return ref == null ? "" : ref;
    }
}
