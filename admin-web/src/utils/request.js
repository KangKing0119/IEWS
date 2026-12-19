import axios from 'axios'
import router from '../router'

const service = axios.create({
  baseURL: '/api',
  timeout: 10000
})

// 请求拦截器
service.interceptors.request.use(
  config => {
    const token = sessionStorage.getItem('token')
    const adminId = sessionStorage.getItem('adminId')
    
    if (token) {
      config.headers['Authorization'] = `Bearer ${token}`
    }
    
    if (adminId && !config.url.includes('/login')) {
      config.headers['Admin-Id'] = adminId
    }
    
    return config
  },
  error => {
    console.error('请求错误:', error)
    return Promise.reject(error)
  }
)

// 响应拦截器
service.interceptors.response.use(
  response => {
    const res = response.data
    
    // 兼容 success 和 code 两种返回格式
    // 兼容 success 和 code 两种返回格式
    // 注意：有的后端会固定返回 code=200（HTTP层成功），但业务失败在 success=false/message 中体现
    // 因此这里优先以 success 为准；若没有 success 字段，再判断 code===200
    const ok = res.success === true || (res.success === undefined && res.code === 200)
    if (ok) {
      return res
    } else {
      // ElMessage.error(res.message || '请求失败')
      return Promise.reject(new Error(res.message || '请求失败'))
    }
  },
  error => {
    console.error('响应错误:', error)
    
    // 提取错误消息
    let errorMessage = '网络连接异常，请检查网络后重试'
    
    if (error.response) {
      // 服务器返回了错误响应
      if (error.response.status === 401) {
        errorMessage = '登录状态已过期，请重新登录后继续操作'
        sessionStorage.clear()
        router.push('/login')
      } else if (error.response.data) {
        // 优先使用后端返回的错误消息
        errorMessage = error.response.data.message || error.response.data.msg || error.message || '请求失败'
      } else {
        errorMessage = error.message || '请求失败'
      }
    } else if (error.message) {
      // Axios 网络异常/超时等
      errorMessage = error.message
    }
    
    // 针对短信频率限制做更友好的提示
    const lowerMsg = String(errorMessage || '').toLowerCase()
    if (lowerMsg.includes('check frequency failed') || lowerMsg.includes('frequency')) {
      errorMessage = '操作过于频繁，请等待1分钟后再试'
    }

    // 交由调用方决定是否提示（避免与页面层重复弹窗）
    return Promise.reject(new Error(errorMessage))
  }
)

export default service
