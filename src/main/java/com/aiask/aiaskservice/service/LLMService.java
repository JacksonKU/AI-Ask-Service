package com.aiask.aiaskservice.service;

import com.aiask.aiaskservice.entity.QuestionRecord;
import com.aiask.aiaskservice.repository.QuestionRecordRepository;
import com.aiask.aiaskservice.repository.UserRepository;
import com.aiask.aiaskservice.util.RedisUtils;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.util.DigestUtils;
import org.springframework.web.client.RestTemplate;

import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.TimeUnit;
import org.springframework.context.annotation.Profile;

@Service
@Profile("!perf")
public class LLMService {

    @Value("${openrouter.api.key}")
    private String openrouterApiKey;

    @Value("${claude.api.key}")
    private String claudeApiKey;

//    因为后面做了切面限流，所以把原始的固定限流默认关闭，如果后面想开启再开
    @Value("${feature.legacyRateLimit:false}")   // <<< 开关，默认 false
    private boolean legacyRateLimit;

    private static final String OPENROUTER_API_URL = "https://openrouter.ai/api/v1/chat/completions";

    private final RedisUtils redisUtils;
    private final UserRepository userRepository;
    private final QuestionRecordRepository questionRecordRepository;

    public LLMService(RedisUtils redisUtils, UserRepository userRepository, QuestionRecordRepository questionRecordRepository) {
        this.redisUtils = redisUtils;
        this.userRepository = userRepository;
        this.questionRecordRepository = questionRecordRepository;
    }

    public Map<String, Object> answer(String username, String question) {
        try {
            if (legacyRateLimit) {
                // 限流逻辑
                String limitKey = "rate_limit:" + username;
                boolean allowed = redisUtils.isAllowed(limitKey, 3, 60);
                if (!allowed) {
                    return Map.of("error", "请求过于频繁，请稍后再试");
                }
            }

            //缓存命中逻辑
            String rawKey = username + ":" + question;
            String cacheKey = "qa:" + DigestUtils.md5DigestAsHex(rawKey.getBytes());
            String cached = redisUtils.get(cacheKey);
            if (cached != null) {
                return Map.of("answer", cached, "cached", true);
            }

            // 模型选择
            String model = userRepository.findByUsername(username)
                    .map(user -> user.getPreferredModel() != null ? user.getPreferredModel() : "openai/gpt-3.5-turbo")
                    .orElse("openai/gpt-3.5-turbo");

            String apiKey;
            if ("claude".equalsIgnoreCase(model)) {
                model = "claude/claude-Sonnet-4";
                apiKey = claudeApiKey;
            } else {
                model = "openai/gpt-3.5-turbo";
                apiKey = openrouterApiKey;
            }

            // 调用大模型
            Map<String, Object> message = Map.of("role", "user", "content", question);
            Map<String, Object> body = Map.of(
                    "model", model,
                    "messages", List.of(message),
                    "temperature", 0.7
            );

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.set("Authorization", "Bearer " + apiKey);
            headers.set("HTTP-Referer", "http://localhost:8080");
            headers.set("X-Title", "AiAskService");

            HttpEntity<String> request = new HttpEntity<>(new ObjectMapper().writeValueAsString(body), headers);
            ResponseEntity<Map> response = new RestTemplate().postForEntity(OPENROUTER_API_URL, request, Map.class);

            List choices = (List) response.getBody().get("choices");
            Map choice = (Map) choices.get(0);
            String answer = (String) ((Map) choice.get("message")).get("content");

            redisUtils.set(cacheKey, answer.trim(), 5, TimeUnit.MINUTES);

            QuestionRecord record = new QuestionRecord();
            record.setUsername(username);
            record.setQuestion(question);
            record.setAnswer(answer.trim());
            record.setCreatedAt(LocalDateTime.now());
            questionRecordRepository.save(record);

            return Map.of("answer", answer.trim(), "cached", false);

        } catch (Exception e) {
            return Map.of("error", "调用失败：" + e.getMessage());
        }
    }
}
