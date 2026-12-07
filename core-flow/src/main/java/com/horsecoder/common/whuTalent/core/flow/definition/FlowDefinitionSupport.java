package com.horsecoder.common.whuTalent.core.flow.definition;

import cc.eamon.open.flow.config.flow.FlowConfig;
import cc.eamon.open.flow.core.FlowEngine;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 流程定义的解析、规范化与 skill 对齐。
 * <p>
 * 前端编排里的节点是短名（如 FLOW_ADD），后端引擎里注册的是全名（如 @cn.edu.whu/FLOW_ADD），
 * 这里统一补全，并校验是否都能对应到后端已注册的 skill。
 */
public final class FlowDefinitionSupport {

    private FlowDefinitionSupport() {
    }

    /** 请求体本身就是一份流程 JSON */
    public static boolean isInlineFlow(JSONObject payload) {
        return payload != null && payload.get("nodes") instanceof JSONArray && payload.containsKey("id");
    }

    public static JSONObject extractFlow(JSONObject payload) {
        return isInlineFlow(payload) ? payload : payload == null ? null : payload.getJSONObject("flow");
    }

    /** 整份流程 JSON 时运行入参取 samples，其次 inputs；{flow, params} 时取 params */
    public static JSONObject extractInputs(JSONObject payload, boolean inline) {
        if (!inline) {
            return payload == null ? null : payload.getJSONObject("params");
        }
        Object samples = payload.get("samples");
        if (samples instanceof JSONObject) {
            return (JSONObject) samples;
        }
        Object inputs = payload.get("inputs");
        if (inputs instanceof JSONObject) {
            return (JSONObject) inputs;
        }
        return null;
    }

    /**
     * 规范化流程定义，并把节点引用对齐到后端已注册的 skill。
     *
     * @param references 输出：原始引用 -> 对齐后的全名
     * @return 未能对应到后端 skill 的引用列表
     */
    public static List<String> normalize(FlowEngine engine, JSONObject flow, Map<String, String> references) {
        List<String> unresolved = new ArrayList<String>();

        fillTitle(flow);
        fillParams(flow.getJSONArray("params"));
        fillParams(flow.getJSONArray("results"));

        JSONArray nodes = flow.getJSONArray("nodes");
        if (nodes != null) {
            for (int i = 0; i < nodes.size(); i += 1) {
                JSONObject node = nodes.getJSONObject(i);
                fillTitle(node);
                fillParams(node.getJSONArray("params"));
                fillParams(node.getJSONArray("results"));

                String declared = node.getString("reference");
                String resolved = resolveReference(engine, declared);
                if (declared != null) {
                    references.put(declared, resolved);
                }
                if (resolved == null || !engine.getFlows().containsKey(resolved)) {
                    unresolved.add(declared == null ? "null" : declared);
                }

                node.put("reference", resolved);
                node.put("type", resolved != null && engine.getFlows().containsKey(resolved) ? "flow" : "event");
                syncTypes(engine, resolved, node.getJSONArray("params"), node.getJSONArray("results"));
            }
        }
        syncFlowResultTypes(flow.getJSONArray("results"), nodes);

        JSONArray routes = flow.getJSONArray("routes");
        if (routes != null) {
            for (int i = 0; i < routes.size(); i += 1) {
                JSONObject route = routes.getJSONObject(i);
                if (!route.containsKey("condition")) {
                    route.put("condition", "true");
                }
            }
        }
        return unresolved;
    }

    /** 引用对齐：先精确匹配，再按 “/短名” 后缀匹配 */
    public static String resolveReference(FlowEngine engine, String reference) {
        if (reference == null) {
            return null;
        }
        if (engine.getFlows().containsKey(reference)) {
            return reference;
        }
        for (String registered : engine.getFlows().keySet()) {
            if (registered.endsWith("/" + reference)) {
                return registered;
            }
        }
        return reference;
    }

    /** 节点出入参类型按位置对齐到被引用 skill 的声明 */
    private static void syncTypes(FlowEngine engine, String reference, JSONArray params, JSONArray results) {
        FlowConfig config = reference == null ? null : engine.getFlows().get(reference);
        if (config == null) {
            return;
        }
        if (params != null && config.getParams() != null) {
            int size = Math.min(params.size(), config.getParams().size());
            for (int i = 0; i < size; i += 1) {
                params.getJSONObject(i).put("type", config.getParams().get(i).getType());
            }
        }
        if (results != null && config.getResults() != null) {
            int size = Math.min(results.size(), config.getResults().size());
            for (int i = 0; i < size; i += 1) {
                results.getJSONObject(i).put("type", config.getResults().get(i).getType());
            }
        }
    }

    /** 流程出参类型跟随同名节点出参 */
    private static void syncFlowResultTypes(JSONArray flowResults, JSONArray nodes) {
        if (flowResults == null || nodes == null) {
            return;
        }
        for (int i = 0; i < flowResults.size(); i += 1) {
            JSONObject flowResult = flowResults.getJSONObject(i);
            String name = flowResult.getString("name");
            for (int j = 0; j < nodes.size(); j += 1) {
                JSONArray nodeResults = nodes.getJSONObject(j).getJSONArray("results");
                if (nodeResults == null) {
                    continue;
                }
                for (int k = 0; k < nodeResults.size(); k += 1) {
                    JSONObject nodeResult = nodeResults.getJSONObject(k);
                    if (name != null && name.equals(nodeResult.getString("name"))) {
                        flowResult.put("type", nodeResult.getString("type"));
                    }
                }
            }
        }
    }

    /** 引用映射转成可序列化列表 */
    public static List<Map<String, String>> referenceList(Map<String, String> references) {
        List<Map<String, String>> list = new ArrayList<Map<String, String>>();
        for (Map.Entry<String, String> entry : references.entrySet()) {
            Map<String, String> item = new LinkedHashMap<String, String>();
            item.put("from", entry.getKey());
            item.put("to", entry.getValue());
            list.add(item);
        }
        return list;
    }

    private static void fillTitle(JSONObject item) {
        if (!item.containsKey("title")) {
            item.put("title", item.getString("name"));
        }
    }

    private static void fillParams(JSONArray params) {
        if (params == null) {
            return;
        }
        for (int i = 0; i < params.size(); i += 1) {
            JSONObject param = params.getJSONObject(i);
            if (!param.containsKey("title")) {
                param.put("title", param.getString("name"));
            }
            if (!param.containsKey("notnull")) {
                param.put("notnull", false);
            }
        }
    }
}
