package com.horsecoder.common.whuTalent.core.flow.llm;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

/**
 * 大模型客户端，支持两种协议：
 * <ul>
 *   <li><b>anthropic</b>：POST {baseUrl}/v1/messages（DeepSeek 的 /anthropic 接口用这个）</li>
 *   <li><b>openai</b>：POST {baseUrl}/chat/completions</li>
 * </ul>
 * 由 {@code llm.protocol} 决定，默认 anthropic。
 */
@Component
public class LlmClient {

    private static final String ANTHROPIC_VERSION = "2023-06-01";

    private final LlmProperties props;
    private final RestTemplate rest;

    public LlmClient(LlmProperties props) {
        this.props = props;
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(props.getConnectTimeoutMs());
        factory.setReadTimeout(props.getReadTimeoutMs());
        this.rest = new RestTemplate(factory);
    }

    /** 是否可以直接调用（配置齐全） */
    public boolean ready() {
        return props.isConfigured() && props.hasApiKey();
    }

    /** 连通性自检：发一条极短的消息 */
    public String ping() {
        return chat("你是一个连通性检查助手。", "请只回复两个字符：OK");
    }

    /**
     * 发一次对话，返回模型输出文本（已去掉 markdown 代码块包裹）。
     */
    public String chat(String systemPrompt, String userPrompt) {
        if (!props.isConfigured()) {
            throw new LlmException("大模型未配置：请设置 llm.base-url 与 llm.model"
                    + "（application-dev.yaml 或环境变量 LLM_BASE_URL / LLM_MODEL）");
        }
        if (!props.hasApiKey()) {
            throw new LlmException("LLM_API_KEY 未配置：请设置环境变量 LLM_API_KEY（不要写进代码或仓库）");
        }
        if ("openai".equalsIgnoreCase(props.getProtocol())) {
            return chatOpenAi(systemPrompt, userPrompt);
        }
        return chatAnthropic(systemPrompt, userPrompt);
    }

    // ==================== Anthropic 协议 ====================

    private String chatAnthropic(String systemPrompt, String userPrompt) {
        JSONObject body = new JSONObject(true);
        body.put("model", props.getModel());
        body.put("max_tokens", props.getMaxTokens());
        body.put("temperature", props.getTemperature());
        body.put("system", systemPrompt);
        JSONArray messages = new JSONArray();
        JSONObject msg = new JSONObject(true);
        msg.put("role", "user");
        msg.put("content", userPrompt);
        messages.add(msg);
        body.put("messages", messages);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("x-api-key", props.getApiKey().trim());
        headers.set("anthropic-version", ANTHROPIC_VERSION);
        HttpEntity<String> request = new HttpEntity<String>(body.toJSONString(), headers);
        String url = trimTrailingSlash(props.getBaseUrl()) + "/v1/messages";

        return post(url, request, new Parser() {
            public String parse(String responseBody) {
                JSONObject json = JSON.parseObject(responseBody);
                JSONArray content = json.getJSONArray("content");
                if (content == null) {
                    throw new LlmException("模型返回没有 content 字段: " + brief(responseBody));
                }
                StringBuilder sb = new StringBuilder();
                for (int i = 0; i < content.size(); i++) {
                    JSONObject block = content.getJSONObject(i);
                    if ("text".equals(block.getString("type"))) {
                        sb.append(block.getString("text"));
                    }
                }
                if (sb.toString().trim().isEmpty()) {
                    throw new LlmException("模型只返回了 thinking，没有正文（max_tokens 可能太小）");
                }
                return sb.toString();
            }
        });
    }

    // ==================== OpenAI 协议 ====================

    private String chatOpenAi(String systemPrompt, String userPrompt) {
        JSONObject body = new JSONObject(true);
        body.put("model", props.getModel());
        body.put("temperature", props.getTemperature());
        body.put("max_tokens", props.getMaxTokens());
        JSONArray messages = new JSONArray();
        messages.add(message("system", systemPrompt));
        messages.add(message("user", userPrompt));
        body.put("messages", messages);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setBearerAuth(props.getApiKey().trim());
        HttpEntity<String> request = new HttpEntity<String>(body.toJSONString(), headers);
        String url = trimTrailingSlash(props.getBaseUrl()) + "/chat/completions";

        return post(url, request, new Parser() {
            public String parse(String responseBody) {
                JSONObject json = JSON.parseObject(responseBody);
                if (json.getJSONArray("choices") == null || json.getJSONArray("choices").isEmpty()) {
                    throw new LlmException("模型返回结构异常: " + brief(responseBody));
                }
                JSONObject message = json.getJSONArray("choices").getJSONObject(0).getJSONObject("message");
                String content = message.getString("content");
                if (content == null || content.trim().isEmpty()) {
                    String reasoning = message.getString("reasoning_content");
                    throw new LlmException("模型只返回了 reasoning_content，没有正文"
                            + (reasoning == null ? "" : "（推理 " + reasoning.length() + " 字）")
                            + "：请调大 llm.max-tokens");
                }
                return content;
            }
        });
    }

    // ==================== 公共 ====================

    private interface Parser {
        String parse(String responseBody);
    }

    private String post(String url, HttpEntity<String> request, Parser parser) {
        RuntimeException last = null;
        for (int attempt = 0; attempt <= props.getMaxRetries(); attempt++) {
            try {
                ResponseEntity<String> response = rest.postForEntity(url, request, String.class);
                String text = parser.parse(response.getBody());
                return stripCodeFence(text);
            } catch (RuntimeException e) {
                last = e;
                if (attempt < props.getMaxRetries()) {
                    sleep(1500L * (attempt + 1));
                }
            }
        }
        throw new LlmException("调用模型失败（" + url + "）: "
                + (last == null ? "未知错误" : last.getMessage()), last);
    }

    private static JSONObject message(String role, String content) {
        JSONObject m = new JSONObject(true);
        m.put("role", role);
        m.put("content", content);
        return m;
    }

    /** 模型常把代码包在 ```java ... ``` 里，这里剥掉 */
    static String stripCodeFence(String text) {
        if (text == null) {
            return null;
        }
        String t = text.trim();
        if (t.startsWith("```")) {
            int firstLine = t.indexOf('\n');
            if (firstLine > 0) {
                t = t.substring(firstLine + 1);
            }
            if (t.endsWith("```")) {
                t = t.substring(0, t.length() - 3);
            }
        }
        return t.trim();
    }

    private static String trimTrailingSlash(String s) {
        String t = s == null ? "" : s.trim();
        while (t.endsWith("/")) {
            t = t.substring(0, t.length() - 1);
        }
        return t;
    }

    private static String brief(String s) {
        if (s == null) {
            return "";
        }
        return s.length() <= 300 ? s : s.substring(0, 300) + "...";
    }

    private static void sleep(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
