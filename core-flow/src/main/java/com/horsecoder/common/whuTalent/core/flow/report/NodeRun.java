package com.horsecoder.common.whuTalent.core.flow.report;

/**
 * 编排链路中单个节点的执行记录。
 * <p>
 * 由“执行器”在调用每个技能后填充，再交给 {@link ReportGenerator} 生成报告。
 */
public class NodeRun {

    /** 画布上的节点 id */
    private String nodeId;
    /** 技能名，如 pdf / xlsx / docx */
    private String skill;
    /** 实际调用的流程 id，如 @com.horsecoder.../FLOW_SKILL_XXX */
    private String flowId;
    /** 传给该节点的入参（建议存 JSON 字符串） */
    private String input;
    /** 是否执行成功 */
    private boolean success;
    /** 出参（成功时） */
    private String output;
    /** 异常类名（失败时） */
    private String errorType;
    /** 异常消息（失败时） */
    private String errorMessage;
    /** 堆栈前若干行（失败时，便于报告里给出证据） */
    private String stackTrace;
    /** 耗时毫秒 */
    private long durationMs;

    public NodeRun() {
    }

    public NodeRun(String nodeId, String skill) {
        this.nodeId = nodeId;
        this.skill = skill;
    }

    public static NodeRun ok(String nodeId, String skill, String input, String output) {
        NodeRun n = new NodeRun(nodeId, skill);
        n.input = input;
        n.output = output;
        n.success = true;
        return n;
    }

    public static NodeRun fail(String nodeId, String skill, String input,
                               String errorType, String errorMessage, String stackTrace) {
        NodeRun n = new NodeRun(nodeId, skill);
        n.input = input;
        n.success = false;
        n.errorType = errorType;
        n.errorMessage = errorMessage;
        n.stackTrace = stackTrace;
        return n;
    }

    public String getNodeId() {
        return nodeId;
    }

    public NodeRun setNodeId(String nodeId) {
        this.nodeId = nodeId;
        return this;
    }

    public String getSkill() {
        return skill;
    }

    public NodeRun setSkill(String skill) {
        this.skill = skill;
        return this;
    }

    public String getFlowId() {
        return flowId;
    }

    public NodeRun setFlowId(String flowId) {
        this.flowId = flowId;
        return this;
    }

    public String getInput() {
        return input;
    }

    public NodeRun setInput(String input) {
        this.input = input;
        return this;
    }

    public boolean isSuccess() {
        return success;
    }

    public NodeRun setSuccess(boolean success) {
        this.success = success;
        return this;
    }

    public String getOutput() {
        return output;
    }

    public NodeRun setOutput(String output) {
        this.output = output;
        return this;
    }

    public String getErrorType() {
        return errorType;
    }

    public NodeRun setErrorType(String errorType) {
        this.errorType = errorType;
        return this;
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    public NodeRun setErrorMessage(String errorMessage) {
        this.errorMessage = errorMessage;
        return this;
    }

    public String getStackTrace() {
        return stackTrace;
    }

    public NodeRun setStackTrace(String stackTrace) {
        this.stackTrace = stackTrace;
        return this;
    }

    public long getDurationMs() {
        return durationMs;
    }

    public NodeRun setDurationMs(long durationMs) {
        this.durationMs = durationMs;
        return this;
    }
}
