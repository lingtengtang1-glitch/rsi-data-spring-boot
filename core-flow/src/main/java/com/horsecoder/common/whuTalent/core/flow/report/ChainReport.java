package com.horsecoder.common.whuTalent.core.flow.report;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 编排执行报告。
 */
public class ChainReport {

    private String chainId;
    private String taskId;
    /** passed / failed */
    private String verdict;
    /** 一句话总结 */
    private String summary;
    private long generatedAt = System.currentTimeMillis();

    private int totalNodes;
    private int failedNodes;

    private List<Finding> findings = new ArrayList<Finding>();
    /** 节点执行简表，用于列表展示 */
    private List<Map<String, Object>> nodeTable = new ArrayList<Map<String, Object>>();

    public void addFinding(Finding f) {
        this.findings.add(f);
    }

    public void addNodeRow(String nodeId, String skill, boolean success, long durationMs, String outputBrief) {
        Map<String, Object> row = new LinkedHashMap<String, Object>();
        row.put("nodeId", nodeId);
        row.put("skill", skill);
        row.put("status", success ? "ok" : "fail");
        row.put("durationMs", durationMs);
        row.put("output", outputBrief);
        this.nodeTable.add(row);
    }

    public boolean hasError() {
        for (Finding f : findings) {
            if ("error".equals(f.getLevel())) {
                return true;
            }
        }
        return false;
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

    public String getVerdict() {
        return verdict;
    }

    public void setVerdict(String verdict) {
        this.verdict = verdict;
    }

    public String getSummary() {
        return summary;
    }

    public void setSummary(String summary) {
        this.summary = summary;
    }

    public long getGeneratedAt() {
        return generatedAt;
    }

    public void setGeneratedAt(long generatedAt) {
        this.generatedAt = generatedAt;
    }

    public int getTotalNodes() {
        return totalNodes;
    }

    public void setTotalNodes(int totalNodes) {
        this.totalNodes = totalNodes;
    }

    public int getFailedNodes() {
        return failedNodes;
    }

    public void setFailedNodes(int failedNodes) {
        this.failedNodes = failedNodes;
    }

    public List<Finding> getFindings() {
        return findings;
    }

    public void setFindings(List<Finding> findings) {
        this.findings = findings;
    }

    public List<Map<String, Object>> getNodeTable() {
        return nodeTable;
    }

    public void setNodeTable(List<Map<String, Object>> nodeTable) {
        this.nodeTable = nodeTable;
    }
}
