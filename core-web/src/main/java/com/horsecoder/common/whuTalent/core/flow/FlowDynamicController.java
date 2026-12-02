package com.horsecoder.common.whuTalent.core.flow;

import cc.eamon.open.flow.config.builder.flow.FlowConfigBuilder;
import cc.eamon.open.flow.config.flow.FlowConfig;
import cc.eamon.open.flow.core.FlowEngine;
import com.alibaba.fastjson.JSON;
import com.horsecoder.common.status.Status;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 动态流程试验接口（验证 0.4.15 的 addFlow / getFlows / run / retrieve）。
 * <p>
 * 用途：把引擎里已有的 flow 克隆一份、改个 id、注册进去，再运行取结果。
 * 这是"大模型生成 flow JSON → addFlow → 引擎执行"的最小验证。
 */
@Api(value = "flow-dynamic", tags = "动态流程试验")
@RestController
@RequestMapping("api/engine/flow/dynamic")
public class FlowDynamicController {

    @ApiOperation(value = "列出引擎里已注册的 flow")
    @RequestMapping(value = "list", method = RequestMethod.GET)
    @ResponseBody
    public Map<String, Object> list() {
        Map<String, FlowConfig> flows = FlowEngine.instance().getFlows();
        List<Map<String, Object>> items = new ArrayList<Map<String, Object>>();
        for (FlowConfig c : flows.values()) {
            Map<String, Object> m = new LinkedHashMap<String, Object>();
            m.put("id", c.getId());
            m.put("title", c.getTitle());
            m.put("params", c.getParams() == null ? 0 : c.getParams().size());
            m.put("results", c.getResults() == null ? 0 : c.getResults().size());
            m.put("nodes", c.getNodes() == null ? 0 : c.getNodes().size());
            items.add(m);
        }
        Map<String, Object> data = new LinkedHashMap<String, Object>();
        data.put("count", items.size());
        data.put("flows", items);
        return Status.successBuilder().addDataValue(data).map();
    }

    @ApiOperation(value = "克隆一个 flow 并以新 id 注册", notes = "验证 addFlow")
    @RequestMapping(value = "clone", method = RequestMethod.POST)
    @ResponseBody
    public Map<String, Object> clone(@RequestParam("sourceId") String sourceId,
                                     @RequestParam("newId") String newId) {
        Map<String, Object> data = new LinkedHashMap<String, Object>();
        FlowConfig source = FlowEngine.instance().getFlows().get(sourceId);
        if (source == null) {
            data.put("ok", false);
            data.put("error", "源 flow 不存在: " + sourceId);
            return Status.successBuilder().addDataValue(data).map();
        }
        try {
            FlowConfig copy = JSON.parseObject(FlowConfigBuilder.toJSONString(source), FlowConfig.class);
            copy.setId(newId);
            copy.setName(newId.substring(newId.lastIndexOf('/') + 1));
            copy.setTitle((source.getTitle() == null ? sourceId : source.getTitle()) + " (copy)");
            int before = FlowEngine.instance().getFlows().size();
            FlowEngine.instance().addFlow(FlowConfigBuilder.toJSONString(copy));
            int after = FlowEngine.instance().getFlows().size();
            data.put("ok", true);
            data.put("before", before);
            data.put("after", after);
            data.put("newFlow", FlowEngine.instance().getFlows().containsKey(newId));
        } catch (Exception e) {
            data.put("ok", false);
            data.put("error", e.getClass().getSimpleName() + ": " + e.getMessage());
        }
        return Status.successBuilder().addDataValue(data).map();
    }

    @ApiOperation(value = "查看某个 flow 的 JSON")
    @RequestMapping(value = "get", method = RequestMethod.GET)
    @ResponseBody
    public Map<String, Object> get(@RequestParam("flowId") String flowId) {
        Map<String, Object> data = new LinkedHashMap<String, Object>();
        FlowConfig config = FlowEngine.instance().getFlows().get(flowId);
        data.put("ok", config != null);
        data.put("json", config == null ? null : FlowConfigBuilder.toJSONString(config));
        return Status.successBuilder().addDataValue(data).map();
    }

    @ApiOperation(value = "运行一个 flow 并取结果", notes = "验证 register → run → retrieve")
    @RequestMapping(value = "run", method = RequestMethod.GET)
    @ResponseBody
    public Map<String, Object> run(@RequestParam("flowId") String flowId,
                                   @RequestParam(value = "input", required = false) String input,
                                   @RequestParam(value = "params", required = false) String paramsJson,
                                   @RequestParam(value = "resultName", defaultValue = "result") String resultName) {
        Map<String, Object> data = new LinkedHashMap<String, Object>();
        long start = System.currentTimeMillis();
        try {
            FlowEngine engine = FlowEngine.instance();
            if (paramsJson != null && !paramsJson.trim().isEmpty()) {
                com.alibaba.fastjson.JSONObject obj = JSON.parseObject(paramsJson);
                for (String key : obj.keySet()) {
                    engine.register(key, obj.get(key));
                }
            }
            if (input != null) {
                engine.register("input", input);
            }
            Object result = engine.run(flowId).retrieve(resultName);
            data.put("ok", true);
            data.put("result", result);
        } catch (Exception e) {
            data.put("ok", false);
            data.put("error", e.getClass().getName() + ": " + e.getMessage());
        }
        data.put("elapsedMs", System.currentTimeMillis() - start);
        return Status.successBuilder().addDataValue(data).map();
    }
}
