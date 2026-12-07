package com.horsecoder.common.whuTalent.core.flow.Run.code;

import cc.eamon.open.flow.config.constants.FlowConstants;
import cc.eamon.open.flow.core.FlowEngine;
import cc.eamon.open.flow.core.stereotype.Flow;
import cc.eamon.open.flow.spring.FlowComponent;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.horsecoder.common.whuTalent.core.flow.definition.FlowDefinitionSupport;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.Exception;
import java.lang.Object;
import java.lang.String;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;


/**
 * 运行 / 发布
 * @com.horsecoder.common.whuTalent.skillTesting.core/FLOW_RUN
 * <p>
 * Author: horsecoder
 * Email: eamon@horsecoder.com
 */
@FlowComponent
public class FlowCodeRun {

    private static final Logger LOGGER = LoggerFactory.getLogger(FlowCodeRun.class);

    /**
     * 运行
     * FLOW_CODE_RUN
     *
     * @param structure 结构，支持两种写法：
     *                  1. 直接传整份流程 JSON（运行入参取 samples，其次 inputs）
     *                  2. 传 {"flow": 流程定义, "params": 运行入参}
     *                  顶层带 "publish": true 时只注册流程、不执行
     * @result result 运行结果 / 发布信息
     */
    @Flow("FLOW_CODE_RUN")
    public void flowCodeRun(
            String structure
    ) throws Exception {
        String result = null;

        if (structure == null || structure.trim().isEmpty()) {
            throw new IllegalArgumentException("structure 不能为空");
        }

        JSONObject payload = JSONObject.parseObject(structure);
        boolean inlineFlow = FlowDefinitionSupport.isInlineFlow(payload);
        boolean publish = Boolean.TRUE.equals(payload.getBoolean("publish"));

        JSONObject flow = FlowDefinitionSupport.extractFlow(payload);
        JSONObject inputs = FlowDefinitionSupport.extractInputs(payload, inlineFlow);
        if (flow == null) {
            throw new IllegalArgumentException("structure 里没有找到流程定义（flow 或完整的流程 JSON）");
        }
        if (inlineFlow) {
            flow.remove("samples");
            flow.remove("inputs");
        }
        flow.remove("publish");

        String sourceId = flow.getString("id");
        if (sourceId == null || sourceId.trim().isEmpty()) {
            throw new IllegalArgumentException("流程 id 不能为空");
        }
        String id = sourceId.startsWith("@") ? sourceId : (publish ? "@published/" : "@runtime/") + sourceId;

        FlowEngine engine = FlowEngine.instance();
        flow.put("id", id);

        Map<String, String> references = new LinkedHashMap<String, String>();
        List<String> unresolved = FlowDefinitionSupport.normalize(engine, flow, references);
        if (!unresolved.isEmpty()) {
            String message = "编排中以下 skill 未在后端注册: " + String.join(", ", unresolved);
            LOGGER.error("[FLOW_CODE_RUN] flowId={} {}", id, message);
            FlowEngine.instance().registerWithDefaultScope("result", "ERROR: " + message);
            return;
        }

        if (publish) {
            engine.addFlow(flow.toJSONString());
            JSONObject info = new JSONObject(true);
            info.put("published", Boolean.TRUE);
            info.put("flowId", id);
            info.put("sourceId", sourceId);
            info.put("name", flow.getString("name"));
            JSONArray nodes = flow.getJSONArray("nodes");
            JSONArray routes = flow.getJSONArray("routes");
            info.put("nodes", nodes == null ? 0 : nodes.size());
            info.put("routes", routes == null ? 0 : routes.size());
            info.put("references", FlowDefinitionSupport.referenceList(references));
            result = info.toJSONString();
            LOGGER.info("[FLOW_CODE_RUN] published flowId={} references={} nodes={} routes={}",
                    id, references, info.get("nodes"), info.get("routes"));
        } else {
            try {
                engine.addFlow(flow.toJSONString());

                if (inputs != null) {
                    for (Map.Entry<String, Object> entry : inputs.entrySet()) {
                        engine.register(FlowConstants.SCOPE_DEFAULT, entry.getKey(), entry.getValue());
                    }
                }

                long startedAt = System.currentTimeMillis();
                engine.run(id);
                Map<String, Object> flowResults = engine.retrieveFlowResults(id);
                result = JSONObject.toJSONString(flowResults);
                LOGGER.info("[FLOW_CODE_RUN] flowId={} inputs={} cost={}ms result={}",
                        id, inputs, System.currentTimeMillis() - startedAt, result);
            } catch (Exception e) {
                result = "ERROR: " + e.getClass().getSimpleName() + ": " + e.getMessage();
                LOGGER.error("[FLOW_CODE_RUN] flowId={} inputs={} failed: {}", id, inputs, result, e);
            }
        }

        // 嵌套执行会改写 flowScope，这里同时写回默认作用域，外层 FLOW_RUN 节点才取得到 result
        FlowEngine.instance().registerWithDefaultScope("result", result);
    }
}
