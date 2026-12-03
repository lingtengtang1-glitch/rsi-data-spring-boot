package com.horsecoder.common.whuTalent.core.flow;

import cc.eamon.open.flow.config.builder.flow.FlowConfigBuilder;
import cc.eamon.open.flow.config.flow.FlowConfig;
import cc.eamon.open.flow.core.FlowEngine;
import com.alibaba.fastjson.JSON;
import com.horsecoder.common.status.Status;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.beans.factory.annotation.Autowired;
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

    @Autowired
    private com.horsecoder.common.whuTalent.core.flow.codegen.FlowRepairer repairer;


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

    @ApiOperation(value = "取流程的图结构", notes = "给前端画布用：nodes + edges")
    @RequestMapping(value = "graph", method = RequestMethod.GET)
    @ResponseBody
    public Map<String, Object> graph(@RequestParam("flowId") String flowId) {
        Map<String, Object> data = new LinkedHashMap<String, Object>();
        FlowConfig config = FlowEngine.instance().getFlows().get(flowId);
        if (config == null) {
            data.put("error", "流程不存在: " + flowId);
            return Status.successBuilder().addDataValue(data).map();
        }
        List<Map<String, Object>> nodes = new ArrayList<Map<String, Object>>();
        java.util.Set<String> ids = new java.util.HashSet<String>();
        if (config.getNodes() != null) {
            for (cc.eamon.open.flow.config.flow.FlowNodeConfig n : config.getNodes()) {
                Map<String, Object> m = new LinkedHashMap<String, Object>();
                m.put("id", n.getId());
                String ref = n.getReference() == null ? "" : n.getReference();
                m.put("skill", ref.contains("/") ? ref.substring(ref.lastIndexOf('/') + 1) : ref);
                m.put("label", n.getTitle() == null || n.getTitle().trim().isEmpty() ? n.getId() : n.getTitle());
                nodes.add(m);
                ids.add(n.getId());
            }
        }
        List<Map<String, Object>> edges = new ArrayList<Map<String, Object>>();
        if (config.getRoutes() != null) {
            for (cc.eamon.open.flow.config.flow.FlowRouteConfig r : config.getRoutes()) {
                String from = r.getSource();
                String to = r.getTarget();
                if (from == null || to == null) {
                    continue;
                }
                if (!ids.contains(from) || !ids.contains(to)) {
                    continue;
                }
                Map<String, Object> m = new LinkedHashMap<String, Object>();
                m.put("from", from);
                m.put("to", to);
                edges.add(m);
            }
        }
        data.put("taskName", config.getId());
        data.put("title", config.getTitle() == null ? config.getId() : config.getTitle());
        data.put("nodes", nodes);
        data.put("edges", edges);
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

    @ApiOperation(value = "失败修复并重跑", notes = "失败→错误回喂模型→注册新版本→重跑，最多 N 轮")
    @RequestMapping(value = "repair", method = RequestMethod.POST)
    @ResponseBody
    public Map<String, Object> repair(@RequestParam("flowId") String flowId,
                                      @RequestParam(value = "maxRounds", defaultValue = "3") int maxRounds) {
        Map<String, Object> data = repairer.repair(flowId, maxRounds);
        return Status.successBuilder().addDataValue(data).map();
    }

    @ApiOperation(value = "运行一个 flow 并取结果", notes = "验证 register → run → retrieve")
    @RequestMapping(value = "run", method = RequestMethod.GET)
    @ResponseBody
    public Map<String, Object> run(@RequestParam("flowId") String flowId,
                                   @RequestParam(value = "input", required = false) String input,
                                   @RequestParam(value = "params", required = false) String paramsJson,
                                   @RequestParam(value = "resultName", required = false) String resultName) {
        Map<String, Object> data = new LinkedHashMap<String, Object>();
        long start = System.currentTimeMillis();
        try {
            FlowConfig config = FlowEngine.instance().getFlows().get(flowId);
            if (config == null) {
                data.put("ok", false);
                data.put("error", "流程不存在: " + flowId);
                data.put("elapsedMs", 0);
                return Status.successBuilder().addDataValue(data).map();
            }
            String targetName = resultName;
            if (targetName == null || targetName.trim().isEmpty() || "auto".equals(targetName)) {
                targetName = (config.getResults() != null && !config.getResults().isEmpty())
                        ? config.getResults().get(0).getName() : "result";
            }
            FlowEngine engine = FlowEngine.instance();
            Map<String, Object> given = new LinkedHashMap<String, Object>();
            if (paramsJson != null && !paramsJson.trim().isEmpty()) {
                com.alibaba.fastjson.JSONObject obj = JSON.parseObject(paramsJson);
                for (String key : obj.keySet()) {
                    given.put(key, obj.get(key));
                }
            }
            Map<String, Object> all = com.horsecoder.common.whuTalent.core.flow.codegen.FlowDefaults
                    .fill(config, flowId.substring(flowId.lastIndexOf('/') + 1), given);
            for (Map.Entry<String, Object> e : all.entrySet()) {
                engine.register(e.getKey(), e.getValue());
            }
            data.put("params", all);
            if (input != null) {
                engine.register("input", input);
            }
            Object result = engine.run(flowId).retrieve(targetName);
            data.put("ok", true);
            data.put("result", result);
            data.put("resultName", targetName);
        } catch (Exception e) {
            data.put("ok", false);
            data.put("error", e.getClass().getName() + ": " + e.getMessage());
        }
        data.put("elapsedMs", System.currentTimeMillis() - start);
        return Status.successBuilder().addDataValue(data).map();
    }
}
