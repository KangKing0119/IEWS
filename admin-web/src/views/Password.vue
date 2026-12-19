<template>
  <div class="password-page">
    <el-card style="max-width: 600px; margin: 0 auto">
      <template #header>
        <span>修改密码</span>
      </template>
      
      <el-form :model="passwordForm" :rules="rules" ref="passwordFormRef" label-width="100px">
        <!-- 密码验证（未绑定手机号时显示） -->
        <!-- 密码验证（未绑定手机号时显示） -->
        <template v-if="!hasPhone">
          <el-form-item label="原密码" prop="oldPassword">
            <el-input
              v-model="passwordForm.oldPassword"
              type="password"
              placeholder="请输入原密码"
              show-password
            />
          </el-form-item>
          <el-form-item label="图形验证码" prop="captcha">
            <div class="captcha-wrapper">
              <el-input
                v-model="passwordForm.captcha"
                placeholder="请输入图形验证码"
                style="flex: 1; margin-right: 10px"
              />
              <div class="captcha-image" @click="refreshCaptcha" :title="'点击刷新验证码'">
                <img v-if="captchaImage" :src="captchaImage" alt="验证码" />
                <span v-else>加载中...</span>
              </div>
            </div>
          </el-form-item>
        </template>
        
        <!-- 短信验证码验证（绑定手机号时显示） -->
        <el-form-item v-if="hasPhone" label="短信验证码" prop="smsCode">
          <div class="sms-code-wrapper">
            <el-input
              v-model="passwordForm.smsCode"
              placeholder="请输入短信验证码"
              style="flex: 1; margin-right: 10px"
            />
            <el-button
              :disabled="countdown > 0"
              @click="handleSendSmsCode"
              :loading="sendingSms"
            >
              {{ countdown > 0 ? `${countdown}秒后重试` : '发送验证码' }}
            </el-button>
          </div>
        </el-form-item>
        
        <el-form-item label="新密码" prop="newPassword">
          <el-input
            v-model="passwordForm.newPassword"
            type="password"
            placeholder="请输入新密码"
            show-password
          />
        </el-form-item>
        
        <el-form-item label="确认密码" prop="confirmPassword">
          <el-input
            v-model="passwordForm.confirmPassword"
            type="password"
            placeholder="请再次输入新密码"
            show-password
          />
        </el-form-item>
        
        <el-form-item>
          <el-button type="primary" @click="handleSubmit">提交</el-button>
          <el-button @click="handleReset">重置</el-button>
        </el-form-item>
      </el-form>

      <!-- 图形验证码弹窗 -->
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
    </el-card>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted, onUnmounted } from 'vue'
import { changePassword, sendChangePasswordSms, getCaptcha, getMyPhone } from '@/api/admin'
import { ElMessage } from 'element-plus'

const passwordFormRef = ref(null)
const verifyType = ref('password') // password 或 sms
const sendingSms = ref(false)
const countdown = ref(0)
const captchaImage = ref('')
const captchaKey = ref('')
const hasPhone = ref(false) // 是否绑定手机号
let countdownTimer = null

// 图形验证码弹窗相关
const captchaDialogVisible = ref(false)
const captchaFormRef = ref(null)
const captchaForm = reactive({
  captcha: ''
})
const dialogCaptchaImage = ref('')
const dialogCaptchaKey = ref('')

const passwordForm = ref({
  oldPassword: '',
  newPassword: '',
  confirmPassword: '',
  smsCode: '',
  captcha: '',
  captchaKey: ''
})

// 获取验证码
const refreshCaptcha = async () => {
  try {
    const response = await getCaptcha()
    captchaImage.value = response.data.image
    captchaKey.value = response.data.key
  } catch (error) {
    ElMessage.error('验证码获取失败，请检查网络连接')
  }
}

const captchaRules = {
  captcha: [
    { required: true, message: '请输入图形验证码', trigger: 'blur' }
  ]
}

const validateConfirmPassword = (rule, value, callback) => {
  if (value === '') {
    callback(new Error('请再次输入新密码'))
  } else if (value !== passwordForm.value.newPassword) {
    callback(new Error('两次输入的密码不一致'))
  } else {
    callback()
  }
}

const rules = {
  oldPassword: [
    {
      required: true,
      message: '请输入原密码',
      trigger: 'blur',
      validator: (rule, value, callback) => {
        if (!hasPhone.value && (!value || value.trim().length === 0)) {
          callback(new Error('请输入原密码'))
        } else {
          callback()
        }
      }
    }
  ],
  captcha: [
    {
      required: true,
      message: '请输入图形验证码',
      trigger: 'blur',
      validator: (rule, value, callback) => {
        if (!hasPhone.value && (!value || value.trim().length === 0)) {
          callback(new Error('请输入图形验证码'))
        } else {
          callback()
        }
      }
    }
  ],
  smsCode: [
    {
      required: true,
      message: '请输入短信验证码',
      trigger: 'blur',
      validator: (rule, value, callback) => {
        if (hasPhone.value && (!value || value.trim().length === 0)) {
          callback(new Error('请输入短信验证码'))
        } else {
          callback()
        }
      }
    }
  ],
  newPassword: [
    { required: true, message: '请输入新密码', trigger: 'blur' },
    { min: 6, message: '密码长度至少6位', trigger: 'blur' }
  ],
  confirmPassword: [
    { required: true, validator: validateConfirmPassword, trigger: 'blur' }
  ]
}

// 刷新弹窗中的图形验证码
const refreshDialogCaptcha = async () => {
  try {
    const response = await getCaptcha()
    dialogCaptchaImage.value = response.data.image
    dialogCaptchaKey.value = response.data.key
  } catch (error) {
    ElMessage.error('验证码获取失败，请检查网络连接')
  }
}

// 加载手机号状态
const loadPhoneStatus = async () => {
  try {
    const res = await getMyPhone()
    hasPhone.value = !!res.data.hasPhone
    // 根据是否有手机号设置验证方式
    verifyType.value = hasPhone.value ? 'sms' : 'password'
  } catch (e) {
    // 忽略错误
  }
}

// 发送短信验证码
const handleSendSmsCode = async () => {
  // 打开图形验证码弹窗
  captchaDialogVisible.value = true
  captchaForm.captcha = ''
  await refreshDialogCaptcha()
}

// 确认图形验证码并发送短信验证码
const handleConfirmCaptcha = async () => {
  if (!captchaFormRef.value) return
  
  await captchaFormRef.value.validate(async (valid) => {
    if (!valid) return
    
    sendingSms.value = true
    try {
      await sendChangePasswordSms({
        captcha: captchaForm.captcha,
        captchaKey: dialogCaptchaKey.value
      })
      ElMessage.success('短信验证码已发送')
      captchaDialogVisible.value = false
      
      // 开始倒计时
      countdown.value = 60
      countdownTimer = setInterval(() => {
        countdown.value--
        if (countdown.value <= 0) {
          clearInterval(countdownTimer)
          countdownTimer = null
        }
      }, 1000)
    } catch (error) {
      ElMessage.error(error.response?.data?.message || error.message || '验证码发送失败，请检查网络后重试')
      await refreshDialogCaptcha()
    } finally {
      sendingSms.value = false
      captchaForm.captcha = ''
    }
  })
}

const handleSubmit = async () => {
  if (!passwordFormRef.value) return
  
  await passwordFormRef.value.validate(async (valid) => {
    if (valid) {
      try {
        const data = {
          newPassword: passwordForm.value.newPassword,
          verifyType: hasPhone.value ? 'sms' : 'password'
        }
        
        if (hasPhone.value) {
          data.smsCode = passwordForm.value.smsCode
        } else {
          data.oldPassword = passwordForm.value.oldPassword
          data.captcha = passwordForm.value.captcha
          data.captchaKey = captchaKey.value
        }
        
        await changePassword(data)
        ElMessage.success('密码修改成功，请重新登录后继续操作')
        handleReset()

        // 修改密码成功后：强制重新登录
        sessionStorage.removeItem('token')
        window.location.href = '/login'
      } catch (error) {
        console.error('修改密码失败:', error)
        ElMessage.error(error.response?.data?.message || '密码修改失败，请检查输入信息或稍后重试')
      }
    }
  })
}

const handleReset = () => {
  if (passwordFormRef.value) {
    passwordFormRef.value.resetFields()
  }
}

// 页面加载时，加载手机号状态
onMounted(() => {
  loadPhoneStatus()
  refreshCaptcha()
})

// 清理定时器
onUnmounted(() => {
  if (countdownTimer) {
    clearInterval(countdownTimer)
  }
})
</script>

<style scoped>
.password-page {
  padding: 20px;
}

.sms-code-wrapper {
  display: flex;
  align-items: center;
  width: 100%;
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
}

.captcha-image:hover {
  border-color: #409eff;
}

.captcha-image img {
  width: 100%;
  height: 100%;
  display: block;
}

.captcha-image span {
  font-size: 12px;
  color: #909399;
}
</style>
