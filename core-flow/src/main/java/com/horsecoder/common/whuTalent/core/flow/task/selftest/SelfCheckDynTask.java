package com.horsecoder.common.whuTalent.core.flow.task.selftest;

import com.horsecoder.common.whuTalent.core.flow.report.ChainRecorder;
import com.horsecoder.common.whuTalent.core.flow.report.ChainReport;
import com.horsecoder.common.whuTalent.core.flow.task.TaskGraph;
import com.horsecoder.common.whuTalent.core.flow.task.TaskOrchestration;

/**
 * 自检用的极小任务：不注册为 Spring Bean，由 SelfCheckController 在运行时动态注册。
 * <p>
 * 目的：验证「运行期注册 → 出现在任务列表 → 能执行 → 能出报告 → 能注销」这条链路。
 * <p>
 * 注意：不要加 {@code @Component}，否则会被 Spring 自动收集，失去"动态"的验证意义。
 */
public class SelfCheckDynTask implements TaskOrchestration {

    private final String taskName;

    public SelfCheckDynTask(String taskName) {
        this.taskName = taskName;
    }

    @Override
    public String name() {
        return taskName;
    }

    @Override
    public String title() {
        return "【自检】动态注册任务";
    }

    @Override
    public TaskGraph graph() {
        return new TaskGraph(name(), title())
                .node("n1-自检步骤", "selfcheck", "自检步骤");
    }

    @Override
    public ChainReport run() throws Exception {
        ChainRecorder rec = new ChainRecorder(name(), "v1");
        rec.stepOk("n1-自检步骤", "selfcheck", "-", "ok");
        return rec.report();
    }
}
