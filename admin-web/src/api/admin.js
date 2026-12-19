import request from '@/utils/request'

// 获取验证码
export function getCaptcha() {
  return request({
    url: '/admin/captcha',
    method: 'get'
  })
}

// 管理员登录
export function login(data) {
  return request({
    url: '/admin/login',
    method: 'post',
    data
  })
}

// 获取所有管理员
export function getAdminList() {
  return request({
    url: '/admin/list',
    method: 'get'
  })
}

// 创建管理员
export function createAdmin(data) {
  return request({
    url: '/admin/create',
    method: 'post',
    data
  })
}

// 更新管理员
export function updateAdmin(id, data) {
  return request({
    url: `/admin/${id}`,
    method: 'put',
    data
  })
}

// 删除管理员
export function deleteAdmin(id) {
  return request({
    url: `/admin/${id}`,
    method: 'delete'
  })
}

// 发送短信验证码（登录/注册用）
export function sendSmsCode(data) {
  return request({
    url: '/admin/send-sms-code',
    method: 'post',
    data
  })
}

// 管理员注册
export function register(data) {
  return request({
    url: '/admin/register',
    method: 'post',
    data
  })
}

// 获取当前管理员手机号
export function getMyPhone() {
  return request({
    url: '/admin/me/phone',
    method: 'get'
  })
}

// 发送旧手机号验证码（改绑手机号流程A）
export function sendOldPhoneCode(data) {
  return request({
    url: '/admin/phone/send-old-phone-code',
    method: 'post',
    data
  })
}

// 发送新手机号验证码（改绑手机号流程A）
export function sendNewPhoneCode(data) {
  return request({
    url: '/admin/phone/send-new-phone-code',
    method: 'post',
    data
  })
}

// 修改/绑定手机号（流程A）
export function changePhone(data) {
  return request({
    url: '/admin/phone/change',
    method: 'post',
    data
  })
}

// root 提升管理员为高级管理员
export function promoteAdmin(data) {
  return request({
    url: '/admin/promote',
    method: 'post',
    data
  })
}

// 发送修改密码短信验证码
export function sendChangePasswordSms(data) {
  return request({
    url: '/admin/send-change-password-sms',
    method: 'post',
    data
  })
}

// 修改密码
export function changePassword(data) {
  return request({
    url: '/admin/change-password',
    method: 'post',
    data
  })
}

