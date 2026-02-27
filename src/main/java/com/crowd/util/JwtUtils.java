package com.crowd.util;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;

@Component
public class JwtUtils {
    // 随便写什么都可以，但在代码里要转成字节
    private String secret = "MyProjectSecretKey2025_DoNotTellOthers_123456";
    private long expiration = 86400000; // 24小时

    // 生成 Token
    public String generateToken(String username) {
        Map<String, Object> claims = new HashMap<>();
        return Jwts.builder()
                .setClaims(claims)
                .setSubject(username)
                .setIssuedAt(new Date(System.currentTimeMillis()))
                .setExpiration(new Date(System.currentTimeMillis() + expiration))
                // 2. 关键修改：把 String 转成 byte[]，防止它去 Base64 解码
                .signWith(SignatureAlgorithm.HS512, secret.getBytes(StandardCharsets.UTF_8))
                .compact();
    }

    // 验证 Token 并获取用户名
    public String extractUsername(String token) {
        return Jwts.parser()
                // 3. 关键修改：这里也要用 getBytes
                .setSigningKey(secret.getBytes(StandardCharsets.UTF_8))
                .parseClaimsJws(token)
                .getBody()
                .getSubject();
    }

    // 校验是否过期
    public boolean validateToken(String token, String username) {
        try {
            final String extractedUser = extractUsername(token);
            return (extractedUser.equals(username) && !isTokenExpired(token));
        } catch (Exception e) {
            return false;
        }
    }

    private boolean isTokenExpired(String token) {
        return Jwts.parser()
                // 4. 关键修改
                .setSigningKey(secret.getBytes(StandardCharsets.UTF_8))
                .parseClaimsJws(token)
                .getBody()
                .getExpiration()
                .before(new Date());
    }
}