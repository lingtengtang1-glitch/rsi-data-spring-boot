package com.horsecoder.common.whuTalent.core.flow.task;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import javax.annotation.PostConstruct;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 任务注册表。
 * <p>
 * 两类任务：
 * <ul>
 *   <li><b>静态任务</b>：带 {@code @Component} 的 {@link TaskOrchestration} 实现，启动时由 Spring 注入</li>
 *   <li><b>动态任务</b>：运行期通过 {@link #register(TaskOrchestration)} 注册（供大模型生成的编排使用）</li>
 * </ul>
 * 名称冲突时，动态任务优先（便于覆盖同名静态任务做实验）。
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

    /** 静态任务（启动后只读） */
    private final Map<String, TaskOrchestration> staticTasks = new LinkedHashMap<String, TaskOrchestration>();

    /** 动态任务（运行期可增删） */
    private final Map<String, TaskOrchestration> dynamicTasks = new ConcurrentHashMap<String, TaskOrchestration>();

    @PostConstruct
    public void init() {
        if (tasks != null) {
            for (TaskOrchestration t : tasks) {
                staticTasks.put(t.name(), t);
            }
        }
        INSTANCE = this;
    }

    // ==================== 运行期注册 ====================

    /**
     * 注册（或替换）一个动态任务。
     *
     * @return 之前同名的任务（没有则返回 null）
     */
    public TaskOrchestration register(TaskOrchestration task) {
        if (task == null || task.name() == null || task.name().trim().isEmpty()) {
            throw new IllegalArgumentException("任务必须有非空的 name()");
        }
        return dynamicTasks.put(task.name().trim(), task);
    }

    /**
     * 注销一个动态任务（静态任务不可注销）。
     *
     * @return 被移除的任务（不存在则返回 null）
     */
    public TaskOrchestration unregister(String name) {
        return name == null ? null : dynamicTasks.remove(name.trim());
    }

    /** 是否是动态注册的任务 */
    public boolean isDynamic(String name) {
        return name != null && dynamicTasks.containsKey(name.trim());
    }

    /** 动态任务数量 */
    public int dynamicCount() {
        return dynamicTasks.size();
    }

    // ==================== 查询 ====================

    /** 所有任务（静态 + 动态，同名时动态优先） */
    public Collection<TaskOrchestration> all() {
        Map<String, TaskOrchestration> merged = new LinkedHashMap<String, TaskOrchestration>(staticTasks);
        merged.putAll(dynamicTasks);
        return new ArrayList<TaskOrchestration>(merged.values());
    }

    /** 任务名列表（静态 + 动态，去重） */
    public List<String> names() {
        Set<String> names = new LinkedHashSet<String>(staticTasks.keySet());
        names.addAll(dynamicTasks.keySet());
        return new ArrayList<String>(names);
    }

    /** 按名字取任务（动态优先），不存在返回 null */
    public TaskOrchestration get(String name) {
        if (name == null) {
            return null;
        }
        String key = name.trim();
        TaskOrchestration dynamic = dynamicTasks.get(key);
        return dynamic != null ? dynamic : staticTasks.get(key);
    }
}
