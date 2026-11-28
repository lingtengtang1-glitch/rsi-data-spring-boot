package com.horsecoder.common.whuTalent.core.flow;

import com.horsecoder.common.status.Status;
import com.horsecoder.common.whuTalent.core.flow.report.ChainReport;
import com.horsecoder.common.whuTalent.core.flow.report.ReportRenderer;
import com.horsecoder.common.whuTalent.core.flow.task.TaskOrchestration;
import com.horsecoder.common.whuTalent.core.flow.task.TaskRegistry;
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
 * 任务编排入口：前端选任务 → 点运行 → 返回错误报告。
 */
@Api(value = "task", tags = "任务编排入口")
@RestController
@RequestMapping("api/engine/task")
public class TaskController {

    @Autowired
    private TaskRegistry taskRegistry;

    @ApiOperation(value = "任务列表", notes = "列出所有已注册的编排任务")
    @RequestMapping(value = "list", method = RequestMethod.GET)
    @ResponseBody
    public Map<String, Object> list() {
        List<Map<String, Object>> items = new ArrayList<Map<String, Object>>();
        for (TaskOrchestration t : taskRegistry.all()) {
            Map<String, Object> m = new LinkedHashMap<String, Object>();
            m.put("name", t.name());
            m.put("title", t.title());
            items.add(m);
        }
        return Status.successBuilder().addDataValue(items).map();
    }

    @ApiOperation(value = "任务链结构", notes = "返回指定编排的节点与连线，供前端画布渲染")
    @RequestMapping(value = "graph", method = RequestMethod.GET)
    @ResponseBody
    public Map<String, Object> graph(@RequestParam("name") String name) {
        TaskOrchestration task = taskRegistry.get(name);
        if (task == null) {
            throw new IllegalArgumentException("任务不存在: " + name
                    + "，可选: " + taskRegistry.names());
        }
        com.horsecoder.common.whuTalent.core.flow.task.TaskGraph graph = task.graph();
        if (graph == null) {
            throw new IllegalStateException("任务 " + name + " 没有声明链结构（graph() 返回 null）");
        }
        return Status.successBuilder().addDataValue(graph).map();
    }

    @ApiOperation(value = "运行任务", notes = "执行指定编排并返回错误报告（含文本与结构化问题清单）")
    @RequestMapping(value = "run", method = RequestMethod.POST)
    @ResponseBody
    public Map<String, Object> run(@RequestParam("name") String name) throws Exception {
        TaskOrchestration task = taskRegistry.get(name);
        if (task == null) {
            throw new IllegalArgumentException("任务不存在: " + name
                    + "，可选: " + taskRegistry.names());
        }
        ChainReport report = task.run();

        Map<String, Object> data = new LinkedHashMap<String, Object>();
        data.put("name", task.name());
        data.put("title", task.title());
        data.put("verdict", report.getVerdict());
        data.put("summary", report.getSummary());
        data.put("totalNodes", report.getTotalNodes());
        data.put("failedNodes", report.getFailedNodes());
        data.put("findings", report.getFindings());
        data.put("nodeTable", report.getNodeTable());
        data.put("reportText", ReportRenderer.toText(report));
        data.put("reportJson", ReportRenderer.toJson(report));
        return Status.successBuilder().addDataValue(data).map();
    }
}
