package com.iews.backend.repository;

import com.iews.backend.entity.OperationLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

/**
 * 操作日志数据访问接口
 */
@Repository
public interface OperationLogRepository extends JpaRepository<OperationLog, Long> {
    
    /**
     * 分页查询所有日志
     */
    Page<OperationLog> findAllByOrderByCreatedAtDesc(Pageable pageable);
    
    /**
     * 根据管理员ID查询日志
     */
    Page<OperationLog> findByAdminIdOrderByCreatedAtDesc(Long adminId, Pageable pageable);
}
