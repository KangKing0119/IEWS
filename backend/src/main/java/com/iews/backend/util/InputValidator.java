package com.iews.backend.util;

import java.util.regex.Pattern;

/**
 * 输入验证工具类
 * 提供常用的输入验证方法，防止XSS、SQL注入等攻击
 */
public class InputValidator {
    
    // 手机号正则表达式
    private static final Pattern PHONE_PATTERN = Pattern.compile("^1[3-9]\\d{9}$");
    
    // 邮箱正则表达式
    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");
    
    // 危险字符模式（防止XSS和SQL注入）
    private static final Pattern DANGEROUS_PATTERN = Pattern.compile(
        "(?i)(<script|</script|javascript:|onerror=|onclick=|onload=|eval\\(|expression\\(|vbscript:|data:text/html)"
    );
    
    // SQL注入关键词模式
    private static final Pattern SQL_INJECTION_PATTERN = Pattern.compile(
        "(?i)(union|select|insert|update|delete|drop|create|alter|exec|execute|script)"
    );
    
    /**
     * 验证手机号
     */
    public static boolean isValidPhone(String phone) {
        if (phone == null || phone.trim().isEmpty()) {
            return false;
        }
        return PHONE_PATTERN.matcher(phone.trim()).matches();
    }
    
    /**
     * 验证邮箱
     */
    public static boolean isValidEmail(String email) {
        if (email == null || email.trim().isEmpty()) {
            return false;
        }
        return EMAIL_PATTERN.matcher(email.trim()).matches();
    }
    
    /**
     * 检查是否包含危险字符（XSS防护）
     */
    public static boolean containsDangerousChars(String input) {
        if (input == null) {
            return false;
        }
        return DANGEROUS_PATTERN.matcher(input).find();
    }
    
    /**
     * 检查是否包含SQL注入关键词
     */
    public static boolean containsSqlInjection(String input) {
        if (input == null) {
            return false;
        }
        return SQL_INJECTION_PATTERN.matcher(input).find();
    }
    
    /**
     * 清理HTML标签（防止XSS）
     */
    public static String sanitizeHtml(String input) {
        if (input == null) {
            return null;
        }
        // 移除所有HTML标签
        return input.replaceAll("<[^>]*>", "");
    }
    
    /**
     * 转义HTML特殊字符
     */
    public static String escapeHtml(String input) {
        if (input == null) {
            return null;
        }
        return input.replace("&", "&amp;")
                   .replace("<", "&lt;")
                   .replace(">", "&gt;")
                   .replace("\"", "&quot;")
                   .replace("'", "&#x27;")
                   .replace("/", "&#x2F;");
    }
    
    /**
     * 验证字符串长度
     */
    public static boolean isValidLength(String input, int minLength, int maxLength) {
        if (input == null) {
            return minLength == 0;
        }
        int length = input.trim().length();
        return length >= minLength && length <= maxLength;
    }
    
    /**
     * 验证文件名是否安全
     */
    public static boolean isValidFilename(String filename) {
        if (filename == null || filename.trim().isEmpty()) {
            return false;
        }
        // 检查是否包含路径分隔符或危险字符
        return !filename.contains("..") && 
               !filename.contains("/") && 
               !filename.contains("\\") &&
               !filename.contains("\0") &&
               !containsDangerousChars(filename);
    }
    
    /**
     * 验证文件扩展名
     */
    public static boolean isValidImageExtension(String filename) {
        if (filename == null) {
            return false;
        }
        String lowerFilename = filename.toLowerCase();
        return lowerFilename.endsWith(".jpg") || 
               lowerFilename.endsWith(".jpeg") || 
               lowerFilename.endsWith(".png") || 
               lowerFilename.endsWith(".gif") || 
               lowerFilename.endsWith(".webp");
    }
}
