package com.iews.backend.repository;

import com.iews.backend.entity.ApiConfig;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * API配置数据访问接口
 */
@Repository
public interface ApiConfigRepository extends JpaRepository<ApiConfig, Long> {
    
    /**
     * 根据API名称查找配置
     */
    Optional<ApiConfig> findByApiName(String apiName);
}
