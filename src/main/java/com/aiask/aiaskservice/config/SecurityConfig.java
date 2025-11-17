//
//package com.aiask.aiaskservice.config;
//
//import com.aiask.aiaskservice.security.JwtAuthenticationFilter;
//import jakarta.servlet.DispatcherType;
//import lombok.SneakyThrows;
//import org.slf4j.MDC;
//import org.springframework.context.annotation.Bean;
//import org.springframework.context.annotation.Configuration;
//import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
//import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
//import org.springframework.security.config.http.SessionCreationPolicy;
//import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
//import org.springframework.security.crypto.password.PasswordEncoder;
//import org.springframework.security.web.SecurityFilterChain;
//import org.springframework.security.config.annotation.web.builders.HttpSecurity;
//import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
//
//import java.nio.charset.StandardCharsets;
//
//@EnableWebSecurity
//@EnableMethodSecurity
//@Configuration
//public class SecurityConfig {
//
//    @Bean
//    public PasswordEncoder passwordEncoder() {
//        return new BCryptPasswordEncoder();
//    }
//
//    @Bean
//    public JwtAuthenticationFilter jwtAuthenticationFilter() {
//        // 保持你原来的过滤器实现
//        return new JwtAuthenticationFilter();
//    }
//
//    @Bean
//    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
//        return http
//                // JWT 场景建议无状态
//                .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
//                .csrf(csrf -> csrf.disable())
//
//                .authorizeHttpRequests(auth -> auth
//                        .dispatcherTypeMatchers(DispatcherType.ASYNC).permitAll()
//                        .requestMatchers(
//                                "/swagger-ui/**",
//                                "/swagger-ui.html",
//                                "/v3/api-docs/**",
//                                "/v3/api-docs",
//                                "/swagger-resources/**",
//                                "/webjars/**"
//                        ).permitAll()
//                        .requestMatchers("/api/register", "/api/login").permitAll()
//                        .requestMatchers("/api/test/**").permitAll()
//                        .requestMatchers("/api/ask").hasRole("USER") // 等价 hasAuthority("ROLE_USER")
//                        .requestMatchers("/api/admin/**").authenticated()
//                        .anyRequest().authenticated()
//                )
//
//                // 统一 401/403 JSON；不依赖 handlers Bean
//                .exceptionHandling(ex -> ex
//                        .authenticationEntryPoint((req, resp, e) -> writeJson(resp, 401, "未授权",
//                                e.getMessage(), req.getRequestURI()))
//                        .accessDeniedHandler((req, resp, e) -> writeJson(resp, 403, "无访问权限",
//                                e.getMessage(), req.getRequestURI()))
//                )
//
//                // 把 JWT 过滤器加到 UsernamePasswordAuthenticationFilter 之前
//                .addFilterBefore(jwtAuthenticationFilter(), UsernamePasswordAuthenticationFilter.class)
//
//                .build();
//    }
//
//    @SneakyThrows
//    private void writeJson(jakarta.servlet.http.HttpServletResponse resp,
//                           int status, String error, String message, String path) {
//        String traceId = MDC.get("traceId"); // 由 TraceIdFilter 放入
//        resp.setStatus(status);
//        resp.setCharacterEncoding(StandardCharsets.UTF_8.name());
//        resp.setContentType("application/json;charset=UTF-8");
//        if (traceId != null && resp.getHeader("X-Trace-Id") == null) {
//            resp.setHeader("X-Trace-Id", traceId);
//        }
//        // 简单手写 JSON，避免额外依赖
//        String json = String.format(
//                "{\"timestamp\":\"%s\",\"status\":%d,\"error\":\"%s\",\"message\":\"%s\",\"path\":\"%s\",\"traceId\":\"%s\"}",
//                java.time.LocalDateTime.now(), status, escape(error), escape(message), escape(path),
//                traceId == null ? "" : traceId
//        );
//        resp.getWriter().write(json);
//    }
//
//    // 极简转义，避免输出中出现引号导致 JSON 破坏
//    private String escape(String s) {
//        if (s == null) return "";
//        return s.replace("\\", "\\\\").replace("\"", "\\\"");
//    }
//}


package com.aiask.aiaskservice.config;

import com.aiask.aiaskservice.security.JsonAuthHandlers;
import com.aiask.aiaskservice.security.JwtAuthenticationFilter;
import jakarta.servlet.DispatcherType;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

import org.springframework.context.annotation.Profile;

@RequiredArgsConstructor
@EnableWebSecurity
@EnableMethodSecurity
@Configuration
public class SecurityConfig {

    /** Json 化 401/403 的组件（由 Spring 自动注入） */
    private final JsonAuthHandlers jsonHandlers;

    /** 供 UserService 等处注入，修复你之前的启动报错 */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    /** 把 handlers 注入到过滤器里 */
    @Bean
    public JwtAuthenticationFilter jwtAuthenticationFilter() {
        return new JwtAuthenticationFilter(jsonHandlers);
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
                // JWT 场景建议无状态
                .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .csrf(csrf -> csrf.disable())

                .authorizeHttpRequests(auth -> auth
                        .dispatcherTypeMatchers(DispatcherType.ASYNC).permitAll()
                        .requestMatchers(
                                "/swagger-ui/**", "/swagger-ui.html",
                                "/v3/api-docs/**", "/v3/api-docs",
                                "/swagger-resources/**", "/webjars/**"
                        ).permitAll()
                        .requestMatchers("/api/register", "/api/login").permitAll()
                        .requestMatchers("/api/test/**").permitAll()
                        .requestMatchers("/api/ask").hasRole("USER")     // 等价 hasAuthority("ROLE_USER")
                        .requestMatchers("/api/admin/**").hasRole("ADMIN")
                        .anyRequest().authenticated()
                )

                // 统一 401/403 JSON
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint(jsonHandlers.authenticationEntryPoint())
                        .accessDeniedHandler(jsonHandlers.accessDeniedHandler())
                )

                // JWT 过滤器插在 UsernamePasswordAuthenticationFilter 之前
                .addFilterBefore(jwtAuthenticationFilter(), UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }
}
