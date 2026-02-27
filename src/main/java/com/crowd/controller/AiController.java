package com.crowd.controller;

import com.crowd.entity.AiChatLog;
import com.crowd.mapper.AiChatMapper;
import com.google.genai.Client;
import com.google.genai.types.GenerateContentResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestTemplate;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/ai")
@CrossOrigin
public class AiController {

    @Autowired
    private AiChatMapper aiChatMapper;

    @Value("${ai.provider:gemini}")
    private String aiProvider;

    @Value("${ai.gemini.api-key:}")
    private String geminiApiKey;

    @Value("${ai.gemini.model:gemini-2.0-flash}")
    private String geminiModel;

    @Value("${ai.deepseek.api-key:}")
    private String deepseekApiKey;

    @Value("${ai.deepseek.model:deepseek-chat}")
    private String deepseekModel;

    private static final String SYSTEM_PROMPT = "你是一个专业的人群监测系统助手，请简短回答关于人流、安防的问题。";

    @PostMapping("/chat")
    public Map<String, Object> chat(@RequestBody Map<String, String> body) {
        String userMessage = body.get("message");
        Map<String, Object> res = new HashMap<>();

        // 1. 记录日志 - 提问
        AiChatLog log = new AiChatLog();
        log.setUserQuestion(userMessage);
        log.setCreateTime(LocalDateTime.now());

        try {
            // 2. 调用大模型 API（支持 Gemini / DeepSeek，DeepSeek 国内直连）
            String aiReply = callLLM(userMessage);

            // 3. 记录日志 - 回答
            log.setAiResponse(aiReply);
            aiChatMapper.insert(log);

            res.put("reply", aiReply);
            res.put("status", "success");

        } catch (Exception e) {
            e.printStackTrace();
            log.setAiResponse("Error: " + e.getMessage());
            aiChatMapper.insert(log);

            String errMsg = "抱歉，AI 暂时无法连接。";
            if (e instanceof HttpClientErrorException) {
                int code = ((HttpClientErrorException) e).getStatusCode().value();
                if (code == 402) {
                    errMsg = "DeepSeek 账户余额不足，请前往 https://platform.deepseek.com 充值后再试。";
                } else if (code == 401) {
                    errMsg = "DeepSeek API Key 无效或已过期，请检查 application.yml 中的 ai.deepseek.api-key。";
                }
            } else if (e.getMessage() != null && e.getMessage().contains("Insufficient Balance")) {
                errMsg = "DeepSeek 账户余额不足，请前往 https://platform.deepseek.com 充值后再试。";
            } else if (e.getMessage() != null && e.getMessage().contains("HTTP")) {
                errMsg += "若使用 Gemini，请配置代理或 VPN；可改用 DeepSeek（application.yml 中 ai.provider: deepseek）。";
            }
            res.put("reply", errMsg);
            res.put("status", "error");
        }

        return res;
    }

    /**
     * 根据配置调用 Gemini 或 DeepSeek
     */
    private String callLLM(String userMessage) {
        if ("deepseek".equalsIgnoreCase(aiProvider)) {
            return callDeepSeek(userMessage);
        }
        try {
            return callGemini(userMessage);
        } catch (Exception e) {
            // Gemini 失败时尝试 DeepSeek 兜底（若已配置 key）
            if (deepseekApiKey != null && !deepseekApiKey.isEmpty()) {
                try {
                    return callDeepSeek(userMessage);
                } catch (Exception ignored) {
                }
            }
            throw e;
        }
    }

    /** 使用 Google GenAI SDK 调用 Gemini（需代理/VPN） */
    private String callGemini(String userMessage) {
        String apiKey = geminiApiKey;
        if (apiKey == null || apiKey.isEmpty()) {
            apiKey = System.getenv("GEMINI_API_KEY");
        }
        if (apiKey == null || apiKey.isEmpty()) {
            apiKey = System.getenv("GOOGLE_API_KEY");
        }
        if (apiKey == null || apiKey.isEmpty()) {
            throw new IllegalStateException("未配置 Gemini API Key，请在 application.yml 或环境变量中设置");
        }

        Client client = Client.builder().apiKey(apiKey).build();
        String prompt = SYSTEM_PROMPT + "\n\n用户问题：" + userMessage;

        GenerateContentResponse response = client.models.generateContent(
                geminiModel, prompt, null);

        String text = response.text();
        return (text != null && !text.isEmpty()) ? text : "AI 没有返回有效内容";
    }

    /** 使用 DeepSeek API（国内直连，OpenAI 兼容格式） */
    private String callDeepSeek(String userMessage) {
        if (deepseekApiKey == null || deepseekApiKey.isEmpty()) {
            throw new IllegalStateException(
                    "未配置 DeepSeek API Key。请在 application.yml 中设置 ai.deepseek.api-key，" +
                    "或设置环境变量 DEEPSEEK_API_KEY。Key 可从 https://platform.deepseek.com 获取");
        }

        RestTemplate rest = new RestTemplate();
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("Authorization", "Bearer " + deepseekApiKey);

        List<Map<String, String>> messages = new ArrayList<>();
        Map<String, String> sysMsg = new HashMap<>();
        sysMsg.put("role", "system");
        sysMsg.put("content", SYSTEM_PROMPT);
        messages.add(sysMsg);
        Map<String, String> userMsg = new HashMap<>();
        userMsg.put("role", "user");
        userMsg.put("content", userMessage);
        messages.add(userMsg);

        Map<String, Object> body = new HashMap<>();
        body.put("model", deepseekModel);
        body.put("messages", messages);
        body.put("max_tokens", 1024);

        HttpEntity<Map<String, Object>> entity = new HttpEntity<>(body, headers);
        ResponseEntity<Map> resp = rest.postForEntity(
                "https://api.siliconflow.cn/v1/chat/completions", entity, Map.class);

        if (resp.getBody() != null) {
            List<?> choices = (List<?>) resp.getBody().get("choices");
            if (choices != null && !choices.isEmpty()) {
                Map<?, ?> choice = (Map<?, ?>) choices.get(0);
                Map<?, ?> msg = (Map<?, ?>) choice.get("message");
                String content = (String) msg.get("content");
                return (content != null && !content.isEmpty()) ? content : "AI 没有返回有效内容";
            }
        }
        return "AI 没有返回有效内容";
    }
}