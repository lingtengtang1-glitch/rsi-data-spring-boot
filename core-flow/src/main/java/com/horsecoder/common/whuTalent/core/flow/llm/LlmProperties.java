package com.horsecoder.common.whuTalent.core.flow.llm;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 大模型配置。
 * <p>
 * 对应 {@code application-dev.yaml} 里的 {@code llm} 段：
 * <pre>
 * llm:
 *   base-url: ${LLM_BASE_URL:https://api.deepseek.com}
 *   api-key: ${LLM_API_KEY:}
 *   model: ${LLM_MODEL:deepseek-chat}
 * </pre>
 * 启动时绑定一次，之后调用都用内存里的值（不重复读文件）。
 */
@Component
@ConfigurationProperties(prefix = "llm")
public class LlmProperties {

    /** OpenAI 兼容接口根地址，如 https://api.deepseek.com */
    private String baseUrl = "";
    /** 协议：anthropic（/v1/messages）或 openai（/chat/completions） */
    private String protocol = "anthropic";
    /** 密钥，建议由环境变量 LLM_API_KEY 提供 */
    private String apiKey = "";
    /** 模型名，如 deepseek-chat */
    private String model = "";
    /** 温度：生成代码用 0，尽量稳定 */
    private double temperature = 0.0;
    /** 单次生成的最大 token */
    private int maxTokens = 4096;
    private int connectTimeoutMs = 10000;
    /** 读超时：生成代码可能要几十秒 */
    private int readTimeoutMs = 60000;
    /** 失败重试次数 */
    private int maxRetries = 2;

    /** 是否已经配置好可用的密钥 */
    public boolean hasApiKey() {
        return apiKey != null && !apiKey.trim().isEmpty();
    }

    public boolean isConfigured() {
        return baseUrl != null && !baseUrl.trim().isEmpty()
                && model != null && !model.trim().isEmpty();
    }

    public String getBaseUrl() {
        return baseUrl;
    }

    public void setBaseUrl(String baseUrl) {
        this.baseUrl = baseUrl;
    }

    public String getProtocol() {
        return protocol;
    }

    public void setProtocol(String protocol) {
        this.protocol = protocol;
    }

    public String getApiKey() {
        return apiKey;
    }

    public void setApiKey(String apiKey) {
        this.apiKey = apiKey;
    }

    public String getModel() {
        return model;
    }

    public void setModel(String model) {
        this.model = model;
    }

    public double getTemperature() {
        return temperature;
    }

    public void setTemperature(double temperature) {
        this.temperature = temperature;
    }

    public int getMaxTokens() {
        return maxTokens;
    }

    public void setMaxTokens(int maxTokens) {
        this.maxTokens = maxTokens;
    }

    public int getConnectTimeoutMs() {
        return connectTimeoutMs;
    }

    public void setConnectTimeoutMs(int connectTimeoutMs) {
        this.connectTimeoutMs = connectTimeoutMs;
    }

    public int getReadTimeoutMs() {
        return readTimeoutMs;
    }

    public void setReadTimeoutMs(int readTimeoutMs) {
        this.readTimeoutMs = readTimeoutMs;
    }

    public int getMaxRetries() {
        return maxRetries;
    }

    public void setMaxRetries(int maxRetries) {
        this.maxRetries = maxRetries;
    }
}
