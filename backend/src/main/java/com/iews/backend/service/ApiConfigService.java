package com.iews.backend.service;

import com.iews.backend.dto.ApiConfigRequest;
import com.iews.backend.entity.ApiConfig;
import com.iews.backend.repository.ApiConfigRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

/**
 * API配置服务
 */
@Service
public class ApiConfigService {
    
    @Autowired
    private ApiConfigRepository apiConfigRepository;
    
    @Autowired
    private OperationLogService operationLogService;
    
    /**
     * 获取所有API配置
     */
    public List<ApiConfig> getAllApiConfigs() {
        return apiConfigRepository.findAll();
    }
    
    /**
     * 根据ID获取API配置
     */
    public Optional<ApiConfig> getApiConfigById(Long id) {
        return apiConfigRepository.findById(id);
    }
    
    /**
     * 根据API名称获取配置
     */
    public Optional<ApiConfig> getApiConfigByName(String apiName) {
        return apiConfigRepository.findByApiName(apiName);
    }
    
    /**
     * 更新API配置
     */
    @Transactional
    public ApiConfig updateApiConfig(Long id, ApiConfigRequest request, Long adminId) {
        ApiConfig apiConfig = apiConfigRepository.findById(id)
            .orElseThrow(() -> new RuntimeException("API配置不存在"));
        
        if (request.getApiKey() != null) {
            apiConfig.setApiKey(request.getApiKey());
        }
        if (request.getBaseUrl() != null) {
            apiConfig.setBaseUrl(request.getBaseUrl());
        }
        if (request.getStatus() != null) {
            apiConfig.setStatus(request.getStatus());
        }
        if (request.getDescription() != null) {
            apiConfig.setDescription(request.getDescription());
        }
        
        ApiConfig savedConfig = apiConfigRepository.save(apiConfig);
        
        // 记录操作日志
        operationLogService.log(
            adminId,
            "UPDATE_API_CONFIG",
            "更新API配置: " + savedConfig.getApiName(),
            "api_configs",
            savedConfig.getId()
        );
        
        return savedConfig;
    }
    
    /**
     * 切换API配置状态
     */
    @Transactional
    public ApiConfig toggleStatus(Long id, Long adminId) {
        ApiConfig apiConfig = apiConfigRepository.findById(id)
            .orElseThrow(() -> new RuntimeException("API配置不存在"));
        
        apiConfig.setStatus(apiConfig.getStatus() == 1 ? 0 : 1);
        ApiConfig savedConfig = apiConfigRepository.save(apiConfig);
        
        // 记录操作日志
        operationLogService.log(
            adminId,
            "TOGGLE_API_CONFIG_STATUS",
            "切换API配置状态: " + savedConfig.getApiName() + " -> " + (savedConfig.getStatus() == 1 ? "启用" : "禁用"),
            "api_configs",
            savedConfig.getId()
        );
        
        return savedConfig;
    }
}
