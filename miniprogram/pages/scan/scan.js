const app = getApp()
const { handleError } = require('../../utils/errorHandler.js')

Page({
  data: {
    scanning: false,
    scanResult: null,
    productInfo: null,
    loading: false,
    showBarcodeModal: false,
    manualBarcode: ''
  },

  onLoad() {
    this.checkLoginStatus()
  },

  onShow() {
    this.checkLoginStatus()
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

  // 开始扫码
  startScan() {
    wx.scanCode({
      scanType: ['barCode'],
      success: (res) => {
        if (res.result) {
          this.setData({
            scanResult: res.result,
            scanning: false
          })
          this.queryBarcode(res.result)
        } else {
          wx.showToast({
            title: '未识别到条码',
            icon: 'none'
          })
        }
      },
      fail: (err) => {
        handleError(err, {
          showToast: false,
          context: '扫码'
        })
        
        // 用户取消扫码不提示错误
        if (err.errMsg && err.errMsg.includes('cancel')) {
          return
        }
        
        wx.showToast({
          title: '扫码失败，请重试',
          icon: 'none'
        })
      }
    })
  },

  // 查询条码信息
  async queryBarcode(barcode) {
    if (!barcode) {
      wx.showToast({
        title: '条码信息无效',
        icon: 'none'
      })
      return
    }
    
    this.setData({ loading: true })
    
    try {
      const res = await new Promise((resolve, reject) => {
        wx.request({
          url: `${app.globalData.baseUrl}/barcode/query`,
          method: 'POST',
          header: {
            'content-type': 'application/x-www-form-urlencoded'
          },
          data: {
            barcode: barcode
          },
          success: (res) => {
            resolve(res)
          },
          fail: (err) => {
            reject(err)
          }
        })
      })
      
      this.setData({ loading: false })
      
      if (res.data && res.data.success) {
        // 查询成功
        this.setData({
          productInfo: {
            name: res.data.goodsName,
            barcode: barcode
          }
        })
        
        const confirmed = await this.showConfirmDialog(
          '查询成功',
          `找到商品：${res.data.goodsName}`,
          '添加物品',
          '重新扫码'
        )
        
        if (confirmed) {
          this.goToAddItem()
        } else {
          this.resetScan()
        }
      } else {
        // 查询失败或未找到商品
        const confirmed = await this.showConfirmDialog(
          '未找到商品',
          res.data?.message || '未找到商品信息，是否手动添加？',
          '手动添加',
          '重新扫码'
        )
        
        if (confirmed) {
          this.goToAddItem()
        } else {
          this.resetScan()
        }
      }
      
    } catch (error) {
      handleError(error, {
        showToast: false,
        context: '查询条码'
      })
      
      this.setData({ loading: false })
      
      // 查询失败，询问是否手动添加
      const confirmed = await this.showConfirmDialog(
        '查询失败',
        '网络连接失败，是否手动添加物品？',
        '手动添加',
        '重新扫码'
      )
      
      if (confirmed) {
        this.goToAddItem()
      } else {
        this.resetScan()
      }
    }
  },

  // 显示确认对话框
  showConfirmDialog(title, content, confirmText, cancelText) {
    return new Promise((resolve) => {
      wx.showModal({
        title: title,
        content: content,
        confirmText: confirmText,
        cancelText: cancelText,
        success: (res) => {
          resolve(res.confirm)
        },
        fail: () => {
          resolve(false)
        }
      })
    })
  },

  // 跳转到添加物品页面
  goToAddItem() {
    const params = []
    if (this.data.productInfo && this.data.productInfo.name) {
      params.push(`name=${encodeURIComponent(this.data.productInfo.name)}`)
    }
    if (this.data.scanResult) {
      params.push(`barcode=${encodeURIComponent(this.data.scanResult)}`)
    }
    
    const url = '/pages/add-item/add-item' + (params.length > 0 ? '?' + params.join('&') : '')
    wx.navigateTo({
      url: url,
      fail: (err) => {
        handleError(err, {
          context: '跳转添加物品页面'
        })
      }
    })
  },

  // 重置扫描状态
  resetScan() {
    this.setData({
      scanResult: null,
      productInfo: null,
      scanning: false,
      loading: false
    })
  },

  // 打开手动输入条码弹窗
  onManualInput() {
    this.setData({
      showBarcodeModal: true,
      manualBarcode: ''
    })
  },

  // 关闭手动输入条码弹窗
  closeBarcodeModal() {
    this.setData({
      showBarcodeModal: false,
      manualBarcode: ''
    })
  },

  // 条码输入框值改变
  onBarcodeInput(e) {
    this.setData({
      manualBarcode: e.detail.value
    })
  },

  // 确认手动输入条码
  confirmBarcodeInput() {
    const barcode = this.data.manualBarcode.trim()
    if (!barcode) {
      wx.showToast({
        title: '请输入条码',
        icon: 'none'
      })
      return
    }
    
    this.setData({
      showBarcodeModal: false,
      scanResult: barcode,
      manualBarcode: ''
    })
    
    this.queryBarcode(barcode)
  },

  // 直接添加物品
  onAddItemDirect() {
    wx.navigateTo({
      url: '/pages/add-item/add-item',
      fail: (err) => {
        handleError(err, {
          context: '跳转添加物品页面'
        })
      }
    })
  }
})