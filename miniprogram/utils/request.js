/**
 * 统一的网络请求封装
 * 兼容微信小程序 2.17.0+ 版本
 * 支持最新的 API 特性和错误处理
 */

const app = getApp()

/**
 * 封装的网络请求方法
 * @param {Object} options - 请求配置
 * @param {String} options.url - 请求路径（相对于baseUrl）
 * @param {String} options.method - 请求方法，默认GET
 * @param {Object} options.data - 请求数据
 * @param {Object} options.header - 自定义请求头
 * @param {Boolean} options.showLoading - 是否显示加载提示，默认false
 * @param {String} options.loadingText - 加载提示文本
 * @param {Boolean} options.showError - 是否显示错误提示，默认true
 * @param {Boolean} options.needAuth - 是否需要token认证，默认true
 */
function request(options) {
  return new Promise((resolve, reject) => {
    const {
      url,
      method = 'GET',
      data = {},
      header = {},
      showLoading = false,
      loadingText = '加载中...',
      showError = true,
      needAuth = true
    } = options

    // 显示加载提示
    if (showLoading) {
      wx.showLoading({
        title: loadingText,
        mask: true
      })
    }

    // 构建请求头
    const requestHeader = {
      'content-type': 'application/json',
      ...header
    }

    // 添加认证token
    if (needAuth && app.globalData.token) {
      requestHeader['Authorization'] = `Bearer ${app.globalData.token}`
    }

    // 发起请求
    const fullUrl = `${app.globalData.baseUrl}${url}`
    console.log('[Request] 发起请求:', {
      url: fullUrl,
      method: method,
      needAuth: needAuth,
      hasToken: !!app.globalData.token
    })
    
    wx.request({
      url: fullUrl,
      method: method,
      data: data,
      header: requestHeader,
      timeout: 10000, // 设置超时时间为10秒
      success: (res) => {
        if (showLoading) {
          wx.hideLoading()
        }

        // 记录响应
        console.log('[Request] 收到响应:', {
          url: fullUrl,
          statusCode: res.statusCode,
          success: res.data?.success
        })

        // 处理业务逻辑
        if (res.statusCode === 200) {
          if (res.data && res.data.success) {
            // 请求成功
            resolve(res.data)
          } else {
            // 业务失败
            const errorMsg = res.data?.message || '操作失败'

            // 账号封禁：只影响登录，这里做统一处理，清理登录态并跳转登录页
            if (errorMsg && errorMsg.includes('封禁')) {
              handleBanError(errorMsg)
            } else if (showError) {
              showErrorToast(errorMsg)
            }

            reject({
              type: 'business',
              message: errorMsg,
              data: res.data
            })
          }
        } else if (res.statusCode === 401) {
          // token失效，跳转登录
          handleAuthError()
          reject({
            type: 'auth',
            message: '登录已失效，请重新登录',
            statusCode: 401
          })
        } else if (res.statusCode === 403) {
          // 无权限
          const errorMsg = '您没有权限执行此操作'
          if (showError) {
            showErrorToast(errorMsg)
          }
          reject({
            type: 'permission',
            message: errorMsg,
            statusCode: 403
          })
        } else if (res.statusCode === 404) {
          // 资源不存在
          const errorMsg = '请求的资源不存在'
          if (showError) {
            showErrorToast(errorMsg)
          }
          reject({
            type: 'notfound',
            message: errorMsg,
            statusCode: 404
          })
        } else if (res.statusCode >= 500) {
          // 服务器错误
          const errorMsg = '服务器繁忙，请稍后再试'
          if (showError) {
            showErrorToast(errorMsg)
          }
          reject({
            type: 'server',
            message: errorMsg,
            statusCode: res.statusCode
          })
        } else {
          // 其他错误
          const errorMsg = res.data?.message || '请求失败，请稍后重试'
          if (showError) {
            showErrorToast(errorMsg)
          }
          reject({
            type: 'http',
            message: errorMsg,
            statusCode: res.statusCode
          })
        }
      },
      fail: (err) => {
        if (showLoading) {
          wx.hideLoading()
        }

        // 详细记录网络错误
        console.error('[Request] 网络请求失败:', {
          url: fullUrl,
          errMsg: err.errMsg,
          errno: err.errno,
          statusCode: err.statusCode,
          fullError: err
        })

        // 网络错误
        let errorMsg = '网络连接失败，请检查网络设置'
        
        if (err.errMsg) {
          if (err.errMsg.includes('timeout')) {
            errorMsg = '请求超时，请稍后重试'
          } else if (err.errMsg.includes('fail')) {
            errorMsg = '网络请求失败，请检查网络连接'
          } else if (err.errMsg.includes('certificate')) {
            errorMsg = '证书验证失败，请检查服务器配置'
          }
        }

        if (showError) {
          showErrorToast(errorMsg)
        }

        reject({
          type: 'network',
          message: errorMsg,
          error: err
        })
      }
    })
  })
}

/**
 * 上传文件
 * @param {Object} options - 上传配置
 */
function uploadFile(options) {
  return new Promise((resolve, reject) => {
    const {
      url,
      filePath,
      name = 'file',
      formData = {},
      showLoading = true,
      loadingText = '上传中...',
      showError = true
    } = options

    if (showLoading) {
      wx.showLoading({
        title: loadingText,
        mask: true
      })
    }

    wx.uploadFile({
      url: `${app.globalData.baseUrl}${url}`,
      filePath: filePath,
      name: name,
      formData: formData,
      timeout: 30000, // 设置上传超时时间为30秒
      header: {
        'Authorization': `Bearer ${app.globalData.token}`
      },
      success: (res) => {
        if (showLoading) {
          wx.hideLoading()
        }

        try {
          const data = JSON.parse(res.data)
          if (data.success) {
            resolve(data)
          } else {
            const errorMsg = data.message || '上传失败'
            if (showError) {
              showErrorToast(errorMsg)
            }
            reject({
              type: 'business',
              message: errorMsg,
              data: data
            })
          }
        } catch (e) {
          const errorMsg = '解析上传结果失败'
          if (showError) {
            showErrorToast(errorMsg)
          }
          reject({
            type: 'parse',
            message: errorMsg,
            error: e
          })
        }
      },
      fail: (err) => {
        if (showLoading) {
          wx.hideLoading()
        }

        const errorMsg = '上传失败，请重试'
        if (showError) {
          showErrorToast(errorMsg)
        }

        reject({
          type: 'network',
          message: errorMsg,
          error: err
        })
      }
    })
  })
}

/**
 * 显示错误提示
 */
function showErrorToast(message, duration = 2000) {
  wx.showToast({
    title: message,
    icon: 'none',
    duration: duration
  })
}

/**
 * 显示成功提示
 */
function showSuccessToast(message, duration = 1500) {
  wx.showToast({
    title: message,
    icon: 'success',
    duration: duration
  })
}

/**
 * 处理认证错误
 */
function handleAuthError() {
  // 清除登录信息
  if (app.clearLoginInfo) {
    app.clearLoginInfo()
  }

  // 显示提示
  wx.showToast({
    title: '登录已失效，正在重新登录...',
    icon: 'none',
    duration: 2000
  })

  // 清除本地 token 后返回首页，由首页执行静默登录
  setTimeout(() => {
    wx.reLaunch({
      url: '/pages/home/home'
    })
  }, 1500)
}

function handleBanError(message) {
  if (app.clearLoginInfo) {
    app.clearLoginInfo()
  }

  wx.showToast({
    title: message || '该账号已被封禁',
    icon: 'none',
    duration: 2000
  })

  setTimeout(() => {
    wx.reLaunch({
      url: '/pages/home/home'
    })
  }, 2000)
}

module.exports = {
  request,
  uploadFile,
  showErrorToast,
  showSuccessToast,
  handleBanError
}
