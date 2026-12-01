package com.horsecoder.common.whuTalent.core.flow.llm;

/**
 * 大模型调用异常。
 */
public class LlmException extends RuntimeException {

    public LlmException(String message) {
        super(message);
    }

    public LlmException(String message, Throwable cause) {
        super(message, cause);
    }
}
