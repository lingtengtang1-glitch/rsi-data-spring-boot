package com.horsecoder.common.whuTalent.core.flow.Run.code;

import cc.eamon.open.flow.core.FlowEngine;
import cc.eamon.open.flow.core.stereotype.Flow;
import cc.eamon.open.flow.spring.FlowComponent;
import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.horsecoder.common.whuTalent.core.flow.report.ChainReport;
import com.horsecoder.common.whuTalent.core.flow.report.ReportRenderer;
import com.horsecoder.common.whuTalent.core.flow.task.TaskOrchestration;
import com.horsecoder.common.whuTalent.core.flow.task.TaskRegistry;

import java.lang.String;


/**
 * 运行
 * @com.horsecoder.common.whuTalent.skillTesting.core/FLOW_RUN
 * <p>
 * 行为：解析前端传来的 structure，取出要运行的任务名，
 * 执行对应的 {@link TaskOrchestration}，把**错误报告 JSON** 作为出参返回。
 * <p>
 * structure 里任务名的取法（按顺序找第一个存在的字段）：
 * <pre>taskName / name / title / id</pre>
 * 若都没命中，且只注册了一个任务，则用那一个。
 * <p>
 * Author: horsecoder
 * Email: eamon@horsecoder.com
 */
@FlowComponent
public class FlowCodeRun {

    /**
     * 运行
     * FLOW_CODE_RUN
     *
     * @param structure 结构（前端画布 JSON，可含 taskName）
     * @result result 错误报告 JSON
     */
    @Flow("FLOW_CODE_RUN")
    public void flowCodeRun(
            String structure
    ) {
        String result;
        try {
            TaskRegistry registry = TaskRegistry.getInstance();
            if (registry == null) {
                result = "{\"error\":\"任务注册表未初始化，请确认后端已启动完成\"}";
            } else {
                String taskName = extractTaskName(structure, registry);
                TaskOrchestration task = registry.get(taskName);
                if (task == null) {
                    JSONObject err = new JSONObject();
                    err.put("error", "未找到任务: " + taskName);
                    err.put("available", registry.names());
                    err.put("hint", "在 structure 里加 taskName 字段，或使用 /api/engine/task/run?name=xxx");
                    result = err.toJSONString();
                } else {
                    ChainReport report = task.run();
                    result = ReportRenderer.toJson(report);
                    System.out.println("[FLOW_RUN] 任务 " + task.name() + " 执行完成，结论: " + report.getVerdict());
                }
            }
        } catch (Exception e) {
            JSONObject err = new JSONObject();
            err.put("error", "运行失败: " + e.getClass().getSimpleName() + ": " + e.getMessage());
            result = err.toJSONString();
            e.printStackTrace();
        }

        // 结束流程
        FlowEngine.instance().register("result", result);

    }

    /** 从 structure 里取任务名，取不到就回退到唯一任务 */
    private static String extractTaskName(String structure, TaskRegistry registry) {
        if (structure != null && !structure.trim().isEmpty()) {
            try {
                JSONObject obj = JSON.parseObject(structure);
                if (obj != null) {
                    for (String key : new String[]{"taskName", "task", "name", "title", "id"}) {
                        String v = obj.getString(key);
                        if (v != null && registry.get(v) != null) {
                            return v;
                        }
                    }
                }
            } catch (Exception ignored) {
                // structure 不是 JSON，走回退
            }
        }
        if (registry.all().size() == 1) {
            return registry.all().iterator().next().name();
        }
        return null;
    }


}
