package com.horsecoder.common.whuTalent.core.flow.bridge;

/**
 * Python 技能调用失败时抛出。
 * <p>
 * 消息里保留 Python 的异常类型与消息，方便报告生成器归类。
 */
public class PythonSkillException extends Exception {

    private final String traceback;

    public PythonSkillException(String message, String traceback) {
        super(message);
        this.traceback = traceback;
    }

    public PythonSkillException(String message, Throwable cause) {
        super(message, cause);
        this.traceback = null;
    }

    /** Python 侧的完整堆栈（可能为 null） */
    public String getTraceback() {
        return traceback;
    }
}
