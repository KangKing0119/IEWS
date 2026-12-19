package com.iews.backend.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * 安全响应头配置
 * 添加安全相关的HTTP响应头，防止常见的安全攻击
 */
@Component
public class SecurityHeadersConfig extends OncePerRequestFilter {
    
    @Autowired
    private Environment environment;
    
    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, 
                                    FilterChain filterChain) throws ServletException, IOException {
        
        // X-Frame-Options: 防止点击劫持攻击
        response.setHeader("X-Frame-Options", "DENY");
        
        // X-Content-Type-Options: 防止MIME类型嗅探攻击
        response.setHeader("X-Content-Type-Options", "nosniff");
        
        // X-XSS-Protection: 启用浏览器XSS过滤器（虽然现代浏览器已内置，但保留以兼容旧浏览器）
        response.setHeader("X-XSS-Protection", "1; mode=block");
        
        // Referrer-Policy: 控制referrer信息的发送
        response.setHeader("Referrer-Policy", "strict-origin-when-cross-origin");
        
        // Content-Security-Policy: 内容安全策略（根据实际情况调整）
        String[] activeProfiles = environment.getActiveProfiles();
        boolean isProduction = activeProfiles.length > 0 && "prod".equals(activeProfiles[0]);
        
        if (isProduction) {
            // 生产环境：更严格的CSP策略
            response.setHeader("Content-Security-Policy", 
                "default-src 'self'; " +
                "script-src 'self' 'unsafe-inline' 'unsafe-eval'; " +
                "style-src 'self' 'unsafe-inline'; " +
                "img-src 'self' data: https:; " +
                "font-src 'self' data:; " +
                "connect-src 'self' https://api.weixin.qq.com https://*.aliyuncs.com; " +
                "frame-ancestors 'none';");
        } else {
            // 开发环境：相对宽松的CSP策略
            response.setHeader("Content-Security-Policy", 
                "default-src 'self'; " +
                "script-src 'self' 'unsafe-inline' 'unsafe-eval'; " +
                "style-src 'self' 'unsafe-inline'; " +
                "img-src 'self' data: http: https:; " +
                "font-src 'self' data:; " +
                "connect-src 'self' http://localhost:* https://api.weixin.qq.com https://*.aliyuncs.com; " +
                "frame-ancestors 'none';");
        }
        
        // Permissions-Policy: 控制浏览器功能的访问
        response.setHeader("Permissions-Policy", 
            "geolocation=(), " +
            "microphone=(), " +
            "camera=(), " +
            "payment=()");
        
        // Strict-Transport-Security: 强制HTTPS（仅在生产环境且使用HTTPS时启用）
        if (isProduction && request.isSecure()) {
            response.setHeader("Strict-Transport-Security", "max-age=31536000; includeSubDomains");
        }
        
        filterChain.doFilter(request, response);
    }
}
