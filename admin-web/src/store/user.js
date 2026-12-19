import { defineStore } from 'pinia'
import { login, getMyPhone } from '@/api/admin'
import router from '@/router'

export const useUserStore = defineStore('user', {
  state: () => ({
    // 使用 sessionStorage：刷新页面不会丢失；关闭浏览器/标签页后会清空，从而需要重新登录
    token: sessionStorage.getItem('token') || '',
    adminId: sessionStorage.getItem('adminId') || '',
    username: sessionStorage.getItem('username') || '',
    role: sessionStorage.getItem('role') || '',
    hasPhone: sessionStorage.getItem('hasPhone') === 'true'
  }),
  
  getters: {
    isLoggedIn: (state) => !!state.token,
    isAdvancedAdmin: (state) => state.role === 'advanced_admin' || state.role === 'root_admin',
    isRootAdmin: (state) => state.role === 'root_admin'
  },
  
  actions: {
    // 登录
    async login(loginForm) {
      try {
        const response = await login(loginForm)
        const { token, adminId, username, role } = response.data
        
        this.token = token
        this.adminId = adminId
        this.username = username
        this.role = role
        
        sessionStorage.setItem('token', token)
        sessionStorage.setItem('adminId', adminId)
        sessionStorage.setItem('username', username)
        sessionStorage.setItem('role', role)
        
        // 登录后加载手机号状态
        await this.loadPhoneStatus()
        
        return true
      } catch (error) {
        // 关键：不要吞掉错误，让页面层能根据 error.message 做提示
        throw error
      }
    },
    
    // 退出登录
    logout() {
      this.token = ''
      this.adminId = ''
      this.username = ''
      this.role = ''
      this.hasPhone = false
      
      sessionStorage.clear()
      router.push('/login')
    },
    
    // 加载手机号状态
    async loadPhoneStatus() {
      try {
        const res = await getMyPhone()
        this.hasPhone = !!res.data.hasPhone
        sessionStorage.setItem('hasPhone', this.hasPhone)
      } catch (e) {
        console.error('加载手机号状态失败:', e)
      }
    },
    
    // 更新手机号状态
    updatePhoneStatus(hasPhone) {
      this.hasPhone = hasPhone
      sessionStorage.setItem('hasPhone', hasPhone)
    }
  }
})
