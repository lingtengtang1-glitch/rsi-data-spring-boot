package com.horsecoder.common.whuTalent.core.flow.codegen;

import java.io.File;

/**
 * 一次 Java 源码编译的结果。
 */
public class CompileResult {

    /** 是否编译成功 */
    private boolean ok;
    /** 被编译的类名（不含包名） */
    private String className;
    /** 源码文件 */
    private File sourceFile;
    /** 编译产物目录（.class 所在） */
    private File classDir;
    /** 编译诊断信息（成功时为空，失败时含行号与原因） */
    private String diagnostics;
    /** 耗时毫秒 */
    private long elapsedMs;

    public boolean isOk() {
        return ok;
    }

    public void setOk(boolean ok) {
        this.ok = ok;
    }

    public String getClassName() {
        return className;
    }

    public void setClassName(String className) {
        this.className = className;
    }

    public File getSourceFile() {
        return sourceFile;
    }

    public void setSourceFile(File sourceFile) {
        this.sourceFile = sourceFile;
    }

    public File getClassDir() {
        return classDir;
    }

    public void setClassDir(File classDir) {
        this.classDir = classDir;
    }

    public String getDiagnostics() {
        return diagnostics;
    }

    public void setDiagnostics(String diagnostics) {
        this.diagnostics = diagnostics;
    }

    public long getElapsedMs() {
        return elapsedMs;
    }

    public void setElapsedMs(long elapsedMs) {
        this.elapsedMs = elapsedMs;
    }

    public String brief() {
        return "ok=" + ok
                + "，class=" + className
                + "，耗时=" + elapsedMs + "ms"
                + (ok ? "" : "，错误=" + diagnostics);
    }
}
