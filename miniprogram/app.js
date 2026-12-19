// app.js
const { handleError } = require('./utils/errorHandler.js')

App({
  globalData: {
    userInfo: null,
    token: null,
    baseUrl: require('./config.js').baseUrl
  },

  onLaunch() {
    console.log('小程序启动')
    // 检查本地存储的token
    this.checkLoginStatus()
  },

  // 全局错误处理
  onError(error) {
    handleError(error, {
      showToast: false,  // 全局错误不显示toast，由具体页面处理
      log: true,
      context: '全局错误'
    })
  },

  // 页面未找到处理
  onPageNotFound(res) {
    wx.showToast({
      title: '页面不存在',
      icon: 'none',
      duration: 2000
    })
    
    // 跳转到首页
    setTimeout(() => {
      wx.switchTab({
        url: '/pages/home/home',
        fail: () => {
          wx.reLaunch({
            url: '/pages/login/login'
          })
        }
      })
    }, 2000)
  },

  // 未处理的Promise拒绝
  onUnhandledRejection(res) {
    handleError(res.reason, {
      showToast: false,
      log: true,
      context: 'Promise未处理拒绝'
    })
  },

  // 检查登录状态
  checkLoginStatus() {
    try {
      const token = wx.getStorageSync('token')
      if (token) {
        this.globalData.token = token
        const userInfo = wx.getStorageSync('userInfo')
        if (userInfo) {
          this.globalData.userInfo = userInfo
        }
      }
    } catch (error) {
      handleError(error, {
        showToast: false,
        log: true,
        context: '检查登录状态'
      })
    }
  },

  // 清除登录信息
  clearLoginInfo() {
    try {
      this.globalData.token = null
      this.globalData.userInfo = null
      wx.removeStorageSync('token')
      wx.removeStorageSync('userInfo')
    } catch (error) {
      handleError(error, {
        showToast: false,
        log: true,
        context: '清除登录信息'
      })
    }
  }
})
