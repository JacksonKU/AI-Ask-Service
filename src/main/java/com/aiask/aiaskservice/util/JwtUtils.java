//package com.aiask.aiaskservice.util;
//
//import io.jsonwebtoken.Jwts;
//import io.jsonwebtoken.SignatureAlgorithm;
//
//import java.util.Date;
//import java.util.*;
//
//
//public class JwtUtils {
//    private static final String SECRET = "my-secret-key";
//    private static final long EXPIRATION = 3600000; // 1 hour
//
////    public static String generateToken(String username) {
////        return Jwts.builder()
////                .setSubject(username)
////                .setIssuedAt(new Date())
////                .setExpiration(new Date(System.currentTimeMillis() + EXPIRATION))
////                .signWith(SignatureAlgorithm.HS256, SECRET)
////                .compact();
////    }
//
//    public static String generateToken(String username) {
//        return Jwts.builder()
//                .setSubject(username)
//                .claim("authorities", List.of("ROLE_USER")) // 👈 添加角色
//                .setIssuedAt(new Date())
//                .setExpiration(new Date(System.currentTimeMillis() + EXPIRATION))
//                .signWith(SignatureAlgorithm.HS256, SECRET)
//                .compact();
//    }
//
//
//    public static String parseToken(String token) {
//        return Jwts.parser()
//                .setSigningKey(SECRET)
//                .parseClaimsJws(token)
//                .getBody()
//                .getSubject();
//    }
//
//}
package com.aiask.aiaskservice.util;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;

import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.HashMap;

public class JwtUtils {
    private static final String SECRET = "my-secret-key";
    private static final long EXPIRATION = 3600000; // 1 hour

    // ✅ 生成 token，并携带权限字段
    public static String generateToken(String username) {
        Map<String, Object> claims = new HashMap<>();
        claims.put("authorities", List.of("ROLE_USER"));

        return Jwts.builder()
                .setClaims(claims)
                .setSubject(username)
                .setIssuedAt(new Date())
                .setExpiration(new Date(System.currentTimeMillis() + EXPIRATION))
                .signWith(SignatureAlgorithm.HS256, SECRET)
                .compact();
    }

    // ✅ 解析出 Claims，供过滤器使用
    public static Claims parseClaims(String token) {
        return Jwts.parser()
                .setSigningKey(SECRET)
                .parseClaimsJws(token)
                .getBody();
    }

    // ✅ 可选：只解析用户名（快捷用）
    public static String parseUsername(String token) {
        return parseClaims(token).getSubject();
    }
}
