package com.aiask.aiaskservice.service;

import jakarta.annotation.Resource;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.web.context.request.async.DeferredResult;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import java.util.concurrent.CompletableFuture;
import org.springframework.security.core.context.SecurityContext;

import java.util.Map;

@Service
public class AsyncTaskService {

    @Resource
    private LLMService llmService;

    @Async("taskExecutor")
    public void runAnswer(String username, String question, DeferredResult<Map<String, Object>> result) {
        try {
            Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
            System.out.println(">>> 当前线程身份信息：" + authentication);
            System.out.println(">>> 进入异步线程，开始回答问题：" + question);
            System.out.println(">>> 异步线程中 SecurityContext 信息: " + SecurityContextHolder.getContext().getAuthentication());

            Map<String, Object> answer = llmService.answer(username, question);

            System.out.println(">>> 获取到答案，准备返回客户端");
            System.out.println(">>> 最终返回的数据：" + answer);
            if (!result.isSetOrExpired()) {
                result.setResult(answer);
                System.out.println(">>> ✅ 已成功设置 DeferredResult 的结果！");
                System.out.println(">>> 当前线程: " + Thread.currentThread().getName());
                System.out.println(">>> 当前 SecurityContext 信息: " + SecurityContextHolder.getContext().getAuthentication());

            } else {
                System.out.println(">>> DeferredResult 已过期或已设置");
            }

        } catch (Exception e) {
            System.out.println(">>> 异步调用异常：" + e);
            e.printStackTrace();
            if (!result.isSetOrExpired()) {
                result.setErrorResult(Map.of("error", "调用失败：" + e.toString()));
            }
        }
        // ❌ 不需要手动清理 SecurityContextHolder
    }
}
