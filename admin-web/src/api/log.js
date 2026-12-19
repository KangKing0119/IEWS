import request from '@/utils/request'

// 获取操作日志列表
export function getLogList(page, size) {
  return request({
    url: '/admin/logs/list',
    method: 'get',
    params: { page, size }
  })
}

