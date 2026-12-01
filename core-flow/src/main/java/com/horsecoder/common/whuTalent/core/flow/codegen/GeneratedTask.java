package com.horsecoder.common.whuTalent.core.flow.codegen;

import java.io.File;

/**
 * 一次「需求 → Java 编排 → 编译 → 注册」的结果。
 */
public class GeneratedTask {

    private boolean ok;
    private String taskName;
    private String className;
    private String sourcePath;
    private String promptPath;
    private int sourceLength;
    private boolean compileOk;
    private String diagnostics;
    private long compileMs;
    private boolean registered;
    private long elapsedMs;
    private String error;

    public boolean isOk() {
        return ok;
    }

    public void setOk(boolean ok) {
        this.ok = ok;
    }

    public String getTaskName() {
        return taskName;
    }

    public void setTaskName(String taskName) {
        this.taskName = taskName;
    }

    public String getClassName() {
        return className;
    }

    public void setClassName(String className) {
        this.className = className;
    }

    public String getSourcePath() {
        return sourcePath;
    }

    public void setSourcePath(String sourcePath) {
        this.sourcePath = sourcePath;
    }

    public String getPromptPath() {
        return promptPath;
    }

    public void setPromptPath(String promptPath) {
        this.promptPath = promptPath;
    }

    public int getSourceLength() {
        return sourceLength;
    }

    public void setSourceLength(int sourceLength) {
        this.sourceLength = sourceLength;
    }

    public boolean isCompileOk() {
        return compileOk;
    }

    public void setCompileOk(boolean compileOk) {
        this.compileOk = compileOk;
    }

    public String getDiagnostics() {
        return diagnostics;
    }

    public void setDiagnostics(String diagnostics) {
        this.diagnostics = diagnostics;
    }

    public long getCompileMs() {
        return compileMs;
    }

    public void setCompileMs(long compileMs) {
        this.compileMs = compileMs;
    }

    public boolean isRegistered() {
        return registered;
    }

    public void setRegistered(boolean registered) {
        this.registered = registered;
    }

    public long getElapsedMs() {
        return elapsedMs;
    }

    public void setElapsedMs(long elapsedMs) {
        this.elapsedMs = elapsedMs;
    }

    public String getError() {
        return error;
    }

    public void setError(String error) {
        this.error = error;
    }

    /** 源码文件路径（便于前端展示） */
    public File sourceFile() {
        return sourcePath == null ? null : new File(sourcePath);
    }
}
