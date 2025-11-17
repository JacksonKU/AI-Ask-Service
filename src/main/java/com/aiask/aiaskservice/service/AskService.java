//
//package com.aiask.aiaskservice.service;
//// Spring
//import org.springframework.beans.factory.annotation.Value;
//import org.springframework.stereotype.Service;
//import org.springframework.web.context.request.async.DeferredResult;
//import org.springframework.data.domain.Page;
//import org.springframework.data.domain.PageRequest;
//import org.springframework.data.domain.Pageable;
//
//import com.aiask.aiaskservice.util.RedisUtils;
//import com.fasterxml.jackson.core.type.TypeReference;
//import com.fasterxml.jackson.databind.ObjectMapper;
//import org.springframework.data.domain.Sort;
//import java.util.concurrent.TimeUnit;
//
//
//// Java Util
//import java.util.*;
//import java.util.stream.Collectors;
//import java.util.concurrent.TimeUnit;
//
//// Project
//import com.aiask.aiaskservice.entity.QuestionRecord;
//import com.aiask.aiaskservice.repository.QuestionRecordRepository;
//
//import jakarta.annotation.Resource;
//@Service
//public class AskService {
//
//    @Resource
//    private AsyncTaskService asyncTaskService;
//
//
//    public DeferredResult<Map<String, Object>> answerQuestionAsync(String username, String question) {
//    DeferredResult<Map<String, Object>> result = new DeferredResult<>(90_000L); // 设置超时时间
//
//    // 设置超时返回内容
//    result.onTimeout(() -> {
//        System.out.println(">>> 响应超时！");
//        result.setErrorResult(Map.of("error", "响应超时，请稍后重试"));
//    });
//
//    result.onCompletion(() -> {
//        System.out.println(">>> DeferredResult 已完成（说明响应已返回或被中断）");
//    });
//
//    System.out.println(">>> 当前传入 username: " + username);
//
//    asyncTaskService.runAnswer(username, question, result);
//
//    return result;
//}
//
//
//    private final QuestionRecordRepository questionRecordRepository;
//
//    public AskService(QuestionRecordRepository questionRecordRepository) {
//        this.questionRecordRepository = questionRecordRepository;
//    }
//
//    public Map<String, Object> getHistory(String username, int page, int size) {
//        Pageable pageable = PageRequest.of(page, size);
//        Page<QuestionRecord> records = questionRecordRepository.findByUsername(username, pageable);
//
//        List<Map<String, Object>> data = records.getContent().stream().map(record -> {
//            Map<String, Object> map = new HashMap<>();
//            map.put("question", record.getQuestion());
//            map.put("answer", record.getAnswer());
//            map.put("createdAt", record.getCreatedAt());
//            return map;
//        }).collect(Collectors.toList());
//
//        return Map.of(
//                "page", page,
//                "size", size,
//                "total", records.getTotalElements(),
//                "records", data
//        );
//    }
//
//}

package com.aiask.aiaskservice.service;

import com.aiask.aiaskservice.entity.QuestionRecord;
import com.aiask.aiaskservice.repository.QuestionRecordRepository;
import com.aiask.aiaskservice.util.RedisUtils;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

import jakarta.annotation.Resource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.web.context.request.async.DeferredResult;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

import com.fasterxml.jackson.databind.ObjectMapper;


@Service
public class AskService {

    @Resource
    private AsyncTaskService asyncTaskService;

    private final QuestionRecordRepository questionRecordRepository;
    private final RedisUtils redisUtils;  // 构造器注入
    private final ObjectMapper objectMapper;

//    public AskService(QuestionRecordRepository questionRecordRepository,
//                      RedisUtils redisUtils) {
//        this.questionRecordRepository = questionRecordRepository;
//        this.redisUtils = redisUtils;
//    }

    public AskService(QuestionRecordRepository questionRecordRepository,
                      RedisUtils redisUtils,
                      ObjectMapper objectMapper) {
        this.questionRecordRepository = questionRecordRepository;
        this.redisUtils = redisUtils;
        this.objectMapper = objectMapper;
    }

    public DeferredResult<Map<String, Object>> answerQuestionAsync(String username, String question) {
        DeferredResult<Map<String, Object>> result = new DeferredResult<>(90_000L);
        result.onTimeout(() -> result.setErrorResult(Map.of("error", "响应超时，请稍后重试")));
        result.onCompletion(() -> {});
        asyncTaskService.runAnswer(username, question, result);
        return result;
    }

    public Map<String, Object> getHistory(String username, int page, int size) {
        String cacheKey = String.format("history:%s:%d:%d", username, page, size);

        // 1) 读缓存
        String cachedJson = redisUtils.get(cacheKey);
        if (cachedJson != null) {
            System.out.println("[HISTORY] cache HIT -> " + cacheKey);   // ★
            try {
                return new ObjectMapper().readValue(
                        cachedJson, new TypeReference<Map<String, Object>>() {});
            } catch (Exception e) {e.printStackTrace();}
        }
        System.out.println("[HISTORY] cache MISS -> " + cacheKey);      // ★

        // 2) 查数据库（按时间倒序）
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<QuestionRecord> records = questionRecordRepository.findByUsername(username, pageable);

        List<Map<String, Object>> data = records.getContent().stream().map(record -> {
            Map<String, Object> m = new HashMap<>();
            m.put("question", record.getQuestion());
            m.put("answer", record.getAnswer());
            m.put("createdAt", record.getCreatedAt());
            return m;
        }).collect(Collectors.toList());

        Map<String, Object> result = Map.of(
                "page", page,
                "size", size,
                "total", records.getTotalElements(),
                "records", data
        );

        // 3) 写缓存（TTL 60s）
//        try {
//            redisUtils.set(cacheKey, new ObjectMapper().writeValueAsString(result), 60, TimeUnit.SECONDS);
//        } catch (Exception ignore) {}
//        这个是调试打出运行指令版本
        try {
            redisUtils.set(cacheKey, objectMapper.writeValueAsString(result), 60, TimeUnit.SECONDS);
            System.out.println("[HISTORY] cache SET  -> " + cacheKey);   // ★
        } catch (Exception e) {
            e.printStackTrace();  // 先不要吞异常，看看是否写入报错
        }

        return result;
    }
}
