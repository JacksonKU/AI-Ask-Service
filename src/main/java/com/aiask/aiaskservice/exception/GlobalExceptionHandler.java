package com.aiask.aiaskservice.exception;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;

import org.slf4j.MDC;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.MDC;

@RestControllerAdvice
public class GlobalExceptionHandler {

    // 400 - 校验失败（@Valid）
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, Object>> handleMethodArgNotValid(MethodArgumentNotValidException ex, HttpServletResponse resp) {
        Map<String, Object> body = base(HttpStatus.BAD_REQUEST, "参数校验失败");
        Map<String, String> details = new HashMap<>();
        ex.getBindingResult().getFieldErrors().forEach(fe -> details.put(fe.getField(), fe.getDefaultMessage()));
        body.put("message", details.isEmpty() ? ex.getMessage() : details);
        writeTraceHeader(resp);
        return new ResponseEntity<>(body, HttpStatus.BAD_REQUEST);
    }

    // 400 - 单参数/查询参数校验失败
    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<Map<String, Object>> handleConstraintViolation(ConstraintViolationException ex, HttpServletResponse resp) {
        Map<String, Object> body = base(HttpStatus.BAD_REQUEST, "参数校验失败");
        Map<String, String> details = new HashMap<>();
        ex.getConstraintViolations().forEach(v -> details.put(v.getPropertyPath().toString(), v.getMessage()));
        body.put("message", details.isEmpty() ? ex.getMessage() : details);
        writeTraceHeader(resp);
        return new ResponseEntity<>(body, HttpStatus.BAD_REQUEST);
    }

    // 400 - JSON 解析错误
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<Map<String, Object>> handleUnreadable(HttpMessageNotReadableException ex, HttpServletResponse resp) {
        Map<String, Object> body = base(HttpStatus.BAD_REQUEST, "请求体格式错误");
        body.put("message", "JSON 解析失败或参数格式不正确");
        writeTraceHeader(resp);
        return new ResponseEntity<>(body, HttpStatus.BAD_REQUEST);
    }

    // 401 - 登录失败（用户名或密码错误）
    @ExceptionHandler(BadCredentialsException.class)
    public ResponseEntity<Map<String, Object>> handleBadCredentials(BadCredentialsException ex, HttpServletRequest req, HttpServletResponse resp) {
        Map<String, Object> body = base(HttpStatus.UNAUTHORIZED, "未授权");
        body.put("message", ex.getMessage());
        body.put("path", req.getRequestURI());
        writeTraceHeader(resp);
        return new ResponseEntity<>(body, HttpStatus.UNAUTHORIZED);
    }

    // 401 - 其他认证异常（如未携带/无效 Token 时可用）
    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<Map<String, Object>> handleAuth(AuthenticationException ex, HttpServletRequest req, HttpServletResponse resp) {
        Map<String, Object> body = base(HttpStatus.UNAUTHORIZED, "未授权");
        body.put("message", ex.getMessage());
        body.put("path", req.getRequestURI());
        writeTraceHeader(resp);
        return new ResponseEntity<>(body, HttpStatus.UNAUTHORIZED);
    }

    // 403 - 无权限
    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<Map<String, Object>> handleAccessDenied(AccessDeniedException ex, HttpServletRequest req, HttpServletResponse resp) {
        Map<String, Object> body = base(HttpStatus.FORBIDDEN, "无访问权限");
        body.put("message", ex.getMessage());
        body.put("path", req.getRequestURI());
        writeTraceHeader(resp);
        return new ResponseEntity<>(body, HttpStatus.FORBIDDEN);
    }

    // 你已有的：用户名重复
    @ExceptionHandler(UsernameAlreadyExistsException.class)
    public ResponseEntity<Map<String, Object>> handleUsernameExists(UsernameAlreadyExistsException ex, HttpServletResponse resp) {
        Map<String, Object> body = base(HttpStatus.BAD_REQUEST, "用户名重复");
        body.put("message", ex.getMessage());
        writeTraceHeader(resp);
        return new ResponseEntity<>(body, HttpStatus.BAD_REQUEST);
    }

    @ExceptionHandler(RateLimitExceededException.class)
    @ResponseStatus(HttpStatus.TOO_MANY_REQUESTS)
    public Map<String,Object> handleRateLimit(RateLimitExceededException e,
                                              HttpServletRequest req) {
        return Map.of(
                "timestamp", java.time.LocalDateTime.now().toString(),
                "status", 429,
                "error", "Too Many Requests",
                "message", e.getMessage(),
                "path", req.getRequestURI(),
                "traceId", org.slf4j.MDC.get("traceId")
        );
    }

    // 兜底（确保只接 Exception.class）
//    @ExceptionHandler(Exception.class)
//    public ResponseEntity<Map<String, Object>> handleAll(Exception ex, HttpServletResponse resp) {
//        Map<String, Object> body = base(HttpStatus.INTERNAL_SERVER_ERROR, "服务器内部错误");
//        body.put("message", ex.getMessage());
//        writeTraceHeader(resp);
//        return new ResponseEntity<>(body, HttpStatus.INTERNAL_SERVER_ERROR);
//    }
    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, Object>> handleAll(Exception ex,
                                                         HttpServletRequest req,
                                                         HttpServletResponse resp) {
        // 打印日志
        ex.printStackTrace(); // 或 logger.error("系统异常", ex);

        Map<String, Object> body = base(HttpStatus.INTERNAL_SERVER_ERROR, "服务器内部错误");
        body.put("message", ex.getMessage() != null ? ex.getMessage() : "Unexpected error");
        body.put("path", req.getRequestURI());
        writeTraceHeader(resp);
        return new ResponseEntity<>(body, HttpStatus.INTERNAL_SERVER_ERROR);
    }


    // 帮助方法：统一字段
    private Map<String, Object> base(HttpStatus status, String error) {
        Map<String, Object> map = new HashMap<>();
        map.put("timestamp", LocalDateTime.now());
        map.put("status", status.value());
        map.put("error", error);
        map.put("traceId", MDC.get("traceId"));
        return map;
    }


    private void writeTraceHeader(HttpServletResponse resp) {
        String traceId = MDC.get("traceId");
        if (traceId != null && resp.getHeader("X-Trace-Id") == null)
        {resp.setHeader("X-Trace-Id", traceId);}
    }

}
