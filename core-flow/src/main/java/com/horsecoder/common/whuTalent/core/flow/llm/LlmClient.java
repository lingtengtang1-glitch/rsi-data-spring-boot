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
 * 大模型客户端（OpenAI 兼容接口）。
 * <p>
 * 调用 {@code POST {baseUrl}/chat/completions}，返回 choices[0].message.content。
 * 配置来自 {@link LlmProperties}（启动时绑定，不在每次调用时读文件）。
 */
@Component
public class LlmClient {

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

    /**
     * 发一次对话，返回模型输出文本（已去掉 markdown 代码块包裹）。
     */
    public String chat(String systemPrompt, String userPrompt) {
        if (!props.isConfigured()) {
            throw new LlmException("大模型未配置：请设置 llm.base-url 与 llm.model（application-dev.yaml 或环境变量 LLM_BASE_URL / LLM_MODEL）");
        }
        if (!props.hasApiKey()) {
            throw new LlmException("LLM_API_KEY 未配置：请设置环境变量 LLM_API_KEY（不要写进代码或仓库）");
        }

        JSONObject body = new JSONObject();
        body.put("model", props.getModel());
        body.put("temperature", props.getTemperature());
        body.put("max_tokens", props.getMaxTokens());

        JSONArray messages = new JSONArray();
        messages.add(message("system", systemPrompt));
        messages.add(message("user", userPrompt));
        body.put("messages", messages);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setBearerAuth(props.getApiKey());
        HttpEntity<String> request = new HttpEntity<String>(body.toJSONString(), headers);

        String url = trimTrailingSlash(props.getBaseUrl()) + "/chat/completions";
        RuntimeException last = null;
        for (int attempt = 0; attempt <= props.getMaxRetries(); attempt++) {
            try {
                ResponseEntity<String> response = rest.postForEntity(url, request, String.class);
                JSONObject json = JSON.parseObject(response.getBody());
                if (json == null || json.getJSONArray("choices") == null
                        || json.getJSONArray("choices").isEmpty()) {
                    throw new LlmException("模型返回结构异常: " + brief(response.getBody()));
                }
                String content = json.getJSONArray("choices").getJSONObject(0)
                        .getJSONObject("message").getString("content");
                return stripCodeFence(content);
            } catch (RuntimeException e) {
                last = e;
                sleep(1000L * (attempt + 1));
            }
        }
        throw new LlmException("调用模型失败: " + (last == null ? "未知错误" : last.getMessage()), last);
    }

    // ==================== 内部 ====================

    private static JSONObject message(String role, String content) {
        JSONObject m = new JSONObject();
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
        return s.length() <= 200 ? s : s.substring(0, 200) + "...";
    }

    private static void sleep(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
