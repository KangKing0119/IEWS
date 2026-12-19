package com.iews.backend.repository;

import com.iews.backend.entity.BackupRecord;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 备份记录数据访问接口
 */
@Repository
public interface BackupRecordRepository extends JpaRepository<BackupRecord, Long> {
    
    /**
     * 分页查询所有备份记录
     */
    Page<BackupRecord> findAllByOrderByCreatedAtDesc(Pageable pageable);

    /**
     * 查询指定时间之前的备份记录
     */
    List<BackupRecord> findByCreatedAtBefore(LocalDateTime cutoffTime);
}
