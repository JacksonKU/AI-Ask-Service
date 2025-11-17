package com.aiask.aiaskservice.controller;

import com.aiask.aiaskservice.dto.AskRequestDTO;
import com.aiask.aiaskservice.service.AskService;

import jakarta.annotation.Resource;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.context.request.async.DeferredResult;
import org.springframework.security.access.prepost.PreAuthorize;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;

import java.security.Principal;
import java.util.Map;

import com.aiask.aiaskservice.util.ratelimit.RateLimit;
import com.aiask.aiaskservice.util.ratelimit.Scope;
import com.aiask.aiaskservice.util.ratelimit.RateLimits;


@RestController
@RequestMapping("/api")
@Tag(name = "问答接口", description = "用户向大模型提问并查看历史记录")
@SecurityRequirement(name = "BearerAuth")
public class AskController {

    @Resource
    private AskService askService;

    @Operation(
            summary = "提问接口",
            description = "用户向大模型发送问题，系统异步处理并返回回答。该接口为异步接口，返回 DeferredResult。"
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "请求成功，回答将异步返回"),
            @ApiResponse(responseCode = "401", description = "未授权，用户未登录或Token失效"),
            @ApiResponse(responseCode = "403", description = "无访问权限，用户非 ROLE_USER")
    })
    @PreAuthorize("hasAuthority('ROLE_USER')")
    @RateLimits({
//            在压测的时候我们临时吧这个限流接口注释掉
//            @RateLimit(name = "ask-per-minute", limit = 20,  windowSeconds = 60,    scope = Scope.USER),
//            @RateLimit(name = "ask-per-day",    limit = 200, windowSeconds = 86400, scope = Scope.USER)
    })
    @PostMapping(value = "/ask", produces = "application/json")
    public DeferredResult<Map<String, Object>> askQuestion(
            @RequestBody AskRequestDTO dto,
            @Parameter(hidden = true) Principal principal) {

        String username = principal.getName();

        System.out.println("当前 Principal 用户名: " + username);
        System.out.println("当前认证信息: " + SecurityContextHolder.getContext().getAuthentication());

        return askService.answerQuestionAsync(username, dto.getQuestion());
    }

    @Operation(
            summary = "查看提问历史",
            description = "分页获取当前登录用户的历史提问记录和回答"
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "查询成功"),
            @ApiResponse(responseCode = "401", description = "未授权")
    })
    @GetMapping("/history")
    public Map<String, Object> getHistory(
            @RequestParam(defaultValue = "0")
            @Parameter(description = "页码，从0开始") int page,
            @RequestParam(defaultValue = "10")
            @Parameter(description = "每页大小") int size,
            @Parameter(hidden = true) Principal principal) {

        String username = principal.getName();
        return askService.getHistory(username, page, size);
    }
}
