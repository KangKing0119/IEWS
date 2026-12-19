package com.iews.backend.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.iews.backend.entity.ApiConfig;
import com.iews.backend.repository.ApiConfigRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
public class DeepSeekService {
    
    @Autowired
    private ApiConfigRepository apiConfigRepository;
    
    private static final String DEFAULT_ADVICE = "参考包装说明储存";
    
    private final RestTemplate restTemplate = new RestTemplate();
    private final ObjectMapper objectMapper = new ObjectMapper();
    
    /**
     * 生成存储建议
     * @param productName 产品名称
     * @return 存储建议（50字以内）
     */
    public String generateStorageAdvice(String productName) {
        if (productName == null || productName.trim().isEmpty()) {
            return DEFAULT_ADVICE;
        }
        
        // 从数据库获取DeepSeek API配置
        Optional<ApiConfig> configOpt = apiConfigRepository.findByApiName("deepseek");
        if (!configOpt.isPresent() || configOpt.get().getStatus() != 1) {
            System.err.println("DeepSeek API配置未找到或未启用");
            return DEFAULT_ADVICE;
        }
        
        ApiConfig config = configOpt.get();
        String baseUrl = config.getBaseUrl();
        String apiKey = config.getApiKey();
        
        try {
            String prompt = String.format(
                "请为以下商品生成简洁的家庭储存建议，50字以内，包括储存方法、保存方式和注意事项。商品名称：%s",
                productName.trim()
            );
            
            Map<String, Object> requestBody = new HashMap<>();
            requestBody.put("model", "deepseek-chat");
            
            // 创建消息列表，符合DeepSeek API规范
            List<Map<String, String>> messages = new ArrayList<>();
            
            // 添加system角色
            Map<String, String> systemMessage = new HashMap<>();
            systemMessage.put("role", "system");
            systemMessage.put("content", "你是一个专业的商品储存建议助手，请根据商品特性提供简洁实用的储存建议，50字以内，不要使用Markdown格式符号（如*#-等），直接输出纯文本。");
            messages.add(systemMessage);
            
            // 添加user角色
            Map<String, String> userMessage = new HashMap<>();
            userMessage.put("role", "user");
            userMessage.put("content", prompt);
            messages.add(userMessage);
            
            requestBody.put("messages", messages);
            
            requestBody.put("max_tokens", 100);
            requestBody.put("temperature", 0.3);
            
            HttpHeaders headers = new HttpHeaders();
            headers.set("Authorization", "Bearer " + apiKey);
            headers.set("Content-Type", "application/json");
            
            HttpEntity<Map<String, Object>> entity = new HttpEntity<>(requestBody, headers);
            
            ResponseEntity<String> response = restTemplate.exchange(
                baseUrl + "/chat/completions",
                HttpMethod.POST,
                entity,
                String.class
            );
            
            if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
                System.out.println("DeepSeek API响应成功: " + response.getBody());
                JsonNode jsonNode = objectMapper.readTree(response.getBody());
                JsonNode choices = jsonNode.get("choices");
                
                if (choices != null && choices.size() > 0) {
                    JsonNode firstChoice = choices.get(0);
                    JsonNode message = firstChoice.get("message");
                    if (message != null) {
                        JsonNode content = message.get("content");
                        if (content != null) {
                            String advice = content.asText().trim();
                            // 清理Markdown符号
                            advice = cleanMarkdownSymbols(advice);
                            // 限制在50字以内
                            if (advice.length() > 50) {
                                advice = advice.substring(0, 50);
                            }
                            System.out.println("生成的储存建议: " + advice);
                            return advice;
                        }
                    }
                } else {
                    System.err.println("DeepSeek API响应中没有choices数据");
                }
            } else {
                System.err.println("DeepSeek API调用失败，状态码: " + response.getStatusCode() + 
                                 ", 响应体: " + response.getBody());
            }
            
        } catch (Exception e) {
            System.err.println("调用DeepSeek API失败: " + e.getMessage());
            e.printStackTrace();
        }
        
        return DEFAULT_ADVICE;
    }
    
    /**
     * 清理Markdown符号
     * @param text 原始文本
     * @return 清理后的文本
     */
    private String cleanMarkdownSymbols(String text) {
        if (text == null || text.trim().isEmpty()) {
            return text;
        }
        
        // 移除常见的Markdown符号
        text = text.replaceAll("\\*\\*([^*]+)\\*\\*", "$1"); // 粗体 **text**
        text = text.replaceAll("\\*([^*]+)\\*", "$1"); // 斜体 *text*
        text = text.replaceAll("`([^`]+)`", "$1"); // 代码 `text`
        text = text.replaceAll("#+\\s*", ""); // 标题 # ## ###
        text = text.replaceAll("^\\s*[-*+]\\s*", ""); // 列表项 - * +
        text = text.replaceAll("^\\s*\\d+\\.\\s*", ""); // 有序列表 1. 2.
        text = text.replaceAll("\\[([^\\]]+)\\]\\([^)]+\\)", "$1"); // 链接 [text](url)
        text = text.replaceAll("^>\\s*", ""); // 引用 >
        text = text.replaceAll("^\\s*```.*?```\\s*", ""); // 代码块
        text = text.replaceAll("^\\s*---\\s*$", ""); // 分隔线 ---
        text = text.replaceAll("^\\s*\\*\\*\\*\\s*$", ""); // 分隔线 ***
        text = text.replaceAll("^\\s*___\\s*$", ""); // 分隔线 ___
        
        // 清理多余的空格和换行
        text = text.replaceAll("\\s+", " ").trim();
        
        return text;
    }
}
