import request from '@/utils/request'

// 获取驾驶舱统计数据（业务：用户）
export function getDashboardStats() {
  return request({
    url: '/dashboard/stats',
    method: 'get'
  })
}

// 获取服务器性能监控数据（单机 Ubuntu 22.04）
export function getServerMetrics() {
  return request({
    url: '/dashboard/server/metrics',
    method: 'get'
  })
}
