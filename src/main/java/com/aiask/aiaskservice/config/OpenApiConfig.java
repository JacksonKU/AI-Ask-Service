//package com.aiask.aiaskservice.config;
//
//import io.swagger.v3.oas.models.OpenAPI;
//import io.swagger.v3.oas.models.info.Info;
//import org.springframework.context.annotation.Bean;
//import org.springframework.context.annotation.Configuration;
//
//@Configuration
//public class OpenApiConfig {
//
//    @Bean
//    public OpenAPI apiInfo() {
//        return new OpenAPI()
//                .info(new Info()
//                        .title("AI Ask 问答系统 API 文档")
//                        .description("基于 Spring Boot + JWT + Redis + LLM 的智能问答接口")
//                        .version("v1.0"));
//    }
//}
//
package com.aiask.aiaskservice.config;

import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@SecurityScheme(
        name = "BearerAuth",           // 这个名称将用于 SecurityRequirement
        type = SecuritySchemeType.HTTP,
        scheme = "bearer",             // 使用 HTTP Bearer 认证
        bearerFormat = "JWT"           // Bearer 格式为 JWT
)
public class OpenApiConfig {

    @Bean
    public OpenAPI apiInfo() {
        return new OpenAPI()
                .info(new Info()
                        .title("AI Ask 问答系统 API 文档")
                        .description("基于 Spring Boot + JWT + Redis + LLM 的智能问答接口")
                        .version("v1.0"));
    }
}
