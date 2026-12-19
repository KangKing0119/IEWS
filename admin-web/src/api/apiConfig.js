import request from '@/utils/request'

/**
 * 获取所有API配置
 */
export const getApiConfigs = () => {
  return request.get('/admin/api-configs')
}

/**
 * 更新API配置
 */
export const updateApiConfig = (id, data) => {
  return request.put(`/admin/api-configs/${id}`, data)
}

/**
 * 切换API配置状态
 */
export const toggleApiConfigStatus = (id) => {
  return request.put(`/admin/api-configs/${id}/toggle-status`)
}
