package com.horsecoder.common.whuTalent.core.flow.report;

import java.util.ArrayList;
import java.util.List;

/**
 * 一次人工编排的完整执行记录（节点 + 连线）。
 */
public class ChainRun {

    /** 本次编排的标识（画布 view id 或自定义） */
    private String chainId;
    /** 任务标识，如 court-form-filling */
    private String taskId;
    private List<NodeRun> nodes = new ArrayList<NodeRun>();
    /** 边：[fromNodeId, toNodeId]，表示“先执行 from，再把结果交给 to” */
    private List<String[]> edges = new ArrayList<String[]>();

    /**
     * 是否由代码顺序编排产生（ChainRecorder）。
     * <p>
     * 代码编排里“没有连线的节点”通常是有意的独立步骤，不该报 ORPHAN_NODE。
     */
    private boolean codeDriven = false;

    public boolean isCodeDriven() {
        return codeDriven;
    }

    public ChainRun setCodeDriven(boolean codeDriven) {
        this.codeDriven = codeDriven;
        return this;
    }

    public ChainRun() {
    }

    public ChainRun(String chainId, String taskId) {
        this.chainId = chainId;
        this.taskId = taskId;
    }

    public ChainRun addNode(NodeRun node) {
        this.nodes.add(node);
        return this;
    }

    public ChainRun addEdge(String from, String to) {
        this.edges.add(new String[]{from, to});
        return this;
    }

    /** 直接前驱节点 id 列表 */
    public List<String> upstreamOf(String nodeId) {
        List<String> res = new ArrayList<String>();
        for (String[] e : edges) {
            if (e.length == 2 && e[1].equals(nodeId)) {
                res.add(e[0]);
            }
        }
        return res;
    }

    /** 该节点是否出现在任何一条边上 */
    public boolean isConnected(String nodeId) {
        for (String[] e : edges) {
            if (e.length == 2 && (e[0].equals(nodeId) || e[1].equals(nodeId))) {
                return true;
            }
        }
        return false;
    }

    public NodeRun node(String nodeId) {
        for (NodeRun n : nodes) {
            if (n.getNodeId() != null && n.getNodeId().equals(nodeId)) {
                return n;
            }
        }
        return null;
    }

    public String getChainId() {
        return chainId;
    }

    public void setChainId(String chainId) {
        this.chainId = chainId;
    }

    public String getTaskId() {
        return taskId;
    }

    public void setTaskId(String taskId) {
        this.taskId = taskId;
    }

    public List<NodeRun> getNodes() {
        return nodes;
    }

    public void setNodes(List<NodeRun> nodes) {
        this.nodes = nodes;
    }

    public List<String[]> getEdges() {
        return edges;
    }

    public void setEdges(List<String[]> edges) {
        this.edges = edges;
    }
}
