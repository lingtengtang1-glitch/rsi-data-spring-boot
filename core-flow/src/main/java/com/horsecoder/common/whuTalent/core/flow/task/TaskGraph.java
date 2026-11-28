package com.horsecoder.common.whuTalent.core.flow.task;

import java.util.ArrayList;
import java.util.List;

/**
 * 一条编排的**静态结构**（节点 + 边），供前端画布渲染成"技能链图"。
 * <p>
 * 与执行无关：只描述"有哪些步骤、谁接谁"，不含运行结果。
 */
public class TaskGraph {

    /** 任务标识 */
    private String taskName;
    /** 任务显示名 */
    private String title;
    private List<Node> nodes = new ArrayList<Node>();
    private List<Edge> edges = new ArrayList<Edge>();

    public TaskGraph() {
    }

    public TaskGraph(String taskName, String title) {
        this.taskName = taskName;
        this.title = title;
    }

    /** 添加节点 */
    public TaskGraph node(String id, String skill, String label) {
        nodes.add(new Node(id, skill, label));
        return this;
    }

    /** 添加连线 */
    public TaskGraph edge(String from, String to) {
        edges.add(new Edge(from, to));
        return this;
    }

    public String getTaskName() {
        return taskName;
    }

    public void setTaskName(String taskName) {
        this.taskName = taskName;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public List<Node> getNodes() {
        return nodes;
    }

    public void setNodes(List<Node> nodes) {
        this.nodes = nodes;
    }

    public List<Edge> getEdges() {
        return edges;
    }

    public void setEdges(List<Edge> edges) {
        this.edges = edges;
    }

    /** 一个步骤 */
    public static class Node {
        private String id;
        private String skill;
        private String label;

        public Node() {
        }

        public Node(String id, String skill, String label) {
            this.id = id;
            this.skill = skill;
            this.label = label;
        }

        public String getId() {
            return id;
        }

        public void setId(String id) {
            this.id = id;
        }

        public String getSkill() {
            return skill;
        }

        public void setSkill(String skill) {
            this.skill = skill;
        }

        public String getLabel() {
            return label;
        }

        public void setLabel(String label) {
            this.label = label;
        }
    }

    /** 一条依赖 */
    public static class Edge {
        private String from;
        private String to;

        public Edge() {
        }

        public Edge(String from, String to) {
            this.from = from;
            this.to = to;
        }

        public String getFrom() {
            return from;
        }

        public void setFrom(String from) {
            this.from = from;
        }

        public String getTo() {
            return to;
        }

        public void setTo(String to) {
            this.to = to;
        }
    }
}
