//package com.aiask.aiaskservice.controller;
//
//import com.aiask.aiaskservice.util.JwtUtils;
//import io.swagger.v3.oas.annotations.Operation;
//import io.swagger.v3.oas.annotations.tags.Tag;
//import io.swagger.v3.oas.annotations.responses.ApiResponse;
//import io.swagger.v3.oas.annotations.responses.ApiResponses;
//import org.springframework.web.bind.annotation.GetMapping;
//import org.springframework.web.bind.annotation.RequestMapping;
//import org.springframework.web.bind.annotation.RestController;
//
//@RestController
//@RequestMapping("/api/test")
//@Tag(name = "测试接口", description = "用于调试与测试 Token 签发")
//public class TokenTestController {
//
//    @Operation(
//            summary = "获取管理员测试 Token",
//            description = "返回一个伪造的管理员用户（admin）Token，方便前端/接口调试时手动添加 Authorization 头使用。"
//    )
//    @ApiResponses({
//            @ApiResponse(responseCode = "200", description = "成功生成 Token"),
//    })
//    @GetMapping("/admin-token")
//    public String getAdminToken() {
//        return JwtUtils.generateToken("admin");
//    }
//}
package com.aiask.aiaskservice.controller;

import com.aiask.aiaskservice.util.JwtUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/test")
@Tag(name = "测试接口", description = "用于开发阶段测试 JWT 生成")
public class TokenTestController {

    @Operation(summary = "获取 Admin 测试 Token", description = "生成一个管理员权限的 JWT Token，仅用于开发阶段测试 Swagger 授权")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "返回 JWT Token 字符串")
    })
    @GetMapping("/admin-token")
    public String getAdminToken() {
        return JwtUtils.generateToken("admin");
    }
}
