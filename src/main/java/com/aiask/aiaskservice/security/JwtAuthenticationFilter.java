//
//package com.aiask.aiaskservice.security;
//
//import com.aiask.aiaskservice.util.JwtUtils;
//import io.jsonwebtoken.Claims;
//import jakarta.servlet.FilterChain;
//import jakarta.servlet.ServletException;
//import jakarta.servlet.http.HttpServletRequest;
//import jakarta.servlet.http.HttpServletResponse;
//import org.springframework.security.authentication.BadCredentialsException;
//import org.springframework.security.core.GrantedAuthority;
//import org.springframework.security.core.authority.SimpleGrantedAuthority;
//import org.springframework.security.core.context.SecurityContextHolder;
//import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
//import org.springframework.web.filter.OncePerRequestFilter;
//
//import java.io.IOException;
//import java.util.List;
//import java.util.stream.Collectors;
//
//public class JwtAuthenticationFilter extends OncePerRequestFilter {
//
//    @Override
//    protected void doFilterInternal(HttpServletRequest request,
//                                    HttpServletResponse response,
//                                    FilterChain chain)
//            throws ServletException, IOException {
//        String authHeader = request.getHeader("Authorization");
//
//        if (authHeader != null && authHeader.startsWith("Bearer ")) {
//            String token = authHeader.substring("Bearer ".length());
//            try {
//                // 使用统一的 JwtUtils，避免硬编码密钥
//                Claims claims = JwtUtils.parseClaims(token);
//
//                String username = claims.getSubject();
//                List<?> rawAuthorities = claims.get("authorities", List.class);
//
//                List<GrantedAuthority> authorities = (rawAuthorities == null ? List.<String>of() : rawAuthorities)
//                        .stream()
//                        .map(Object::toString)
//                        .map(a -> a.startsWith("ROLE_") ? a : "ROLE_" + a)
//                        .map(SimpleGrantedAuthority::new)
//                        .collect(Collectors.toList());
//
//                UsernamePasswordAuthenticationToken authentication =
//                        new UsernamePasswordAuthenticationToken(username, null, authorities);
//
//                SecurityContextHolder.getContext().setAuthentication(authentication);
//
//            } catch (Exception e) {
//                // 交给 Security 的 AuthenticationEntryPoint 统一输出 401 JSON
//                throw new BadCredentialsException("Invalid or expired token", e);
//            }
//        }
//        // 没有 Authorization 或格式不对，直接放行到后续（由授权规则决定是否 401/403）
//        chain.doFilter(request, response);
//    }
//}


package com.aiask.aiaskservice.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.InsufficientAuthenticationException;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;
import java.util.stream.Collectors;

public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JsonAuthHandlers handlers;

    public JwtAuthenticationFilter(JsonAuthHandlers handlers) {
        this.handlers = handlers;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain chain)
            throws ServletException, IOException {

        String authHeader = request.getHeader("Authorization");

        // 没带 Token：放行，真正需要鉴权的请求最终会触发 401，由 entryPoint 输出 JSON
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            chain.doFilter(request, response);
            return;
        }

        String token = authHeader.substring(7);
        try {
            String secret = System.getenv().getOrDefault("JWT_SECRET", "my-secret-key");

            Claims claims = Jwts.parser()
                    .setSigningKey(secret)
                    .parseClaimsJws(token)
                    .getBody();

            String username = claims.getSubject();
            List<?> rawAuthorities = claims.get("authorities", List.class);

            List<GrantedAuthority> authorities = (rawAuthorities == null) ? List.of()
                    : rawAuthorities.stream()
                    .map(Object::toString)
                    .map(a -> a.startsWith("ROLE_") ? a : "ROLE_" + a)
                    .map(SimpleGrantedAuthority::new)
                    .collect(Collectors.toList());

            var authentication =
                    new org.springframework.security.authentication.UsernamePasswordAuthenticationToken(
                            username, null, authorities);

            SecurityContextHolder.getContext().setAuthentication(authentication);
            chain.doFilter(request, response);
        } catch (Exception e) {
            SecurityContextHolder.clearContext();
            // 交给统一 401 JSON 输出
            handlers.authenticationEntryPoint()
                    .commence(request, response,
                            new InsufficientAuthenticationException("Invalid or expired token"));
        }
    }
}
