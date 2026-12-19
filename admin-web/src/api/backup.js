import request from '@/utils/request'

// 手动备份
export function manualBackup() {
  return request({
    url: '/admin/backup/manual',
    method: 'post'
  })
}

// 获取备份列表
export function getBackupList(page, size) {
  return request({
    url: '/admin/backup/list',
    method: 'get',
    params: { page, size }
  })
}

// 删除备份
export function deleteBackup(id) {
  return request({
    url: `/admin/backup/${id}`,
    method: 'delete'
  })
}
