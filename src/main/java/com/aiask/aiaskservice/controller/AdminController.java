
package com.aiask.aiaskservice.controller;

import com.aiask.aiaskservice.service.AdminService;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.*;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;

import java.util.Map;

@RestController
@RequestMapping("/api/admin")
@Tag(name = "管理员接口", description = "提供管理用户和记录的功能，如清除记录和查询用户列表")
public class AdminController {

    @Resource
    private AdminService adminService;

    @Operation(summary = "删除问答记录", description = "可指定用户名删除该用户的问答记录，若不传则删除所有用户记录")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "删除成功"),
            @ApiResponse(responseCode = "500", description = "服务端异常")
    })
    @DeleteMapping("/records")
    public Map<String, Object> deleteRecords(
            @RequestParam(required = false)
            @Parameter(description = "可选参数：指定要清除记录的用户名，不传则清除所有记录")
            String username) {
        return adminService.clearRecords(username);
    }

    @Operation(summary = "查询所有用户", description = "获取所有用户信息（适用于管理后台）")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "查询成功"),
            @ApiResponse(responseCode = "500", description = "服务端异常")
    })
    @GetMapping("/users")
    public Map<String, Object> getAllUsers() {
        return adminService.getAllUsers();
    }
}
