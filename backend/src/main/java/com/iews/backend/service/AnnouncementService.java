package com.iews.backend.service;

import com.iews.backend.dto.AnnouncementRequest;
import com.iews.backend.dto.AnnouncementResponse;
import com.iews.backend.entity.Admin;
import com.iews.backend.entity.Announcement;
import com.iews.backend.repository.AdminRepository;
import com.iews.backend.repository.AnnouncementRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class AnnouncementService {
    
    @Autowired
    private AnnouncementRepository announcementRepository;
    
    @Autowired
    private AdminRepository adminRepository;
    
    @Autowired
    private OperationLogService operationLogService;
    
    /**
     * 创建公告
     */
    @Transactional
    public AnnouncementResponse createAnnouncement(AnnouncementRequest request, Long adminId) {
        Announcement announcement = new Announcement();
        announcement.setTitle(request.getTitle());
        announcement.setContent(request.getContent());
        announcement.setType(request.getType());
        announcement.setPriority(request.getPriority());
        announcement.setStatus(request.getStatus() != null ? request.getStatus() : true);
        announcement.setPublishTime(request.getPublishTime() != null ? request.getPublishTime() : LocalDateTime.now());
        announcement.setExpireTime(request.getExpireTime());
        announcement.setCreatedBy(adminId);
        
        announcement = announcementRepository.save(announcement);
        
        // 记录操作日志
        operationLogService.log(adminId, "CREATE_ANNOUNCEMENT", 
            "创建公告: " + announcement.getTitle(), 
            "announcements", announcement.getId());
        
        return buildAnnouncementResponse(announcement);
    }
    
    /**
     * 更新公告
     */
    @Transactional
    public AnnouncementResponse updateAnnouncement(Long id, AnnouncementRequest request, Long adminId) {
        Announcement announcement = announcementRepository.findById(id)
            .orElseThrow(() -> new RuntimeException("公告不存在"));
        
        announcement.setTitle(request.getTitle());
        announcement.setContent(request.getContent());
        announcement.setType(request.getType());
        announcement.setPriority(request.getPriority());
        if (request.getStatus() != null) {
            announcement.setStatus(request.getStatus());
        }
        if (request.getPublishTime() != null) {
            announcement.setPublishTime(request.getPublishTime());
        }
        announcement.setExpireTime(request.getExpireTime());
        
        announcement = announcementRepository.save(announcement);
        
        // 记录操作日志
        operationLogService.log(adminId, "UPDATE_ANNOUNCEMENT", 
            "更新公告: " + announcement.getTitle(), 
            "announcements", announcement.getId());
        
        return buildAnnouncementResponse(announcement);
    }
    
    /**
     * 删除公告
     */
    @Transactional
    public void deleteAnnouncement(Long id, Long adminId) {
        Announcement announcement = announcementRepository.findById(id)
            .orElseThrow(() -> new RuntimeException("公告不存在"));
        
        String title = announcement.getTitle();
        announcementRepository.delete(announcement);
        
        // 记录操作日志
        operationLogService.log(adminId, "DELETE_ANNOUNCEMENT", 
            "删除公告: " + title, 
            "announcements", id);
    }
    
    /**
     * 切换公告状态
     */
    @Transactional
    public AnnouncementResponse toggleStatus(Long id, Long adminId) {
        Announcement announcement = announcementRepository.findById(id)
            .orElseThrow(() -> new RuntimeException("公告不存在"));
        
        announcement.setStatus(!announcement.getStatus());
        announcement = announcementRepository.save(announcement);
        
        // 记录操作日志
        operationLogService.log(adminId, "TOGGLE_ANNOUNCEMENT_STATUS", 
            (announcement.getStatus() ? "启用" : "禁用") + "公告: " + announcement.getTitle(), 
            "announcements", announcement.getId());
        
        return buildAnnouncementResponse(announcement);
    }
    
    /**
     * 获取公告详情
     */
    public AnnouncementResponse getAnnouncementById(Long id) {
        Announcement announcement = announcementRepository.findById(id)
            .orElseThrow(() -> new RuntimeException("公告不存在"));
        return buildAnnouncementResponse(announcement);
    }
    
    /**
     * 分页查询所有公告（管理端）
     */
    public Page<AnnouncementResponse> getAnnouncementList(int page, int size) {
        Pageable pageable = PageRequest.of(page, size);
        Page<Announcement> announcements = announcementRepository.findAllByOrderByCreatedAtDesc(pageable);
        return announcements.map(this::buildAnnouncementResponse);
    }
    
    /**
     * 获取活跃的公告列表（小程序端）
     */
    public List<AnnouncementResponse> getActiveAnnouncements() {
        List<Announcement> announcements = announcementRepository.findActiveAnnouncements(LocalDateTime.now());
        return announcements.stream()
            .map(this::buildAnnouncementResponse)
            .collect(Collectors.toList());
    }
    
    /**
     * 构建公告响应对象
     */
    private AnnouncementResponse buildAnnouncementResponse(Announcement announcement) {
        AnnouncementResponse response = new AnnouncementResponse(announcement);
        
        // 获取创建者名称
        adminRepository.findById(announcement.getCreatedBy()).ifPresent(admin -> {
            response.setCreatedByName(admin.getUsername());
        });
        
        return response;
    }
}
