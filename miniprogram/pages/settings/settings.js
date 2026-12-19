const app = getApp()
const { request } = require('../../utils/request.js')
const { handleError, handleValidationError } = require('../../utils/errorHandler.js')

Page({
  data: {
    userInfo: null,
    userSetting: {
      firstThreshold: 30,
      secondThreshold: 7
    },
    email: '',
    verifyCode: '',
    showEmailPopup: false,
    emailInputFocus: false,
    sendingCode: false,
    sendCodeCooldown: 0,
    loading: false,
    avatarUrl: '../../images/profile-active.png',
    displayName: '欢迎使用有没有过期',
    profileSubtitle: '绑定邮箱以在过期前收到提醒'
  },

  onLoad() {
    this.enableShareMenus()
    this.checkLoginAndLoadData()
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

  onUnload() {
    if (this.cooldownTimer) {
      clearInterval(this.cooldownTimer)
      this.cooldownTimer = null
    }
  },

  openEmailPopup() {
    this.setData({
      showEmailPopup: true,
      verifyCode: '',
      emailInputFocus: false
    })

    // 先渲染弹窗，再触发聚焦
    setTimeout(() => {
      this.setData({
        emailInputFocus: true
      })
    }, 80)
  },

  closeEmailPopup() {
    this.setData({
      showEmailPopup: false,
      verifyCode: '',
      emailInputFocus: false
    })
  },

  stopTap() {},

  // 检查登录状态并加载数据
  checkLoginAndLoadData() {
    if (!app.globalData.token) {
      wx.reLaunch({
        url: '/pages/home/home'
      })
      return
    }
    
    const userInfo = app.globalData.userInfo
    const avatarUrl = userInfo && userInfo.avatarUrl
      ? userInfo.avatarUrl
      : '../../images/profile-active.png'
    this.setData({
      userInfo: userInfo,
      avatarUrl: avatarUrl
    })
    
    this.loadUserSetting()
    this.loadUserEmail()
    this.updateProfileDisplay()
  },

  // 加载用户设置
  async loadUserSetting() {
    try {
      const result = await request({
        url: '/settings',
        showError: false
      })
      
      this.setData({
        userSetting: result.data
      })
      
    } catch (error) {
      handleError(error, {
        showToast: false,
        log: true,
        context: '加载用户设置'
      })
      
      // 加载设置失败，使用默认值
      this.setData({
        userSetting: {
          firstThreshold: 30,
          secondThreshold: 7
        }
      })
    }
  },

  // 加载用户邮箱
  loadUserEmail() {
    const userInfo = app.globalData.userInfo
    if (userInfo && userInfo.email) {
      this.setData({
        email: userInfo.email
      })
    }
    this.updateProfileDisplay()
  },

  // 邮箱输入
  onEmailInput(e) {
    this.setData({
      email: e.detail.value
    })
  },

  // 验证码输入
  onVerifyCodeInput(e) {
    const value = (e.detail.value || '').replace(/\D/g, '').slice(0, 6)

    this.setData({
      verifyCode: value
    })

    if (value.length >= 6) {
      wx.hideKeyboard({
        fail: () => {}
      })
    }
  },

  // 发送邮箱验证码
  async onSendEmailCode() {
    const email = (this.data.email || '').trim()
    const currentEmail = ((this.data.userInfo && this.data.userInfo.email) || '').trim()

    if (!email) {
      wx.showToast({
        title: '请先输入邮箱',
        icon: 'none',
        duration: 1800
      })
      return
    }

    if (!this.isValidEmail(email)) {
      wx.showToast({
        title: '邮箱格式不正确',
        icon: 'none',
        duration: 2000
      })
      return
    }

    if (currentEmail && currentEmail.toLowerCase() === email.toLowerCase()) {
      wx.showToast({
        title: '邮箱未变更',
        icon: 'none',
        duration: 1800
      })
      return
    }

    if (this.data.sendCodeCooldown > 0 || this.data.sendingCode) {
      return
    }

    this.setData({ sendingCode: true })

    try {
      await request({
        url: '/auth/user/email/code',
        method: 'POST',
        data: { email },
        showError: true
      })

      wx.showToast({
        title: '验证码已发送',
        icon: 'success',
        duration: 1500
      })

      this.startSendCodeCooldown(60)
    } catch (error) {
      handleError(error, {
        context: '发送邮箱验证码'
      })
    } finally {
      this.setData({ sendingCode: false })
    }
  },

  startSendCodeCooldown(seconds = 60) {
    if (this.cooldownTimer) {
      clearInterval(this.cooldownTimer)
      this.cooldownTimer = null
    }

    this.setData({ sendCodeCooldown: seconds })
    this.cooldownTimer = setInterval(() => {
      const next = this.data.sendCodeCooldown - 1
      if (next <= 0) {
        clearInterval(this.cooldownTimer)
        this.cooldownTimer = null
        this.setData({ sendCodeCooldown: 0 })
      } else {
        this.setData({ sendCodeCooldown: next })
      }
    }, 1000)
  },

  // 保存邮箱（需验证码）
  async onSaveEmail() {
    const email = (this.data.email || '').trim()
    const verifyCode = (this.data.verifyCode || '').trim()
    const currentEmail = ((this.data.userInfo && this.data.userInfo.email) || '').trim()

    if (!email) {
      wx.showToast({
        title: '请输入邮箱地址',
        icon: 'none',
        duration: 1800
      })
      return
    }

    if (!this.isValidEmail(email)) {
      wx.showToast({
        title: '邮箱格式不正确',
        icon: 'none',
        duration: 2000
      })
      return
    }

    if (currentEmail && currentEmail.toLowerCase() === email.toLowerCase()) {
      wx.showToast({
        title: '邮箱未变更',
        icon: 'none',
        duration: 1800
      })
      return
    }

    if (!/^\d{6}$/.test(verifyCode)) {
      wx.showToast({
        title: '请输入6位验证码',
        icon: 'none',
        duration: 2000
      })
      return
    }

    try {
      await this.updateUserInfo({
        email,
        verifyCode
      })

      wx.showToast({
        title: '邮箱绑定成功',
        icon: 'success',
        duration: 1500
      })

      this.setData({
        verifyCode: '',
        showEmailPopup: false
      })

    } catch (error) {
      handleError(error, {
        context: '保存邮箱'
      })
    }
  },

  // 验证邮箱格式
  isValidEmail(email) {
    const emailRegex = /^[a-zA-Z0-9_+&*-]+(?:\.[a-zA-Z0-9_+&*-]+)*@(?:[a-zA-Z0-9-]+\.)+[a-zA-Z]{2,7}$/
    return emailRegex.test(email)
  },

  // 第一次提醒阈值变化
  onFirstThresholdChange(e) {
    const value = parseInt(e.detail.value)
    
    if (isNaN(value) || value <= 0) {
      handleValidationError('firstThreshold', '请输入有效的天数')
      return
    }
    
    if (value > 365) {
      handleValidationError('firstThreshold', '提醒天数不能超过365天')
      return
    }
    
    this.setData({
      'userSetting.firstThreshold': value
    })
    
    this.updateUserSetting()
  },

  // 第二次提醒阈值变化
  onSecondThresholdChange(e) {
    const value = parseInt(e.detail.value)
    
    if (isNaN(value) || value <= 0) {
      handleValidationError('secondThreshold', '请输入有效的天数')
      return
    }
    
    if (value > 365) {
      handleValidationError('secondThreshold', '提醒天数不能超过365天')
      return
    }
    
    this.setData({
      'userSetting.secondThreshold': value
    })
    
    this.updateUserSetting()
  },

  // 更新用户设置
  async updateUserSetting() {
    if (this.data.loading) {
      return
    }
    
    // 验证设置
    const { firstThreshold, secondThreshold } = this.data.userSetting
    
    if (firstThreshold <= secondThreshold) {
      wx.showToast({
        title: '第一次提醒天数必须大于第二次提醒天数',
        icon: 'none',
        duration: 2500
      })
      // 恢复原来的值
      this.loadUserSetting()
      return
    }
    
    this.setData({ loading: true })
    
    try {
      await request({
        url: '/settings',
        method: 'PUT',
        data: {
          firstThreshold: firstThreshold,
          secondThreshold: secondThreshold
        },
        showError: true
      })
      
      this.setData({ loading: false })
      
      wx.showToast({
        title: '设置已保存',
        icon: 'success',
        duration: 1500
      })
      
    } catch (error) {
      handleError(error, {
        showToast: true,
        context: '更新设置'
      })
      
      this.setData({ loading: false })
      
      // 恢复原来的值
      this.loadUserSetting()
    }
  },

  // 更新用户信息
  async updateUserInfo(data) {
    try {
      const result = await request({
        url: '/auth/user/info',
        method: 'PUT',
        data: data,
        showError: true
      })
      
      // 更新本地用户信息
      const updatedUserInfo = result.data
      app.globalData.userInfo = updatedUserInfo

      // 保存到本地存储
      try {
        wx.setStorageSync('userInfo', updatedUserInfo)
        console.log('用户信息已保存到本地存储')
      } catch (e) {
        console.error('保存用户信息失败:', e)
      }

      // 更新页面数据
      const avatarUrl = updatedUserInfo && updatedUserInfo.avatarUrl
        ? updatedUserInfo.avatarUrl
        : '../../images/profile-active.png'
      this.setData({
        userInfo: updatedUserInfo,
        avatarUrl: avatarUrl
      })
      this.updateProfileDisplay()
      
    } catch (error) {
      throw error
    }
  },

  // 更新个人信息展示
  updateProfileDisplay() {
    const userInfo = this.data.userInfo || {}
    const email = this.data.email || userInfo.email || ''
    const displayName = userInfo.nickname || userInfo.name || '欢迎使用有没有过期'
    const profileSubtitle = email || '绑定邮箱以在过期前收到提醒'

    this.setData({
      displayName,
      profileSubtitle
    })
  },

  // 关于我们
  onAbout() {
    wx.navigateTo({
      url: '/pages/about/about',
      fail: (err) => {
        handleError(err, {
          context: '跳转关于我们页面'
        })
      }
    })
  },

  // 转发给朋友
  onShareAppMessage() {
    return {
      title: '有没有过期 - 物品保质期智能管理',
      path: '/pages/welcome/welcome'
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