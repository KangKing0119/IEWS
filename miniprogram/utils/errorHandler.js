/**
 * 统一的错误处理工具
 */

/**
 * 错误类型映射
 */
const ERROR_TYPES = {
  NETWORK: 'network',           // 网络错误
  AUTH: 'auth',                 // 认证错误
  PERMISSION: 'permission',     // 权限错误
  BUSINESS: 'business',         // 业务错误
  VALIDATION: 'validation',     // 验证错误
  UNKNOWN: 'unknown'            // 未知错误
}

/**
 * 友好的错误提示映射
 */
const ERROR_MESSAGES = {
  // 网络相关
  'request:fail': '网络连接失败，请检查网络设置',
  'request:fail timeout': '请求超时，请稍后重试',
  'request:fail abort': '请求已取消',
  
  // 登录相关
  'getUserProfile:fail auth deny': '您拒绝了授权，无法登录',
  'login:fail': '微信登录失败，请重试',
  
  // 扫码相关
  'scanCode:fail cancel': '已取消扫码',
  'scanCode:fail': '扫码失败，请重试',
  
  // 选择图片相关
  'chooseMedia:fail cancel': '已取消选择图片',
  'chooseMedia:fail': '选择图片失败，请重试',
  
  // 上传相关
  'uploadFile:fail': '上传失败，请重试',
  
  // 存储相关
  'setStorage:fail': '保存数据失败',
  'getStorage:fail': '获取数据失败',
  
  // 默认错误
  'default': '操作失败，请稍后重试'
}

/**
 * 统一的错误处理函数
 * @param {Error|Object} error - 错误对象
 * @param {Object} options - 配置选项
 */
function handleError(error, options = {}) {
  const {
    showToast = true,      // 是否显示错误提示
    log = true,            // 是否记录日志
    rethrow = false,       // 是否重新抛出错误
    context = ''           // 错误上下文信息
  } = options

  // 解析错误信息
  const errorInfo = parseError(error, context)
  
  // 记录错误日志
  if (log) {
    logError(errorInfo)
  }
  
  // 显示错误提示
  if (showToast && errorInfo.message) {
    wx.showToast({
      title: errorInfo.message,
      icon: 'none',
      duration: 2000
    })
  }
  
  // 重新抛出错误
  if (rethrow) {
    throw error
  }
  
  return errorInfo
}

/**
 * 解析错误对象，获取友好的错误信息
 */
function parseError(error, context = '') {
  // 如果是字符串，直接返回
  if (typeof error === 'string') {
    return {
      type: ERROR_TYPES.UNKNOWN,
      message: error,
      context: context
    }
  }
  
  // 如果是我们封装的错误对象
  if (error && error.type) {
    return {
      type: error.type,
      message: error.message,
      context: context,
      data: error.data || null
    }
  }
  
  // 如果是微信API错误
  if (error && error.errMsg) {
    const message = getFriendlyMessage(error.errMsg)
    return {
      type: getErrorType(error.errMsg),
      message: message,
      context: context,
      original: error.errMsg
    }
  }
  
  // 如果是标准Error对象
  if (error instanceof Error) {
    return {
      type: ERROR_TYPES.UNKNOWN,
      message: error.message || '发生未知错误',
      context: context,
      stack: error.stack
    }
  }
  
  // 其他情况
  return {
    type: ERROR_TYPES.UNKNOWN,
    message: '发生未知错误',
    context: context,
    raw: error
  }
}

/**
 * 获取友好的错误提示信息
 */
function getFriendlyMessage(errMsg) {
  if (!errMsg) {
    return ERROR_MESSAGES.default
  }
  
  // 精确匹配
  if (ERROR_MESSAGES[errMsg]) {
    return ERROR_MESSAGES[errMsg]
  }
  
  // 模糊匹配
  for (let key in ERROR_MESSAGES) {
    if (errMsg.includes(key)) {
      return ERROR_MESSAGES[key]
    }
  }
  
  // 特殊处理
  if (errMsg.includes('cancel')) {
    return '操作已取消'
  }
  if (errMsg.includes('timeout')) {
    return '操作超时，请稍后重试'
  }
  if (errMsg.includes('fail')) {
    return '操作失败，请重试'
  }
  
  return ERROR_MESSAGES.default
}

/**
 * 根据错误信息获取错误类型
 */
function getErrorType(errMsg) {
  if (!errMsg) {
    return ERROR_TYPES.UNKNOWN
  }
  
  if (errMsg.includes('auth') || errMsg.includes('login')) {
    return ERROR_TYPES.AUTH
  }
  if (errMsg.includes('permission') || errMsg.includes('deny')) {
    return ERROR_TYPES.PERMISSION
  }
  if (errMsg.includes('network') || errMsg.includes('request:fail')) {
    return ERROR_TYPES.NETWORK
  }
  
  return ERROR_TYPES.UNKNOWN
}

/**
 * 记录错误日志
 */
function logError(errorInfo) {
  // 微信小程序环境下，始终输出详细信息便于调试
  // 在生产环境中，微信会自动收集错误信息
  try {
    console.group('🚫 错误信息')
    console.log('类型:', errorInfo.type)
    console.log('消息:', errorInfo.message)
    if (errorInfo.context) {
      console.log('上下文:', errorInfo.context)
    }
    if (errorInfo.data) {
      console.log('数据:', errorInfo.data)
    }
    if (errorInfo.original) {
      console.log('原始错误:', errorInfo.original)
    }
    if (errorInfo.stack) {
      console.log('堆栈:', errorInfo.stack)
    }
    console.groupEnd()
  } catch (e) {
    // 如果控制台方法不可用，静默处理
    console.error('错误日志:', errorInfo)
  }
  
  // 生产环境可以接入第三方日志服务
  // 例如：微信小程序数据助手、Sentry等
}

/**
 * 表单验证错误处理
 */
function handleValidationError(field, message) {
  wx.showToast({
    title: message || `请检查${field}`,
    icon: 'none',
    duration: 2000
  })
  
  return {
    type: ERROR_TYPES.VALIDATION,
    field: field,
    message: message
  }
}

/**
 * 异步操作错误包装
 * 自动处理try-catch，简化错误处理
 */
async function asyncErrorHandler(asyncFn, options = {}) {
  try {
    return await asyncFn()
  } catch (error) {
    return handleError(error, options)
  }
}

/**
 * 显示操作确认对话框
 */
function showConfirm(options = {}) {
  const {
    title = '提示',
    content = '确定要执行此操作吗？',
    confirmText = '确定',
    cancelText = '取消',
    confirmColor = '#07C160'
  } = options
  
  return new Promise((resolve) => {
    wx.showModal({
      title: title,
      content: content,
      confirmText: confirmText,
      cancelText: cancelText,
      confirmColor: confirmColor,
      success: (res) => {
        resolve(res.confirm)
      },
      fail: () => {
        resolve(false)
      }
    })
  })
}

module.exports = {
  ERROR_TYPES,
  handleError,
  handleValidationError,
  showConfirm
}
