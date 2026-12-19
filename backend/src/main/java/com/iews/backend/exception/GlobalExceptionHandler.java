package com.iews.backend.exception;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.env.Environment;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.HashMap;
import java.util.Map;

/**
 * 全局异常处理器
 * 统一处理异常，防止敏感信息泄露
 */
@RestControllerAdvice
public class GlobalExceptionHandler {
    
    private static final Logger logger = LoggerFactory.getLogger(GlobalExceptionHandler.class);
    
    private final Environment environment;
    
    public GlobalExceptionHandler(Environment environment) {
        this.environment = environment;
    }
    
    /**
     * 判断是否为生产环境
     */
    private boolean isProduction() {
        String[] activeProfiles = environment.getActiveProfiles();
        return activeProfiles.length > 0 && "prod".equals(activeProfiles[0]);
    }
    
    /**
     * 处理所有未捕获的异常
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, Object>> handleException(Exception e) {
        // 记录详细错误到日志
        logger.error("未处理的异常", e);
        
        Map<String, Object> response = new HashMap<>();
        response.put("success", false);
        
        // 生产环境不返回详细错误信息
        if (isProduction()) {
            response.put("message", "服务器内部错误，请稍后重试");
        } else {
            // 开发环境可以返回详细错误信息
            response.put("message", e.getMessage());
            response.put("error", e.getClass().getSimpleName());
        }
        
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
    }
    
    /**
     * 处理IllegalArgumentException
     */
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, Object>> handleIllegalArgument(IllegalArgumentException e) {
        logger.warn("参数错误: {}", e.getMessage());
        
        Map<String, Object> response = new HashMap<>();
        response.put("success", false);
        response.put("message", e.getMessage());
        
        return ResponseEntity.badRequest().body(response);
    }
    
    /**
     * 处理RuntimeException
     */
    @ExceptionHandler(RuntimeException.class)
    public ResponseEntity<Map<String, Object>> handleRuntimeException(RuntimeException e) {
        logger.error("运行时异常", e);
        
        Map<String, Object> response = new HashMap<>();
        response.put("success", false);
        
        // 生产环境不返回详细错误信息
        if (isProduction()) {
            response.put("message", "操作失败，请稍后重试");
        } else {
            response.put("message", e.getMessage());
        }
        
        return ResponseEntity.badRequest().body(response);
    }
}
