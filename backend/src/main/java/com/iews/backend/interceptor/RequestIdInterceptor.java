package com.iews.backend.interceptor;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.MDC;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.UUID;

/**
 * 请求ID追踪拦截器
 * 为每个请求生成唯一ID，便于日志追踪和问题排查
 */
@Component
public class RequestIdInterceptor implements HandlerInterceptor {
    
    private static final String REQUEST_ID_HEADER = "X-Request-ID";
    private static final String REQUEST_ID_MDC_KEY = "requestId";
    
    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        // 从请求头获取请求ID，如果没有则生成新的
        String requestId = request.getHeader(REQUEST_ID_HEADER);
        if (requestId == null || requestId.trim().isEmpty()) {
            requestId = UUID.randomUUID().toString();
        }
        
        // 将请求ID存储到MDC（Mapped Diagnostic Context）中，便于日志记录
        MDC.put(REQUEST_ID_MDC_KEY, requestId);
        
        // 将请求ID添加到响应头，便于前端追踪
        response.setHeader(REQUEST_ID_HEADER, requestId);
        
        // 将请求ID存储到request属性中，供Controller使用
        request.setAttribute("requestId", requestId);
        
        return true;
    }
    
    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, 
                                Object handler, Exception ex) {
        // 请求完成后清理MDC，避免内存泄漏
        MDC.remove(REQUEST_ID_MDC_KEY);
    }
}
