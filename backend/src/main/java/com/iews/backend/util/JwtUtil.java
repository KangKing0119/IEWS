package com.iews.backend.util;

import io.jsonwebtoken.*;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.util.Date;

@Component
public class JwtUtil {
    
    @Value("${jwt.secret}")
    private String secret;
    
    @Value("${jwt.expiration}")
    private Long expiration;
    
    /**
     * 生成JWT Token (用于微信小程序)
     * @param openid 用户openid
     * @param userId 用户ID
     * @return JWT Token
     */
    public String generateToken(String openid, Long userId) {
        Date now = new Date();
        Date expiryDate = new Date(now.getTime() + expiration);
        
        SecretKey key = Keys.hmacShaKeyFor(secret.getBytes());
        
        return Jwts.builder()
                .setSubject(openid)
                .claim("userId", userId)
                .setIssuedAt(now)
                .setExpiration(expiryDate)
                .signWith(key, SignatureAlgorithm.HS256)
                .compact();
    }
    
    /**
     * 生成JWT Token (用于管理员)
     * @param adminId 管理员ID
     * @return JWT Token
     */
    public String generateAdminToken(Long adminId) {
        Date now = new Date();
        Date expiryDate = new Date(now.getTime() + expiration);
        
        SecretKey key = Keys.hmacShaKeyFor(secret.getBytes());
        
        return Jwts.builder()
                .setSubject("admin_" + adminId)
                .claim("adminId", adminId)
                .setIssuedAt(now)
                .setExpiration(expiryDate)
                .signWith(key, SignatureAlgorithm.HS256)
                .compact();
    }
    
    /**
     * 从Token中获取openid
     * @param token JWT Token
     * @return openid
     */
    public String getOpenidFromToken(String token) {
        Claims claims = getClaims(token);
        return claims.getSubject();
    }
    
    /**
     * 从Token中获取用户ID
     * @param token JWT Token
     * @return 用户ID
     */
    public Long getUserIdFromToken(String token) {
        Claims claims = getClaims(token);
        Object userId = claims.get("userId");
        if (userId instanceof Integer) {
            return ((Integer) userId).longValue();
        } else if (userId instanceof Long) {
            return (Long) userId;
        } else if (userId instanceof String) {
            return Long.parseLong((String) userId);
        }
        throw new IllegalArgumentException("Invalid userId in token");
    }
    
    /**
     * 从Token中获取管理员ID
     * @param token JWT Token
     * @return 管理员ID
     */
    public Long getAdminIdFromToken(String token) {
        Claims claims = getClaims(token);
        Object adminId = claims.get("adminId");
        if (adminId instanceof Integer) {
            return ((Integer) adminId).longValue();
        } else if (adminId instanceof Long) {
            return (Long) adminId;
        } else if (adminId instanceof String) {
            return Long.parseLong((String) adminId);
        }
        throw new IllegalArgumentException("Invalid adminId in token");
    }
    
    /**
     * 判断是否为管理员Token
     * @param token JWT Token
     * @return 是否为管理员Token
     */
    public boolean isAdminToken(String token) {
        try {
            Claims claims = getClaims(token);
            String subject = claims.getSubject();
            return subject != null && subject.startsWith("admin_");
        } catch (Exception e) {
            return false;
        }
    }
    
    /**
     * 获取Token中的Claims
     * @param token JWT Token
     * @return Claims
     */
    private Claims getClaims(String token) {
        SecretKey key = Keys.hmacShaKeyFor(secret.getBytes());
        
        return Jwts.parserBuilder()
                .setSigningKey(key)
                .build()
                .parseClaimsJws(token)
                .getBody();
    }
    
    /**
     * 验证Token是否有效
     * @param token JWT Token
     * @return 是否有效
     */
    public boolean validateToken(String token) {
        try {
            getClaims(token);
            return true;
        } catch (JwtException | IllegalArgumentException e) {
            return false;
        }
    }
}
