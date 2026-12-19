const app = getApp()
const { request } = require('../../utils/request.js')
const { handleError } = require('../../utils/errorHandler.js')

Page({
  data: {
    notifications: [],
    loading: false,
    isEmpty: false
  },

  onLoad() {
    this.checkLoginAndLoadData()
  },

  onShow() {
    this.checkLoginAndLoadData()
  },

  // 检查登录状态并加载数据
  checkLoginAndLoadData() {
    if (!app.globalData.token) {
      wx.reLaunch({
        url: '/pages/home/home'
      })
      return
    }
    this.loadNotifications()
  },

  // 加载通知列表
  async loadNotifications() {
    if (this.data.loading) return
    
    this.setData({ loading: true })
    
    try {
      const result = await request({
        url: '/notifications',
        showError: true
      })
      
      this.setData({
        notifications: result.data || [],
        loading: false,
        isEmpty: (result.data || []).length === 0
      })
      
    } catch (error) {
      handleError(error, {
        showToast: true,
        context: '加载通知列表'
      })
      
      this.setData({ 
        loading: false,
        isEmpty: true
      })
    }
  },

  // 手动检查过期提醒
  async onCheckExpiration() {
    try {
      await request({
        url: '/notifications/check',
        method: 'POST',
        showLoading: true,
        loadingText: '检查中...',
        showError: true
      })
      
      wx.showToast({
        title: '检查完成',
        icon: 'success',
        duration: 1000
      })
      
      // 重新加载通知列表
      setTimeout(() => {
        this.loadNotifications()
      }, 1000)
      
    } catch (error) {
      handleError(error, {
        showToast: true,
        context: '检查过期提醒'
      })
    }
  },

  // 下拉刷新
  onPullDownRefresh() {
    this.loadNotifications().finally(() => {
      wx.stopPullDownRefresh()
    })
  },

  // 点击某条通知，跳转到物品详情
  onNotificationTap(e) {
    const itemId = e.currentTarget.dataset.itemId
    if (!itemId) {
      wx.showToast({
        title: '未找到对应物品',
        icon: 'none'
      })
      return
    }

    wx.navigateTo({
      url: `/pages/item-detail/item-detail?id=${itemId}`,
      fail: (err) => {
        handleError(err, {
          showToast: true,
          context: '打开物品详情'
        })
      }
    })
  },

  // 格式化日期
  formatDate(dateString) {
    if (!dateString) {
      return ''
    }
    
    try {
      const date = new Date(dateString)
      const now = new Date()
      const diff = now.getTime() - date.getTime()
      const days = Math.floor(diff / (1000 * 60 * 60 * 24))
      
      if (days === 0) {
        return '今天'
      } else if (days === 1) {
        return '昨天'
      } else if (days < 7) {
        return `${days}天前`
      } else {
        const month = String(date.getMonth() + 1).padStart(2, '0')
        const day = String(date.getDate()).padStart(2, '0')
        return `${month}-${day}`
      }
    } catch (error) {
      handleError(error, {
        showToast: false,
        log: true,
        context: '格式化日期'
      })
      return dateString
    }
  },

  // 格式化时间
  formatTime(dateString) {
    if (!dateString) {
      return ''
    }
    
    try {
      const date = new Date(dateString)
      const hours = String(date.getHours()).padStart(2, '0')
      const minutes = String(date.getMinutes()).padStart(2, '0')
      return `${hours}:${minutes}`
    } catch (error) {
      handleError(error, {
        showToast: false,
        log: true,
        context: '格式化时间'
      })
      return ''
    }
  },

  // 获取剩余天数的颜色类
  getRemainingDaysColorClass(days) {
    if (days < 0) return 'expired'
    if (days === 0) return 'today'
    if (days <= 7) return 'warning'
    if (days <= 30) return 'notice'
    return 'normal'
  }
})