const app = getApp()
const { request, uploadFile } = require('../../utils/request.js')
const { handleError, handleValidationError } = require('../../utils/errorHandler.js')

Page({
  data: {
    form: {
      name: '',
      location: '',
      productionDate: '',
      expirationPeriod: '',
      expirationPeriodUnit: 'day', // 保质期单位：day(天), month(月), year(年)
      imageUrl: ''
    },
    submitting: false,
    maxDate: '', // 今天的日期
    fromScan: false, // 是否来自扫码
    barcode: '', // 扫码得到的条码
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
    
    // 设置最大日期为今天
    const today = new Date()
    const maxDate = today.getFullYear() + '-' + 
                   String(today.getMonth() + 1).padStart(2, '0') + '-' + 
                   String(today.getDate()).padStart(2, '0')
    
    // 初始化单位索引
    const unitIndex = this.data.unitValues.indexOf(this.data.form.expirationPeriodUnit)
    
    this.setData({ 
      maxDate,
      unitIndex: unitIndex >= 0 ? unitIndex : 0
    })
    
    // 如果是从扫码页面跳转过来的，预填信息
    if (options.name) {
      this.setData({
        'form.name': decodeURIComponent(options.name),
        fromScan: true
      })
    }
    if (options.barcode) {
      this.setData({
        barcode: decodeURIComponent(options.barcode)
      })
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

  // 输入处理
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
      maxDuration: 30,
      camera: 'back',
      success: (res) => {
        if (res.tempFiles && res.tempFiles.length > 0) {
          const tempFilePath = res.tempFiles[0].tempFilePath
          this.setData({
            'form.imageUrl': tempFilePath
          })
        } else {
          wx.showToast({
            title: '未选择图片',
            icon: 'none'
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
          title: '选择图片失败，请重试',
          icon: 'none'
        })
      }
    })
  },

  // 删除图片
  onDeleteImage() {
    this.setData({
      'form.imageUrl': ''
    })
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
    
    // 检查生产日期是否在未来
    const prodDate = new Date(productionDate)
    const today = new Date()
    today.setHours(0, 0, 0, 0)
    if (prodDate > today) {
      handleValidationError('productionDate', '生产日期不能晚于今天')
      return false
    }
    
    if (!expirationPeriod || expirationPeriod <= 0) {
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
    
    if (expirationPeriod > maxValue) {
      handleValidationError('expirationPeriod', `保质期不能超过${maxLabel}`)
      return false
    }
    
    return true
  },

  // 上传图片到服务器
  async uploadImage() {
    const { imageUrl } = this.data.form
    
    // 如果没有图片，直接返回null
    if (!imageUrl) {
      return null
    }
    
    try {
      const result = await uploadFile({
        url: '/upload/image',
        filePath: imageUrl,
        showLoading: true,
        loadingText: '上传图片中...',
        showError: true
      })
      
      return result.data // 返回服务器上的图片URL
      
    } catch (error) {
      handleError(error, {
        showToast: false,
        context: '上传图片'
      })
      
      // 重新抛出错误，让调用方知道上传失败
      throw new Error('图片上传失败，请重试')
    }
  },

  // 提交表单
  async onSubmit() {
    if (!this.validateForm()) {
      return
    }
    
    if (this.data.submitting) {
      wx.showToast({
        title: '正在提交，请稍候',
        icon: 'none'
      })
      return
    }
    
    this.setData({ submitting: true })
    
    try {
      // 先上传图片
      let serverImageUrl = null
      if (this.data.form.imageUrl) {
        try {
          serverImageUrl = await this.uploadImage()
        } catch (uploadError) {
          this.setData({ submitting: false })
          wx.showToast({
            title: uploadError.message || '图片上传失败',
            icon: 'none'
          })
          return
        }
      }
      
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
      
      // 准备请求数据
      const requestData = {
        name: this.data.form.name.trim(),
        location: this.data.form.location.trim() || null,
        productionDate: this.data.form.productionDate,
        expirationPeriod: expirationPeriodInDays,
        imageUrl: serverImageUrl
      }
      
      // 如果有条码信息，可以在这里添加
      if (this.data.barcode) {
        requestData.barcode = this.data.barcode
      }
      
      // 提交数据
      const result = await request({
        url: '/items',
        method: 'POST',
        data: requestData,
        showLoading: true,
        loadingText: '添加中...',
        showError: true
      })
      
      this.setData({ submitting: false })
      
      wx.showToast({
        title: '添加成功',
        icon: 'success',
        duration: 1500
      })
      
      // 返回主页面
      setTimeout(() => {
        wx.switchTab({
          url: '/pages/home/home',
          fail: (err) => {
            handleError(err, {
              context: '跳转首页'
            })
            // 如果switchTab失败，尝试返回上一页
            wx.navigateBack({
              fail: () => {
                wx.reLaunch({
                  url: '/pages/home/home'
                })
              }
            })
          }
        })
      }, 1500)
      
    } catch (error) {
      handleError(error, {
        showToast: true,
        context: '添加物品'
      })
      this.setData({ submitting: false })
    }
  },

  // 重置表单
  onReset() {
    wx.showModal({
      title: '确认重置',
      content: '确定要清空所有输入内容吗？',
      confirmColor: '#ff6b6b',
      success: (res) => {
        if (res.confirm) {
          this.setData({
            form: {
              name: this.data.fromScan ? this.data.form.name : '', // 保留扫码得到的名称
              location: '',
              productionDate: '',
              expirationPeriod: '',
              expirationPeriodUnit: 'day',
              imageUrl: ''
            }
          })
          
          wx.showToast({
            title: '已重置',
            icon: 'success',
            duration: 1000
          })
        }
      },
      fail: (err) => {
        handleError(err, {
          context: '重置表单'
        })
      }
    })
  }
})