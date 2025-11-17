//package com.aiask.aiaskservice.security;
//import com.fasterxml.jackson.databind.ObjectMapper;
//import org.slf4j.MDC;
//import org.springframework.http.MediaType;
//import org.springframework.security.web.AuthenticationEntryPoint;
//import org.springframework.security.web.access.AccessDeniedHandler;
//import org.springframework.stereotype.Component;
//import jakarta.servlet.http.HttpServletResponse;
//import java.io.IOException;
//import java.time.LocalDateTime;
//import java.util.HashMap;
//import java.util.Map;
//
//@Component
//public class JsonAuthHandlers {
//
//    private final ObjectMapper mapper = new ObjectMapper();
//
//    public AuthenticationEntryPoint authenticationEntryPoint() {
//        return (request, response, authException) -> {
//            writeJson(response, HttpServletResponse.SC_UNAUTHORIZED,
//                    "未授权", authException.getMessage(), request.getRequestURI());
//        };
//    }
//
//    public AccessDeniedHandler accessDeniedHandler() {
//        return (request, response, accessDeniedException) -> {
//            writeJson(response, HttpServletResponse.SC_FORBIDDEN,
//                    "无访问权限", accessDeniedException.getMessage(), request.getRequestURI());
//        };
//    }
//
//    private void writeJson(HttpServletResponse resp, int status,
//                           String error, String message, String path) throws IOException {
//        resp.setStatus(status);
//        resp.setContentType(MediaType.APPLICATION_JSON_VALUE);
//        String traceId = MDC.get("traceId");
//        if (traceId != null) resp.setHeader("X-Trace-Id", traceId);
//
//        Map<String, Object> body = new HashMap<>();
//        body.put("timestamp", LocalDateTime.now());
//        body.put("status", status);
//        body.put("error", error);
//        body.put("message", message);
//        body.put("path", path);
//        body.put("traceId", traceId);
//
//        mapper.writeValue(resp.getWriter(), body);
//    }
//}
package com.aiask.aiaskservice.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.MDC;
import org.springframework.http.MediaType;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

@Component
public class JsonAuthHandlers {

    private final ObjectMapper mapper = new ObjectMapper();

    /** 401 - 未登录/Token 无效 */
    public AuthenticationEntryPoint authenticationEntryPoint() {
        return (req, resp, ex) ->
                write(resp, HttpServletResponse.SC_UNAUTHORIZED,
                        "未授权", ex == null ? "" : ex.getMessage(), req.getRequestURI());
    }

    /** 403 - 权限不足 */
    public AccessDeniedHandler accessDeniedHandler() {
        return (req, resp, ex) ->
                write(resp, HttpServletResponse.SC_FORBIDDEN,
                        "无访问权限", ex == null ? "" : ex.getMessage(), req.getRequestURI());
    }

    private void write(HttpServletResponse resp, int status,
                       String error, String message, String path) throws IOException {
        String traceId = MDC.get("traceId");

        resp.setStatus(status);
        resp.setCharacterEncoding(StandardCharsets.UTF_8.name());
        resp.setContentType(MediaType.APPLICATION_JSON_VALUE);
        if (traceId != null && resp.getHeader("X-Trace-Id") == null) {
            resp.setHeader("X-Trace-Id", traceId);
        }

        Map<String, Object> body = new HashMap<>();
        body.put("timestamp", LocalDateTime.now());
        body.put("status", status);
        body.put("error", error);
        body.put("message", message == null ? "" : message);
        body.put("path", path);
        body.put("traceId", traceId);

        mapper.writeValue(resp.getWriter(), body);
    }
}
