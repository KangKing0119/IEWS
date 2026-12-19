const app = getApp()
const { request, uploadFile } = require('../../utils/request.js')
const { handleError, handleValidationError, showConfirm } = require('../../utils/errorHandler.js')

Page({
  data: {
    item: null,
    loading: false,
    editing: false,
    form: {
      name: '',
      location: '',
      productionDate: '',
      expirationPeriod: '',
      expirationPeriodUnit: 'day', // 保质期单位：day(天), month(月), year(年)
      imageUrl: ''
    },
    unitOptions: ['天', '月', '年'], // 单位选项（显示文本）
    unitValues: ['day', 'month', 'year'], // 单位值
    unitIndex: 0, // 当前选中的单位索引
    unitLabels: {
      'day': '天',
      'month': '月',
      'year': '年'
    }
  },

  onLoad(options) {
    this.checkLoginStatus()
    
    if (options.id) {
      this.loadItemDetail(options.id)
    } else {
      wx.showToast({
        title: '物品信息无效',
        icon: 'none',
        duration: 2000
      })
      setTimeout(() => {
        wx.navigateBack({
          fail: () => {
            wx.switchTab({
              url: '/pages/home/home'
            })
          }
        })
      }, 2000)
    }
  },

  // 检查登录状态
  checkLoginStatus() {
    if (!app.globalData.token) {
      wx.reLaunch({
        url: '/pages/home/home'
      })
      return
    }
  },

  // 加载物品详情
  async loadItemDetail(itemId) {
    if (this.data.loading) return
    
    this.setData({ loading: true })
    
    try {
      const result = await request({
        url: `/items/${itemId}`,
        showError: false
      })
      
      const item = result.data
      // 处理图片URL
      if (!item.imageUrl) {
        item.fullImageUrl = '../../images/default-item.png'
      } else if (item.imageUrl.startsWith('/uploads/')) {
        item.fullImageUrl = app.globalData.baseUrl.replace(/\/api$/, '') + item.imageUrl
      } else {
        item.fullImageUrl = item.imageUrl
      }
      
      // 初始化单位索引
      const unitIndex = this.data.unitValues.indexOf(this.data.form.expirationPeriodUnit)
      
      this.setData({
        item: item,
        loading: false,
        unitIndex: unitIndex >= 0 ? unitIndex : 0,
        form: {
          name: item.name,
          location: item.location || '',
          productionDate: item.productionDate,
          expirationPeriod: item.expirationPeriod.toString(),
          expirationPeriodUnit: 'day', // 编辑时默认显示为天
          storageAdvice: item.storageAdvice,
          imageUrl: item.imageUrl || '',
          fullImageUrl: item.fullImageUrl || '../../images/default-item.png'
        }
      })
      
    } catch (error) {
      handleError(error, {
        showToast: false,
        context: '加载物品详情'
      })
      
      this.setData({ loading: false })
      
      let errorMsg = '加载失败'
      if (error.type === 'network') {
        errorMsg = '网络连接失败，请检查网络'
      } else if (error.type === 'notfound') {
        errorMsg = '物品不存在或已被删除'
      } else if (error.message) {
        errorMsg = error.message
      }
      
      wx.showToast({
        title: errorMsg,
        icon: 'none',
        duration: 2000
      })
      
      setTimeout(() => {
        wx.navigateBack({
          fail: () => {
            wx.switchTab({
              url: '/pages/home/home'
            })
          }
        })
      }, 2000)
    }
  },

  // 切换编辑模式
  toggleEdit() {
    this.setData({
      editing: !this.data.editing
    })
  },

  // 表单输入处理
  onNameInput(e) {
    this.setData({
      'form.name': e.detail.value
    })
  },

  onLocationInput(e) {
    this.setData({
      'form.location': e.detail.value
    })
  },

  onProductionDateChange(e) {
    this.setData({
      'form.productionDate': e.detail.value
    })
  },

  onExpirationPeriodInput(e) {
    const value = parseInt(e.detail.value) || ''
    this.setData({
      'form.expirationPeriod': value
    })
  },

  // 选择保质期单位
  onExpirationPeriodUnitChange(e) {
    const index = parseInt(e.detail.value)
    const unit = this.data.unitValues[index]
    this.setData({
      'form.expirationPeriodUnit': unit,
      unitIndex: index
    })
  },

  // 选择图片
  onChooseImage() {
    wx.chooseMedia({
      count: 1,
      mediaType: ['image'],
      sourceType: ['album', 'camera'],
      success: (res) => {
        if (res.tempFiles && res.tempFiles.length > 0) {
          const tempFilePath = res.tempFiles[0].tempFilePath
          this.setData({
            'form.imageUrl': tempFilePath,
            'form.fullImageUrl': tempFilePath
          })
        }
      },
      fail: (err) => {
        // 用户取消选择不提示错误，直接返回
        if (err.errMsg && err.errMsg.includes('cancel')) {
          return
        }
        
        // 其他错误才进行错误处理
        handleError(err, {
          showToast: false,
          context: '选择图片'
        })
        
        wx.showToast({
          title: '选择图片失败',
          icon: 'none'
        })
      }
    })
  },

  // 删除图片
  onDeleteImage() {
    this.setData({
      'form.imageUrl': '',
      'form.fullImageUrl': ''
    })
  },

  // 上传图片到服务器
  async uploadImage() {
    const { imageUrl } = this.data.form
    
    // 如果没有图片，直接返回null
    if (!imageUrl) {
      return null
    }
    
    // 如果图片URL是服务器地址（已经上传过了），直接返回
    if (imageUrl.startsWith('/uploads/')) {
      return imageUrl
    }
    
    // 其他情况（包括微信临时文件、本地文件等）都需要上传
    try {
      const result = await uploadFile({
        url: '/upload/image',
        filePath: imageUrl,
        showLoading: true,
        loadingText: '上传图片中...',
        showError: true
      })
      
      return result.data
      
    } catch (error) {
      handleError(error, {
        showToast: false,
        context: '上传图片'
      })
      throw new Error('图片上传失败')
    }
  },

  // 表单验证
  validateForm() {
    const { name, productionDate, expirationPeriod } = this.data.form
    
    if (!name || !name.trim()) {
      handleValidationError('name', '请输入物品名称')
      return false
    }
    
    if (name.trim().length > 50) {
      handleValidationError('name', '物品名称不能超过50个字符')
      return false
    }
    
    if (!productionDate) {
      handleValidationError('productionDate', '请选择生产日期')
      return false
    }
    
    const expirationPeriodNum = parseInt(expirationPeriod)
    if (!expirationPeriodNum || expirationPeriodNum <= 0) {
      const unitLabel = this.data.unitLabels[this.data.form.expirationPeriodUnit]
      handleValidationError('expirationPeriod', `请输入有效的保质期${unitLabel}数`)
      return false
    }
    
    // 根据单位验证最大值
    const { expirationPeriodUnit } = this.data.form
    let maxValue = 0
    let maxLabel = ''
    if (expirationPeriodUnit === 'day') {
      maxValue = 36500 // 100年
      maxLabel = '36500天'
    } else if (expirationPeriodUnit === 'month') {
      maxValue = 1200 // 100年
      maxLabel = '1200个月'
    } else if (expirationPeriodUnit === 'year') {
      maxValue = 100
      maxLabel = '100年'
    }
    
    if (expirationPeriodNum > maxValue) {
      handleValidationError('expirationPeriod', `保质期不能超过${maxLabel}`)
      return false
    }
    
    return true
  },

  // 保存修改
  async onSave() {
    if (!this.validateForm()) {
      return
    }
    
    try {
      // 先上传图片（如果有新图片）
      let serverImageUrl = await this.uploadImage()
      
      // 将保质期转换为天数
      const expirationPeriod = parseInt(this.data.form.expirationPeriod)
      const expirationPeriodUnit = this.data.form.expirationPeriodUnit
      let expirationPeriodInDays = expirationPeriod
      
      if (expirationPeriodUnit === 'month') {
        // 按月计算：1个月 = 30天
        expirationPeriodInDays = expirationPeriod * 30
      } else if (expirationPeriodUnit === 'year') {
        // 按年计算：1年 = 365天
        expirationPeriodInDays = expirationPeriod * 365
      }
      // day 单位已经是天数，无需转换
      
      const requestData = {
        name: this.data.form.name.trim(),
        location: this.data.form.location.trim() || null,
        productionDate: this.data.form.productionDate,
        expirationPeriod: expirationPeriodInDays,
        imageUrl: serverImageUrl
      }
      
      const result = await request({
        url: `/items/${this.data.item.id}`,
        method: 'PUT',
        data: requestData,
        showLoading: true,
        loadingText: '保存中...',
        showError: true
      })
      
      wx.showToast({
        title: '保存成功',
        icon: 'success'
      })
      
      // 更新本地数据并处理图片URL
      const item = result.data
      if (!item.imageUrl) {
        item.fullImageUrl = '../../images/default-item.png'
      } else if (item.imageUrl.startsWith('/uploads/')) {
        item.fullImageUrl = app.globalData.baseUrl.replace(/\/api$/, '') + item.imageUrl
      } else {
        item.fullImageUrl = item.imageUrl
      }
      
      // 重置单位索引
      const unitIndex = this.data.unitValues.indexOf(this.data.form.expirationPeriodUnit)
      
      this.setData({
        item: item,
        editing: false,
        unitIndex: unitIndex >= 0 ? unitIndex : 0,
        form: {
          name: item.name,
          location: item.location || '',
          productionDate: item.productionDate,
          expirationPeriod: item.expirationPeriod.toString(),
          expirationPeriodUnit: 'day',
          storageAdvice: item.storageAdvice,
          imageUrl: item.imageUrl || '',
          fullImageUrl: item.fullImageUrl || '../../images/default-item.png'
        }
      })
      
    } catch (error) {
      handleError(error, {
        showToast: true,
        context: '保存物品'
      })
    }
  },

  // 取消编辑
  onCancel() {
    // 恢复原始数据
    const item = this.data.item
    const unitIndex = this.data.unitValues.indexOf(this.data.form.expirationPeriodUnit)
    this.setData({
      editing: false,
      unitIndex: unitIndex >= 0 ? unitIndex : 0,
      form: {
        name: item.name,
        location: item.location || '',
        productionDate: item.productionDate,
        expirationPeriod: item.expirationPeriod.toString(),
        expirationPeriodUnit: 'day',
        storageAdvice: item.storageAdvice,
        imageUrl: item.imageUrl || '',
        fullImageUrl: item.fullImageUrl || ''
      }
    })
  },

  // 删除物品
  async onDelete() {
    const confirmed = await showConfirm({
      title: '确认删除',
      content: '确定要删除这个物品吗？删除后无法恢复。',
      confirmText: '删除',
      cancelText: '取消',
      confirmColor: '#ff4d4f'
    })
    
    if (confirmed) {
      this.deleteItem()
    }
  },

  // 执行删除
  async deleteItem() {
    try {
      await request({
        url: `/items/${this.data.item.id}`,
        method: 'DELETE',
        showLoading: true,
        loadingText: '删除中...',
        showError: true
      })
      
      wx.showToast({
        title: '删除成功',
        icon: 'success',
        duration: 1500
      })
      
      setTimeout(() => {
        wx.navigateBack({
          fail: () => {
            wx.switchTab({
              url: '/pages/home/home'
            })
          }
        })
      }, 1500)
      
    } catch (error) {
      handleError(error, {
        showToast: true,
        context: '删除物品'
      })
    }
  },

  // 格式化剩余天数
  formatRemainingDays(days) {
    if (days < 0) return '已过期'
    if (days === 0) return '今天过期'
    if (days === 1) return '明天过期'
    return `${days}天后过期`
  },

  // 获取状态颜色类名
  getStatusColorClass(statusColor) {
    return `status-${statusColor}`
  }
})