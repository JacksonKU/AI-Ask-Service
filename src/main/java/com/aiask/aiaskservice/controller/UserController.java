package com.aiask.aiaskservice.controller;

import java.util.Map;
import java.security.Principal;

import com.aiask.aiaskservice.dto.UserDTO;
import com.aiask.aiaskservice.service.UserService;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;

import com.aiask.aiaskservice.util.ratelimit.RateLimit;
import com.aiask.aiaskservice.util.ratelimit.Scope;

import jakarta.validation.Valid;


@RestController
@RequestMapping("/api")
@Tag(name = "用户接口", description = "注册、登录、模型切换等用户相关操作")
public class UserController {

    @Autowired
    private UserService userService;

    @Operation(summary = "用户注册", description = "使用用户名和密码进行注册，用户名必须唯一")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "注册成功"),
            @ApiResponse(responseCode = "400", description = "参数错误或请求格式非法"),
            @ApiResponse(responseCode = "409", description = "用户名已存在")
    })

    @RateLimit(name="register-ip", limit=50, windowSeconds=3600, scope=Scope.IP)
    @PostMapping("/register")
    public String register(
            @RequestBody @Valid
            @Parameter(description = "用户注册信息，包含用户名和密码", required = true)
            UserDTO dto) {
        System.out.println("调用了 register 接口，用户名是：" + dto.getUsername());
        userService.register(dto);
        return "注册成功";
    }

    @Operation(summary = "用户登录", description = "使用用户名和密码进行登录，成功后返回 JWT Token")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "登录成功"),
            @ApiResponse(responseCode = "400", description = "请求参数不合法"),
            @ApiResponse(responseCode = "401", description = "用户名或密码错误")
    })
    @RateLimit(name="login-ip", limit=10, windowSeconds=300, scope=Scope.IP)
    @PostMapping("/login")
    public Map<String, Object> login(
            @RequestBody @Valid @Parameter(description = "用户登录信息", required = true)
            UserDTO dto) {
        return userService.login(dto);
    }

    @Operation(summary = "切换大模型", description = "登录后切换当前使用的大语言模型，目前只支持GPT与Claude")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "模型切换成功"),
            @ApiResponse(responseCode = "400", description = "模型名称无效或切换失败")
    })
    @PostMapping("/switch-model")
    public Map<String, Object> switchModel(
            @RequestParam
            @Parameter(description = "目标模型名称，例如openai/gpt-3.5-turbo、claude/claude-Sonnet-4", required = true)
            String model,
            Principal principal) {
        String username = principal.getName();
        try {
            String message = userService.switchModel(username, model);
            return Map.of("message", message);
        } catch (Exception e) {
            return Map.of("error", "模型切换失败：" + e.getMessage());
        }
    }
}
