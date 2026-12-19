package com.iews.backend.service;

import com.iews.backend.entity.OperationLog;
import com.iews.backend.repository.OperationLogRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

/**
 * 操作日志服务类
 */
@Service
public class OperationLogService {
    
    @Autowired
    private OperationLogRepository operationLogRepository;
    
    /**
     * 记录操作日志
     */
    public void log(Long adminId, String operationType, String operationDesc, 
                   String targetTable, Long targetId, String ipAddress, String userAgent) {
        OperationLog log = new OperationLog();
        log.setAdminId(adminId);
        log.setOperationType(operationType);
        log.setOperationDesc(operationDesc);
        log.setTargetTable(targetTable);
        log.setTargetId(targetId);
        log.setIpAddress(ipAddress);
        log.setUserAgent(userAgent);
        
        operationLogRepository.save(log);
    }
    
    /**
     * 简化的日志记录方法（3个参数）
     */
    public void log(Long adminId, String operationType, String operationDesc) {
        log(adminId, operationType, operationDesc, null, null, null, null);
    }
    
    /**
     * 简化的日志记录方法（5个参数）
     */
    public void log(Long adminId, String operationType, String operationDesc, 
                   String targetTable, Long targetId) {
        log(adminId, operationType, operationDesc, targetTable, targetId, null, null);
    }
    
    /**
     * 分页查询所有日志
     */
    public Page<OperationLog> getAllLogs(int page, int size) {
        Pageable pageable = PageRequest.of(page, size);
        return operationLogRepository.findAllByOrderByCreatedAtDesc(pageable);
    }
    
    /**
     * 分页查询指定管理员的日志
     */
    public Page<OperationLog> getLogsByAdminId(Long adminId, int page, int size) {
        Pageable pageable = PageRequest.of(page, size);
        return operationLogRepository.findByAdminIdOrderByCreatedAtDesc(adminId, pageable);
    }
}
