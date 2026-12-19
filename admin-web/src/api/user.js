import request from '@/utils/request'

// 获取用户列表
export function getUserList(page, size) {
  return request({
    url: '/admin/users/list',
    method: 'get',
    params: { page, size }
  })
}

// 搜索用户
export function searchUsers(keyword, page, size) {
  return request({
    url: '/admin/users/search',
    method: 'get',
    params: { keyword, page, size }
  })
}

// 封禁用户
export function banUser(id) {
  return request({
    url: `/admin/users/${id}/ban`,
    method: 'put'
  })
}

// 解封用户
export function unbanUser(id) {
  return request({
    url: `/admin/users/${id}/unban`,
    method: 'put'
  })
}

// 删除用户
export function deleteUser(id) {
  return request({
    url: `/admin/users/${id}`,
    method: 'delete'
  })
}
