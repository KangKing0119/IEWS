<template>
  <div class="login-container">
    <div class="login-layout">
      <!-- 左侧品牌展示 -->
      <div class="brand-panel">
        <img class="brand-logo" src="/assets/logo.png" alt="logo" />
        <div class="brand-title">物品过期预警管理系统</div>
        <div class="brand-subtitle">Item Expiration Warning System</div>
      </div>

      <!-- 右侧登录框（保留原表单结构） -->
      <div class="login-box">
        <div class="login-card">
        <div class="login-header">
          <h2>{{ loginType === 'register' ? '注册管理员' : '登录' }}</h2>
        </div>
        
        <!-- 内容区固定高度，避免切换表单时抖动 -->
      <div class="login-content" :class="{ 'is-register': loginType === 'register' }">
        <!-- 密码登录表单 -->
        <el-form v-if="loginType === 'password'" :model="loginForm" :rules="rules" ref="loginFormRef" class="login-form">
        <el-form-item prop="username">
          <el-input
            v-model="loginForm.username"
            placeholder="请输入用户名"
            prefix-icon="User"
            size="large"
          />
        </el-form-item>
        
        <el-form-item prop="password">
          <el-input
            v-model="loginForm.password"
            type="password"
            placeholder="请输入密码"
            prefix-icon="Lock"
            size="large"
            @keyup.enter="handleLogin"
          />
        </el-form-item>
        
        <el-form-item prop="captcha">
          <div class="captcha-wrapper">
            <el-input
              v-model="loginForm.captcha"
              placeholder="请输入图形验证码"
              prefix-icon="Key"
              size="large"
              @keyup.enter="handleLogin"
              style="flex: 1; margin-right: 10px"
            />
            <div class="captcha-image" @click="refreshCaptcha" :title="'点击刷新验证码'">
              <img v-if="captchaImage" :src="captchaImage" alt="验证码" />
              <span v-else>加载中...</span>
            </div>
          </div>
        </el-form-item>
        
        <el-form-item>
          <el-button
            type="primary"
            size="large"
            :loading="loading"
            @click="handleLogin"
            style="width: 100%"
          >
            {{ loading ? '登录中...' : '登录' }}
          </el-button>
        </el-form-item>
      </el-form>

      <!-- 短信验证码登录表单 -->
      <el-form v-else-if="loginType === 'sms'" :model="smsLoginForm" :rules="smsLoginRules" ref="smsLoginFormRef" class="login-form">
        <el-form-item prop="phone">
          <el-input
            v-model="smsLoginForm.phone"
            placeholder="请输入手机号"
            prefix-icon="User"
            size="large"
          />
        </el-form-item>
        
        <el-form-item prop="smsCode">
          <div class="sms-code-wrapper">
            <el-input
              v-model="smsLoginForm.smsCode"
              placeholder="请输入短信验证码"
              prefix-icon="Message"
              size="large"
              @keyup.enter="handleSmsLogin"
              style="flex: 1; margin-right: 10px"
            />
            <el-button
              :disabled="!canSendSmsLogin || smsLoginCountdown > 0"
              @click="handleSendSmsLoginCode"
              :loading="smsLoginSendingSms"
            >
              {{ smsLoginCountdown > 0 ? `${smsLoginCountdown}秒后重试` : '发送验证码' }}
            </el-button>
          </div>
        </el-form-item>
        
        <el-form-item>
          <el-button
            type="primary"
            size="large"
            :loading="smsLoginLoading"
            @click="handleSmsLogin"
            style="width: 100%"
          >
            {{ smsLoginLoading ? '登录中...' : '登录' }}
          </el-button>
        </el-form-item>
      </el-form>

      <!-- 注册表单（同页面布局，不再弹窗） -->
      <el-form v-else-if="loginType === 'register'" :model="registerForm" :rules="registerRules" ref="registerFormRef" class="login-form">
        <el-form-item prop="username">
          <el-input v-model="registerForm.username" placeholder="请输入用户名" prefix-icon="User" size="large" />
        </el-form-item>

        <el-form-item prop="password">
          <el-input v-model="registerForm.password" type="password" show-password placeholder="请输入密码（至少6位）" prefix-icon="Lock" size="large" />
        </el-form-item>

        <el-form-item prop="confirmPassword">
          <el-input v-model="registerForm.confirmPassword" type="password" show-password placeholder="请再次输入密码" prefix-icon="Lock" size="large" />
        </el-form-item>

        <el-form-item prop="captcha">
          <div class="captcha-wrapper">
            <el-input v-model="registerForm.captcha" placeholder="请输入图形验证码" prefix-icon="Key" size="large" @keyup.enter="handleRegister" style="flex: 1; margin-right: 10px" />
            <div class="captcha-image" @click="refreshRegisterCaptcha" :title="'点击刷新验证码'">
              <img v-if="registerCaptchaImage" :src="registerCaptchaImage" alt="验证码" />
              <span v-else>加载中...</span>
            </div>
          </div>
        </el-form-item>

        <el-form-item>
          <el-button type="primary" size="large" :loading="registering" @click="handleRegister" style="width: 100%">
            {{ registering ? '注册中...' : '注册' }}
          </el-button>
        </el-form-item>
      </el-form>

      <!-- 占位：保证 if 链完整（理论上不会进入） -->
      <div v-else></div>
      
      </div>

      <div class="login-actions">
        <template v-if="loginType === 'register'">
          <el-button link type="primary" @click="switchToPasswordLogin">返回登录</el-button>
        </template>
        <template v-else>
          <el-button v-if="loginType === 'password'" link type="primary" @click="switchToSmsLogin">短信验证码登录</el-button>
          <el-button v-if="loginType === 'sms'" link type="primary" @click="switchToPasswordLogin">密码登录</el-button>
          <span class="divider">|</span>
          <el-button link type="primary" @click="switchToRegister">注册管理员账号</el-button>
        </template>
      </div>

    

      <!-- 图形验证码弹窗（用于发送短信验证码） -->
      <el-dialog v-model="captchaDialogVisible" title="图形验证码" width="400px">
        <el-form :model="captchaForm" :rules="captchaRules" ref="captchaFormRef" label-width="100px" @submit.prevent>
          <el-form-item label="图形验证码" prop="captcha">
            <div class="captcha-wrapper">
              <el-input v-model="captchaForm.captcha" placeholder="请输入图形验证码" style="flex: 1; margin-right: 10px" @keyup.enter.prevent="handleConfirmCaptcha" />
              <div class="captcha-image" @click="refreshDialogCaptcha" :title="'点击刷新验证码'">
                <img v-if="dialogCaptchaImage" :src="dialogCaptchaImage" alt="验证码" />
                <span v-else>加载中...</span>
              </div>
            </div>
          </el-form-item>
        </el-form>
        <template #footer>
          <el-button @click="captchaDialogVisible = false">取消</el-button>
          <el-button type="primary" @click="handleConfirmCaptcha">确认</el-button>
        </template>
      </el-dialog>

      <!-- 注册对话框已移除：改为页面内注册表单 -->
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, computed, onUnmounted } from 'vue'
import { useRouter } from 'vue-router'
import { useUserStore } from '@/store/user'
import { ElMessage } from 'element-plus'
import { getCaptcha, sendSmsCode, register } from '@/api/admin'

const router = useRouter()
const userStore = useUserStore()
const loginFormRef = ref(null)
const loading = ref(false)
const captchaImage = ref('')
const captchaKey = ref('')
const loginType = ref('password') // 'password' | 'sms' | 'register'

// 短信验证码登录相关
const smsLoginFormRef = ref(null)
const smsLoginLoading = ref(false)
const smsLoginForm = reactive({
  phone: '',
  smsCode: ''
})
const smsLoginSendingSms = ref(false)
const smsLoginCountdown = ref(0)
let smsLoginCountdownTimer = null

// 图形验证码弹窗相关（用于发送短信验证码）
const captchaDialogVisible = ref(false)
const captchaFormRef = ref(null)
const captchaForm = reactive({
  captcha: ''
})
const dialogCaptchaImage = ref('')
const dialogCaptchaKey = ref('')
const pendingSmsAction = ref(null) // 'smsLogin'

// 注册相关
const registerFormRef = ref(null)
const registering = ref(false)
// 注册不再使用短信验证码，改为图形验证码
const registerCaptchaImage = ref('')
const registerCaptchaKey = ref('')
const registerForm = reactive({
  username: '',
  password: '',
  confirmPassword: '',
  captcha: ''
})

const loginForm = reactive({
  username: '',
  password: '',
  captcha: ''
})

// 是否可以发送短信验证码（短信登录）
const canSendSmsLogin = computed(() => {
  return smsLoginForm.phone && smsLoginForm.phone.trim().length > 0
})


const rules = {
  username: [
    { required: true, message: '请输入用户名', trigger: 'blur' }
  ],
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' }
  ],
  captcha: [
    { required: true, message: '请输入图形验证码', trigger: 'blur' }
  ]
}

const smsLoginRules = {
  phone: [
    {
      required: true,
      message: '请输入手机号',
      trigger: 'blur',
      validator: (rule, value, callback) => {
        const phoneReg = /^1[3-9]\d{9}$/
        if (!value || value.trim().length === 0) {
          callback(new Error('请输入手机号'))
        } else if (!phoneReg.test(value.trim())) {
          callback(new Error('手机号格式不正确'))
        } else {
          callback()
        }
      }
    }
  ],
  smsCode: [
    { required: true, message: '请输入短信验证码', trigger: 'blur' }
  ]
}

const captchaRules = {
  captcha: [
    { required: true, message: '请输入图形验证码', trigger: 'blur' }
  ]
}

// 获取验证码
const refreshCaptcha = async () => {
  try {
    const response = await getCaptcha()
    captchaImage.value = response.data.image
    captchaKey.value = response.data.key
  } catch (error) {
    ElMessage.error('验证码获取失败，请刷新页面重试')
  }
}

// 切换到短信验证码登录
const switchToSmsLogin = () => {
  loginType.value = 'sms'
  smsLoginForm.phone = ''
  smsLoginForm.smsCode = ''
  smsLoginCountdown.value = 0
  if (smsLoginCountdownTimer) {
    clearInterval(smsLoginCountdownTimer)
    smsLoginCountdownTimer = null
  }
}

// 切换到密码登录
const switchToPasswordLogin = () => {
  loginType.value = 'password'
  loginForm.username = ''
  loginForm.password = ''
  loginForm.captcha = ''
  refreshCaptcha()
}

// 刷新弹窗中的图形验证码
const refreshDialogCaptcha = async () => {
  try {
    const response = await getCaptcha()
    dialogCaptchaImage.value = response.data.image
    dialogCaptchaKey.value = response.data.key
  } catch (error) {
    ElMessage.error('验证码获取失败，请刷新页面重试')
  }
}

// 发送短信验证码（短信登录）
const handleSendSmsLoginCode = async () => {
  if (!smsLoginFormRef.value) return
  
  // 验证手机号格式
  await smsLoginFormRef.value.validateField('phone', async (valid) => {
    if (!valid) return
    
    // 打开图形验证码弹窗
    pendingSmsAction.value = 'smsLogin'
    captchaDialogVisible.value = true
    captchaForm.captcha = ''
    await refreshDialogCaptcha()
  })
}

// 确认图形验证码并发送短信验证码
const handleConfirmCaptcha = async () => {
  if (!captchaFormRef.value) return
  
  await captchaFormRef.value.validate(async (valid) => {
    if (!valid) return
    
    captchaDialogVisible.value = false
    
    if (pendingSmsAction.value === 'smsLogin') {
      // 发送短信验证码（短信登录）
      smsLoginSendingSms.value = true
      try {
        await sendSmsCode({
          username: smsLoginForm.phone,
          captcha: captchaForm.captcha,
          captchaKey: dialogCaptchaKey.value
        })
        ElMessage.success('短信验证码已发送')
        
        smsLoginCountdown.value = 60
        smsLoginCountdownTimer = setInterval(() => {
          smsLoginCountdown.value--
          if (smsLoginCountdown.value <= 0) {
            clearInterval(smsLoginCountdownTimer)
            smsLoginCountdownTimer = null
          }
        }, 1000)
      } catch (error) {
        const rawMsg = error.response?.data?.message || error.message || ''
        const lowerMsg = String(rawMsg).toLowerCase()
        if (lowerMsg.includes('check frequency failed') || lowerMsg.includes('frequency') || rawMsg.includes('短信发送失败')) {
          ElMessage.error('操作过于频繁，请等待1分钟后再试')
        } else {
          ElMessage.error(rawMsg || '验证码发送失败，请检查网络后重试')
        }
        await refreshDialogCaptcha()
      } finally {
        smsLoginSendingSms.value = false
        captchaForm.captcha = ''
      }
    }
    
    pendingSmsAction.value = null
  })
}

// 短信验证码登录
const handleSmsLogin = async () => {
  if (!smsLoginFormRef.value) return
  
  await smsLoginFormRef.value.validate(async (valid) => {
    if (valid) {
      smsLoginLoading.value = true
      try {
        const loginData = {
          username: smsLoginForm.phone,
          smsCode: smsLoginForm.smsCode,
          loginType: 'sms'
        }
        const success = await userStore.login(loginData)
        if (success) {
          ElMessage.success('登录成功')
          router.push('/')
        }
      } finally {
        smsLoginLoading.value = false
      }
    }
  })
} 

const refreshRegisterCaptcha = async () => {
  try {
    const response = await getCaptcha()
    registerCaptchaImage.value = response.data.image
    registerCaptchaKey.value = response.data.key
  } catch (error) {
    ElMessage.error('验证码获取失败，请刷新页面重试')
  }
}

const switchToRegister = async () => {
  loginType.value = 'register'
  registerForm.username = ''
  registerForm.password = ''
  registerForm.confirmPassword = ''
  registerForm.captcha = ''
  await refreshRegisterCaptcha()
}

const validateConfirmPassword = (rule, value, callback) => {
  if (!value || value.trim().length === 0) {
    callback(new Error('请再次输入密码'))
  } else if (value !== registerForm.password) {
    callback(new Error('两次输入的密码不一致'))
  } else {
    callback()
  }
}

const registerRules = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    { min: 6, message: '密码长度至少6位', trigger: 'blur' }
  ],
  confirmPassword: [{ required: true, validator: validateConfirmPassword, trigger: 'blur' }],
  captcha: [{ required: true, message: '请输入图形验证码', trigger: 'blur' }]
}

const handleRegister = async () => {
  if (!registerFormRef.value) return

  await registerFormRef.value.validate(async (valid) => {
    if (!valid) return

    registering.value = true
    try {
      await register({
        username: registerForm.username,
        password: registerForm.password,
        captcha: registerForm.captcha,
        captchaKey: registerCaptchaKey.value
      })
      ElMessage.success('注册成功，请登录')
      loginType.value = 'password'
    } catch (error) {
      ElMessage.error(error.response?.data?.message || '注册失败')
    } finally {
      registering.value = false
    }
  })
}


const handleLogin = async () => {
  if (!loginFormRef.value) return
  
  await loginFormRef.value.validate(async (valid) => {
    if (valid) {
      loading.value = true
      try {
        const loginData = {
          username: loginForm.username,
          password: loginForm.password,
          captcha: loginForm.captcha,
          captchaKey: captchaKey.value,
          loginType: 'password'
        }
        await userStore.login(loginData)
        ElMessage.success('登录成功')
        router.push('/')
      } catch (error) {
        ElMessage.error(error?.message || '登录失败')
        // 登录失败，刷新验证码
        loginForm.captcha = ''
        refreshCaptcha()
      } finally {
        loading.value = false
      }
    }
  })
}

// 页面加载时获取验证码
onMounted(() => {
  refreshCaptcha()
})

// 清理定时器
onUnmounted(() => {
  if (smsLoginCountdownTimer) {
    clearInterval(smsLoginCountdownTimer)
  }
})
</script>

<style scoped>
.login-container {
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  background:
    radial-gradient(1100px 680px at 15% 10%, rgba(15, 23, 42, 0.06), transparent 60%),
    radial-gradient(900px 560px at 90% 25%, rgba(30, 58, 138, 0.06), transparent 62%),
    linear-gradient(180deg, #f6f7fb 0%, #eef1f7 45%, #e8edf5 100%);
  position: relative;
  overflow: hidden;
  padding: 20px;
}

.login-container::before {
  content: '';
  position: absolute;
  inset: -40%;
  background:
    radial-gradient(closest-side at 28% 35%, rgba(37, 99, 235, 0.10), transparent 70%),
    radial-gradient(closest-side at 72% 45%, rgba(15, 23, 42, 0.08), transparent 72%),
    radial-gradient(closest-side at 55% 75%, rgba(37, 99, 235, 0.06), transparent 72%);
  filter: blur(52px);
  opacity: 0.85;
  animation: login-business-float 14s ease-in-out infinite alternate;
  pointer-events: none;
}

.login-container::after {
  content: '';
  position: absolute;
  inset: 0;
  background: linear-gradient(120deg, rgba(255, 255, 255, 0.75), rgba(255, 255, 255, 0) 55%);
  opacity: 0.55;
  mix-blend-mode: overlay;
  transform: translate3d(0, 0, 0);
  animation: login-business-sheen 10s ease-in-out infinite;
  pointer-events: none;
}

@keyframes login-business-float {
  0% {
    transform: translate3d(-1.2%, -0.8%, 0);
  }
  100% {
    transform: translate3d(1.2%, 0.8%, 0);
  }
}

@keyframes login-business-sheen {
  0% {
    transform: translate3d(-6%, -2%, 0);
  }
  50% {
    transform: translate3d(2%, 1%, 0);
  }
  100% {
    transform: translate3d(-6%, -2%, 0);
  }
}

@media (prefers-reduced-motion: reduce) {
  .login-container::before,
  .login-container::after {
    animation: none;
  }
}

.login-layout {
  display: flex;
  width: 100%;
  max-width: 900px;
  background: rgba(255, 255, 255, 0.92);
  border-radius: 18px;
  box-shadow:
    0 26px 70px rgba(15, 23, 42, 0.18),
    0 10px 24px rgba(15, 23, 42, 0.10);
  overflow: hidden;
  position: relative;
  backdrop-filter: blur(16px);
  -webkit-backdrop-filter: blur(16px);
  border: 1px solid rgba(148, 163, 184, 0.28);
}

.login-layout::before {
  content: '';
  position: absolute;
  inset: 0;
  background:
    linear-gradient(180deg, rgba(255, 255, 255, 0.65), rgba(255, 255, 255, 0.18)),
    radial-gradient(900px 420px at 20% 18%, rgba(37, 99, 235, 0.08), transparent 62%);
  opacity: 0.85;
  pointer-events: none;
}

.login-layout {
  transition: transform 240ms ease, box-shadow 240ms ease;
}

.login-layout:hover {
  transform: translateY(-1px);
}

.brand-panel {
  flex: 0 0 300px;
  padding: 56px 28px;
  background:
    radial-gradient(900px 520px at 20% 30%, rgba(255, 255, 255, 0.10), transparent 60%),
    linear-gradient(135deg, #0f172a 0%, #111827 55%, #0b1020 100%);
  color: white;
  display: flex;
  flex-direction: column;
  justify-content: center;
  align-items: center;
  text-align: center;
  position: relative;
  overflow: hidden;
  z-index: 1;
}

.brand-panel::before {
  content: '';
  position: absolute;
  inset: 0;
  background:
    linear-gradient(120deg, rgba(37, 99, 235, 0.22), rgba(37, 99, 235, 0) 55%),
    radial-gradient(700px 420px at 70% 80%, rgba(255, 255, 255, 0.06), transparent 62%);
  opacity: 0.85;
  pointer-events: none;
  animation: brand-business-sheen 12s ease-in-out infinite;
  z-index: -1;
}

@keyframes brand-business-sheen {
  0% {
    transform: translate3d(-4%, -2%, 0);
  }
  50% {
    transform: translate3d(2%, 1%, 0);
  }
  100% {
    transform: translate3d(-4%, -2%, 0);
  }
}

@media (prefers-reduced-motion: reduce) {
  .brand-panel::before {
    animation: none;
  }
}

.brand-logo {
  width: 72px;
  height: 72px;
  margin-bottom: 20px;
}

.brand-title {
  font-size: 22px;
  font-weight: 600;
  margin-bottom: 8px;
}

.brand-subtitle {
  font-size: 14px;
  opacity: 0.85;
  margin-bottom: 0;
  font-weight: 400;
}

/* 右侧区域保持在自己的 div 中居中 */
.login-box {
  flex: 1;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 40px 0;
}

.login-card {
  width: 400px;
  padding: 40px 44px;
  display: flex;
  flex-direction: column;
}

.login-header {
  margin-bottom: 20px;
  text-align: center;
}

.login-header h2 {
  font-size: 28px;
  font-weight: 700;
  line-height: 1.2;
  color: #1a1a1a;
  margin: 0;
}

.login-form {
  margin-top: 12px;
}

.login-content {
  flex: 1;
  min-height: 320px;
  display: flex;
  flex-direction: column;
  justify-content: center;
}

.login-actions {
  text-align: center;
  margin-top: 16px;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 12px;
  font-size: 14px;
}

.divider {
  color: #dcdfe6;
  font-size: 12px;
}

.captcha-wrapper {
  display: flex;
  align-items: center;
  width: 100%;
}

.captcha-image {
  width: 120px;
  height: 40px;
  cursor: pointer;
  border: 1px solid #dcdfe6;
  border-radius: 4px;
  display: flex;
  align-items: center;
  justify-content: center;
  background: #f5f7fa;
  overflow: hidden;
  flex-shrink: 0;
}

.captcha-image:hover {
  border-color: #409eff;
}

.captcha-image img {
  width: 100%;
  height: 100%;
  display: block;
}

.sms-code-wrapper {
  display: flex;
  align-items: center;
  width: 100%;
  gap: 10px;
}

/* 响应式调整 */
@media (max-width: 768px) {
  .login-layout {
    flex-direction: column;
  }
  
  .brand-panel {
    padding: 40px 20px;
  }
  
  .login-box {
    width: 100%;
    padding: 40px 24px;
  }
}
</style>
