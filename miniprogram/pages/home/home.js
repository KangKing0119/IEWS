const app = getApp()
const { request } = require('../../utils/request.js')
const { handleError } = require('../../utils/errorHandler.js')

Page({
  data: {
    items: [],
    loading: false,
    isLoggingIn: false,
    searchKeyword: '',
    filterType: 'all', // all, expiring, expired
    isEmpty: false,
    showAnnouncement: false,
    announcements: [],
    hasShownAnnouncement: false // 标记是否已显示过公告
  },

  onLoad() {
    // 开启页面分享能力（好友/朋友圈）
    this.enableShareMenus()

    this.checkLoginAndLoadData()
    // 首次加载时获取公告
    this.fetchAnnouncements()
  },

  onShow() {
    this.enableShareMenus()
    this.checkLoginAndLoadData()
  },

  // 开启分享菜单
  enableShareMenus() {
    wx.showShareMenu({
      withShareTicket: true,
      menus: ['shareAppMessage', 'shareTimeline']
    })
  },

  // 检查登录状态并加载数据
  checkLoginAndLoadData() {
    if (!app.globalData.token) {
      // 如果还没有登录，则进行静默登录
      this.silentLoginAndLoad()
      return
    }
    this.loadItems()
  },

  // 静默登录并在成功后加载数据
  silentLoginAndLoad() {
    // 避免重复触发登录
    if (this.data.isLoggingIn) return

    this.setData({
      isLoggingIn: true,
      loading: true
    })

    const finishWithError = (message) => {
      if (message) {
        wx.showToast({
          title: message,
          icon: 'none'
        })
      }
      this.setData({
        isLoggingIn: false,
        loading: false,
        isEmpty: true
      })
    }

    wx.login({
      success: (loginRes) => {
        if (!loginRes.code) {
          finishWithError('微信登录失败，请稍后重试')
          return
        }

        // 使用微信登录 code 调用后端登录接口
        request({
          url: '/auth/wechat/login',
          method: 'POST',
          data: { code: loginRes.code },
          showLoading: false,
          showError: false,
          needAuth: false
        })
          .then((result) => {
            const { token, userInfo } = result || {}

            if (!token) {
              finishWithError('登录失败，请稍后重试')
              return
            }

            // 保存到全局和本地
            try {
              app.globalData.token = token
              app.globalData.userInfo = userInfo || null
              wx.setStorageSync('token', token)
              if (userInfo) {
                wx.setStorageSync('userInfo', userInfo)
              }
            } catch (e) {
              handleError(e, {
                showToast: false,
                context: '保存登录信息'
              })
              finishWithError('登录信息保存失败')
              return
            }

            this.setData({
              isLoggingIn: false,
              loading: false
            })
            // 登录成功后加载物品列表
            this.loadItems()
          })
          .catch((error) => {
            handleError(error, {
              showToast: true,
              context: '静默登录'
            })
            finishWithError('登录失败，请检查网络后重试')
          })
      },
      fail: (err) => {
        handleError(err, {
          showToast: false,
          context: '微信登录'
        })
        finishWithError('微信登录失败，请检查网络')
      }
    })
  },

  // 加载物品列表
  async loadItems() {
    if (this.data.loading) return
    
    this.setData({ loading: true })
    
    try {
      let url = '/items'
      if (this.data.filterType === 'expiring') {
        url = '/items/expiring?days=30'
      } else if (this.data.filterType === 'expired') {
        url = '/items/expired'
      }

      const result = await request({
        url: url,
        showError: true
      })
      
      // 处理图片URL
      const items = (result.data || []).map(item => {
        // 如果没有图片，设置为默认图片
        if (!item.imageUrl) {
          item.fullImageUrl = '../../images/default-item.png'
        } else if (item.imageUrl.startsWith('/uploads/')) {
          item.fullImageUrl = app.globalData.baseUrl.replace(/\/api$/, '') + item.imageUrl
        } else {
          item.fullImageUrl = item.imageUrl
        }
        return item
      })
      
      this.setData({
        items: items,
        loading: false,
        isEmpty: items.length === 0
      })
      
    } catch (error) {
      handleError(error, {
        showToast: true,
        context: '加载物品列表'
      })
      this.setData({ 
        loading: false,
        isEmpty: true
      })
    }
  },

  // 切换筛选类型
  onFilterChange(e) {
    const filterType = e.currentTarget.dataset.type
    this.setData({ 
      filterType,
      searchKeyword: '' // 清空搜索
    })
    this.loadItems()
  },

  // 搜索输入
  onSearchInput(e) {
    const keyword = e.detail.value.trim()
    this.setData({ searchKeyword: keyword })
    
    // 如果搜索框为空，重新加载当前筛选条件下的数据
    if (!keyword) {
      this.loadItems()
    }
  },

  // 执行搜索
  async onSearch() {
    const keyword = this.data.searchKeyword.trim()
    if (!keyword) {
      this.loadItems()
      return
    }

    if (this.data.loading) return
    
    this.setData({ loading: true })
    
    try {
      // 如果当前有筛选条件，需要结合搜索和筛选
      let url = '/items/search?keyword=' + encodeURIComponent(keyword)
      if (this.data.filterType === 'expiring') {
        url = '/items/search?keyword=' + encodeURIComponent(keyword) + '&filter=expiring&days=30'
      } else if (this.data.filterType === 'expired') {
        url = '/items/search?keyword=' + encodeURIComponent(keyword) + '&filter=expired'
      }
      
      const result = await request({
        url: url,
        showError: true
      })
      
      // 处理图片URL
      const items = (result.data || []).map(item => {
        // 如果没有图片，设置为默认图片
        if (!item.imageUrl) {
          item.fullImageUrl = '../../images/default-item.png'
        } else if (item.imageUrl.startsWith('/uploads/')) {
          item.fullImageUrl = app.globalData.baseUrl.replace(/\/api$/, '') + item.imageUrl
        } else {
          item.fullImageUrl = item.imageUrl
        }
        return item
      })
      
      this.setData({
        items: items,
        loading: false,
        isEmpty: items.length === 0
      })
      
    } catch (error) {
      handleError(error, {
        showToast: true,
        context: '搜索物品'
      })
      this.setData({ 
        loading: false,
        isEmpty: true
      })
    }
  },

  // 查看物品详情
  onItemTap(e) {
    const itemId = e.currentTarget.dataset.id
    if (!itemId) {
      wx.showToast({
        title: '物品信息无效',
        icon: 'none'
      })
      return
    }
    
    wx.navigateTo({
      url: `/pages/item-detail/item-detail?id=${itemId}`,
      fail: (err) => {
        handleError(err, {
          context: '跳转物品详情页'
        })
      }
    })
  },

  // 跳转到添加物品页面
  onAddItem() {
    wx.navigateTo({
      url: '/pages/scan/scan',
      fail: (err) => {
        handleError(err, {
          context: '跳转扫码页面'
        })
      }
    })
  },

  // 下拉刷新
  onPullDownRefresh() {
    this.loadItems().finally(() => {
      wx.stopPullDownRefresh()
    })
  },

  // 格式化剩余天数显示
  formatRemainingDays(days) {
    if (days < 0) return '已过期'
    if (days === 0) return '今天过期'
    if (days === 1) return '明天过期'
    return `${days}天后过期`
  },

  // 获取状态颜色类名
  getStatusColorClass(statusColor) {
    return `status-${statusColor}`
  },

  // 获取系统公告
  async fetchAnnouncements() {
    // 如果已经显示过公告，不再获取
    if (this.data.hasShownAnnouncement) {
      return
    }

    try {
      const result = await request({
        url: '/announcements/active',
        method: 'GET',
        showLoading: false,
        showError: false,
        needAuth: false
      })
      
      if (result.success && result.data && result.data.length > 0) {
        // 格式化公告数据
        const formattedAnnouncements = result.data.map(item => ({
          ...item,
          publishTime: this.formatDateTime(item.publishTime)
        }))
        
        // 延迟显示公告弹窗，确保页面已加载完成
        setTimeout(() => {
          this.setData({
            announcements: formattedAnnouncements,
            showAnnouncement: true,
            hasShownAnnouncement: true // 标记已显示
          })
        }, 800)
      }
    } catch (error) {
      // 公告获取失败不影响正常使用，静默处理
      console.log('获取公告失败:', error)
    }
  },

  // 关闭公告弹窗
  closeAnnouncement() {
    this.setData({
      showAnnouncement: false
    })
  },

  // 格式化日期时间
  formatDateTime(dateStr) {
    if (!dateStr) return ''
    const date = new Date(dateStr)
    const year = date.getFullYear()
    const month = String(date.getMonth() + 1).padStart(2, '0')
    const day = String(date.getDate()).padStart(2, '0')
    const hour = String(date.getHours()).padStart(2, '0')
    const minute = String(date.getMinutes()).padStart(2, '0')
    return `${year}-${month}-${day} ${hour}:${minute}`
  },

  // 转发给朋友
  onShareAppMessage() {
    return {
      title: '有没有过期 - 物品保质期智能管理',
      path: '/pages/home/home'
    }
  },

  // 分享到朋友圈
  onShareTimeline() {
    return {
      title: '有没有过期 - 帮你管理物品保质期',
      query: ''
    }
  }
})