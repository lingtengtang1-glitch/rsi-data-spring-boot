package com.horsecoder.common.whuTalent.core.flow.task;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import javax.annotation.PostConstruct;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 任务注册表：自动收集所有 {@link TaskOrchestration} 实现（带 {@code @Component} 的类）。
 * <p>
 * 新写一个编排类只要加 {@code @Component}，无需改这里。
 */
@Component
public class TaskRegistry {

    /** 供流程组件（如 FlowCodeRun）在非注入环境下使用 */
    private static volatile TaskRegistry INSTANCE;

    public static TaskRegistry getInstance() {
        return INSTANCE;
    }

    @Autowired(required = false)
    private List<TaskOrchestration> tasks;

    private final Map<String, TaskOrchestration> byName = new LinkedHashMap<String, TaskOrchestration>();

    @PostConstruct
    public void init() {
        if (tasks != null) {
            for (TaskOrchestration t : tasks) {
                byName.put(t.name(), t);
            }
        }
        INSTANCE = this;
    }

    /** 所有已注册任务 */
    public Collection<TaskOrchestration> all() {
        return new ArrayList<TaskOrchestration>(byName.values());
    }

    /** 任务名列表 */
    public List<String> names() {
        return new ArrayList<String>(byName.keySet());
    }

    /** 按名字取任务，不存在返回 null */
    public TaskOrchestration get(String name) {
        return name == null ? null : byName.get(name.trim());
    }
}
