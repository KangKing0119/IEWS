import request from '@/utils/request'

/**
 * 获取公告列表
 */
export function getAnnouncementList(params) {
  return request({
    url: '/announcements',
    method: 'get',
    params
  })
}

/**
 * 创建公告
 */
export function createAnnouncement(data) {
  return request({
    url: '/announcements',
    method: 'post',
    data
  })
}

/**
 * 更新公告
 */
export function updateAnnouncement(id, data) {
  return request({
    url: `/announcements/${id}`,
    method: 'put',
    data
  })
}

/**
 * 删除公告
 */
export function deleteAnnouncement(id) {
  return request({
    url: `/announcements/${id}`,
    method: 'delete'
  })
}

/**
 * 切换公告状态
 */
export function toggleAnnouncementStatus(id) {
  return request({
    url: `/announcements/${id}/toggle`,
    method: 'patch'
  })
}
