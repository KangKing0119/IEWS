<template>
  <div class="phone-page">
    <el-card style="max-width: 600px; margin: 0 auto">
      <template #header>
        <span>{{ hasPhone ? '修改手机号' : '绑定手机号' }}</span>
      </template>

      <el-alert
        v-if="phoneInfoLoaded"
        :title="hasPhone ? `当前已绑定手机号：${maskedPhone}` : '当前未绑定手机号，请先绑定'"
        type="info"
        show-icon
        :closable="false"
        style="margin-bottom: 20px"
      />

      <!-- 绑定手机号流程 -->
      <template v-if="!hasPhone">
        <el-form :model="bindForm" :rules="bindRules" ref="bindFormRef" label-width="100px">
          <el-form-item label="新手机号" prop="newPhone">
            <el-input v-model="bindForm.newPhone" placeholder="请输入新手机号" />
          </el-form-item>

          <el-form-item label="验证码" prop="newPhoneCode">
            <div class="sms-code-wrapper">
              <el-input v-model="bindForm.newPhoneCode" placeholder="请输入短信验证码（新手机号）" style="flex: 1; margin-right: 10px" />
              <el-button
                :disabled="!canSendBindSms || bindCountdown > 0"
                :loading="bindSendingSms"
                @click="handleSendBindSms"
              >
                {{ bindCountdown > 0 ? `${bindCountdown}秒后重试` : '发送验证码' }}
              </el-button>
            </div>
          </el-form-item>

          <el-form-item>
            <el-button type="primary" :loading="bindSubmitting" @click="handleBindSubmit">提交</el-button>
            <el-button @click="handleBindReset">重置</el-button>
          </el-form-item>
        </el-form>
      </template>

      <!-- 修改手机号流程 -->
      <template v-else>
        <!-- 步骤1：验证旧手机号 -->
        <el-form v-if="changeStep === 0" :model="changeForm" :rules="changeStep1Rules" ref="changeStep1FormRef" label-width="100px">
          <el-form-item label="验证码" prop="oldPhoneCode">
            <div class="sms-code-wrapper">
              <el-input v-model="changeForm.oldPhoneCode" placeholder="请输入旧手机号短信验证码" style="flex: 1; margin-right: 10px" />
              <el-button
                :disabled="!canSendOldSms || oldCountdown > 0"
                :loading="oldSendingSms"
                @click="handleSendOldSms"
              >
                {{ oldCountdown > 0 ? `${oldCountdown}秒后重试` : '发送验证码' }}
              </el-button>
            </div>
          </el-form-item>

          <el-form-item>
            <el-button type="primary" :loading="oldVerifying" @click="handleVerifyOldPhone">下一步</el-button>
            <el-button @click="handleChangeReset">重置</el-button>
          </el-form-item>
        </el-form>

        <!-- 步骤2：验证新手机号 -->
        <el-form v-if="changeStep === 1" :model="changeForm" :rules="changeStep2Rules" ref="changeStep2FormRef" label-width="100px">
          <el-form-item label="新手机号" prop="newPhone">
            <el-input v-model="changeForm.newPhone" placeholder="请输入新手机号" />
          </el-form-item>

          <el-form-item label="验证码" prop="newPhoneCode">
            <div class="sms-code-wrapper">
              <el-input v-model="changeForm.newPhoneCode" placeholder="请输入短信验证码（新手机号）" style="flex: 1; margin-right: 10px" />
              <el-button
                :disabled="!canSendNewSms || newCountdown > 0"
                :loading="newSendingSms"
                @click="handleSendNewSms"
              >
                {{ newCountdown > 0 ? `${newCountdown}秒后重试` : '发送验证码' }}
              </el-button>
            </div>
          </el-form-item>

          <el-form-item>
            <el-button type="primary" :loading="changeSubmitting" @click="handleChangeSubmit">提交</el-button>
            <el-button @click="handleChangeReset">重置</el-button>
            <el-button @click="changeStep = 0">上一步</el-button>
          </el-form-item>
        </el-form>
      </template>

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
import { ElMessage } from 'element-plus'
import { useRouter } from 'vue-router'
import { useUserStore } from '@/store/user'
import { getCaptcha, getMyPhone, sendOldPhoneCode, sendNewPhoneCode, changePhone } from '@/api/admin'

const phoneInfoLoaded = ref(false)
const hasPhone = ref(false)
const currentPhone = ref('')

// 绑定手机号相关
const bindStep = ref(0)
const bindFormRef = ref(null)
const bindSubmitting = ref(false)
const bindForm = reactive({
  newPhone: '',
  newPhoneCode: ''
})
const bindSendingSms = ref(false)
const bindCountdown = ref(0)
let bindCountdownTimer = null

// 修改手机号相关
const changeStep = ref(0)
const changeStep1FormRef = ref(null)
const changeStep2FormRef = ref(null)
const changeSubmitting = ref(false)
const oldVerifying = ref(false)
const changeForm = reactive({
  oldPhoneCode: '',
  newPhone: '',
  newPhoneCode: ''
})
const oldSendingSms = ref(false)
const newSendingSms = ref(false)
const oldCountdown = ref(0)
const newCountdown = ref(0)
let oldCountdownTimer = null
let newCountdownTimer = null

// 图形验证码弹窗相关
const captchaDialogVisible = ref(false)
const captchaFormRef = ref(null)
const captchaForm = reactive({
  captcha: ''
})
const dialogCaptchaImage = ref('')
const dialogCaptchaKey = ref('')
const pendingSmsAction = ref(null) // 'bind', 'old', 'new'

const maskedPhone = computed(() => {
  if (!currentPhone.value) return ''
  return currentPhone.value.replace(/(\d{3})\d{4}(\d{4})/, '$1****$2')
})

const canSendBindSms = computed(() => {
  const phoneReg = /^1[3-9]\d{9}$/
  return phoneReg.test(bindForm.newPhone.trim())
})

const canSendOldSms = computed(() => {
  return true // 旧手机号验证码发送不需要额外条件
})

const canSendNewSms = computed(() => {
  const phoneReg = /^1[3-9]\d{9}$/
  return phoneReg.test(changeForm.newPhone.trim())
})

const bindRules = {
  newPhone: [
    {
      required: true,
      trigger: 'blur',
      validator: (rule, value, callback) => {
        const v = (value || '').trim()
        if (!v) return callback(new Error('请输入新手机号'))
        const phoneReg = /^1[3-9]\d{9}$/
        if (!phoneReg.test(v)) return callback(new Error('手机号格式不正确'))
        callback()
      }
    }
  ],
  newPhoneCode: [{ required: true, message: '请输入短信验证码', trigger: 'blur' }]
}

const changeStep1Rules = {
  oldPhoneCode: [{ required: true, message: '请输入旧手机号验证码', trigger: 'blur' }]
}

const changeStep2Rules = {
  newPhone: [
    {
      required: true,
      trigger: 'blur',
      validator: (rule, value, callback) => {
        const v = (value || '').trim()
        if (!v) return callback(new Error('请输入新手机号'))
        const phoneReg = /^1[3-9]\d{9}$/
        if (!phoneReg.test(v)) return callback(new Error('手机号格式不正确'))
        callback()
      }
    }
  ],
  newPhoneCode: [{ required: true, message: '请输入短信验证码', trigger: 'blur' }]
}

const captchaRules = {
  captcha: [
    { required: true, message: '请输入图形验证码', trigger: 'blur' }
  ]
}

const refreshDialogCaptcha = async () => {
  try {
    const res = await getCaptcha()
    dialogCaptchaImage.value = res.data.image
    dialogCaptchaKey.value = res.data.key
  } catch (e) {
    ElMessage.error('验证码获取失败，请检查网络连接')
  }
}

const router = useRouter()
const userStore = useUserStore()

const loadPhone = async () => {
  try {
    const res = await getMyPhone()
    currentPhone.value = res.data.phone || ''
    hasPhone.value = !!res.data.hasPhone
    phoneInfoLoaded.value = true
    
    // 更新全局状态
    userStore.updatePhoneStatus(hasPhone.value)
  } catch (e) {
    phoneInfoLoaded.value = true
  }
}

const startCountdown = (which) => {
  if (which === 'bind') {
    bindCountdown.value = 60
    bindCountdownTimer = setInterval(() => {
      bindCountdown.value--
      if (bindCountdown.value <= 0) {
        clearInterval(bindCountdownTimer)
        bindCountdownTimer = null
      }
    }, 1000)
  } else if (which === 'old') {
    oldCountdown.value = 60
    oldCountdownTimer = setInterval(() => {
      oldCountdown.value--
      if (oldCountdown.value <= 0) {
        clearInterval(oldCountdownTimer)
        oldCountdownTimer = null
      }
    }, 1000)
  } else if (which === 'new') {
    newCountdown.value = 60
    newCountdownTimer = setInterval(() => {
      newCountdown.value--
      if (newCountdown.value <= 0) {
        clearInterval(newCountdownTimer)
        newCountdownTimer = null
      }
    }, 1000)
  }
}

// 发送绑定手机号验证码
const handleSendBindSms = async () => {
  if (!bindFormRef.value) return
  
  await bindFormRef.value.validateField('newPhone', async (valid) => {
    if (!valid) return
    
    pendingSmsAction.value = 'bind'
    captchaDialogVisible.value = true
    captchaForm.captcha = ''
    await refreshDialogCaptcha()
  })
}

// 发送旧手机号验证码
const handleSendOldSms = async () => {
  pendingSmsAction.value = 'old'
  captchaDialogVisible.value = true
  captchaForm.captcha = ''
  await refreshDialogCaptcha()
}

// 发送新手机号验证码
const handleSendNewSms = async () => {
  if (!changeStep2FormRef.value) return
  
  await changeStep2FormRef.value.validateField('newPhone', async (valid) => {
    if (!valid) return
    
    pendingSmsAction.value = 'new'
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
    
    if (pendingSmsAction.value === 'bind') {
      // 发送绑定手机号验证码
      bindSendingSms.value = true
      try {
        await sendNewPhoneCode({
          phone: bindForm.newPhone,
          captcha: captchaForm.captcha,
          captchaKey: dialogCaptchaKey.value
        })
        ElMessage.success('短信验证码已发送')
        startCountdown('bind')
      } catch (e) {
        ElMessage.error(e.response?.data?.message || '验证码发送失败，请检查手机号/网络后重试')
        await refreshDialogCaptcha()
      } finally {
        bindSendingSms.value = false
        captchaForm.captcha = ''
      }
    } else if (pendingSmsAction.value === 'old') {
      // 发送旧手机号验证码
      oldSendingSms.value = true
      try {
        await sendOldPhoneCode({
          captcha: captchaForm.captcha,
          captchaKey: dialogCaptchaKey.value
        })
        ElMessage.success('旧手机号验证码已发送')
        startCountdown('old')
      } catch (e) {
        ElMessage.error(e.response?.data?.message || '验证码发送失败，请检查手机号/网络后重试')
        await refreshDialogCaptcha()
      } finally {
        oldSendingSms.value = false
        captchaForm.captcha = ''
      }
    } else if (pendingSmsAction.value === 'new') {
      // 发送新手机号验证码
      newSendingSms.value = true
      try {
        await sendNewPhoneCode({
          phone: changeForm.newPhone,
          captcha: captchaForm.captcha,
          captchaKey: dialogCaptchaKey.value
        })
        ElMessage.success('新手机号验证码已发送')
        startCountdown('new')
      } catch (e) {
        ElMessage.error(e.response?.data?.message || '验证码发送失败，请检查手机号/网络后重试')
        await refreshDialogCaptcha()
      } finally {
        newSendingSms.value = false
        captchaForm.captcha = ''
      }
    }
    
    pendingSmsAction.value = null
  })
}

// 验证旧手机号
const handleVerifyOldPhone = async () => {
  if (!changeStep1FormRef.value) return
  
  await changeStep1FormRef.value.validate(async (valid) => {
    if (!valid) return
    
    oldVerifying.value = true
    try {
      // 验证旧手机号验证码
      if (!changeForm.oldPhoneCode || changeForm.oldPhoneCode.trim().length === 0) {
        ElMessage.error('请先获取并输入旧手机号短信验证码')
        return
      }
      
      // 验证码格式检查（6位数字）
      if (!/^\d{6}$/.test(changeForm.oldPhoneCode.trim())) {
        ElMessage.error('验证码必须为6位数字，请重新输入')
        return
      }
      
      ElMessage.success('验证通过，请继续下一步')
      changeStep.value = 1
    } catch (e) {
      ElMessage.error(e.response?.data?.message || '验证失败')
    } finally {
      oldVerifying.value = false
    }
  })
}

// 提交绑定手机号
const handleBindSubmit = async () => {
  if (!bindFormRef.value) return
  
  await bindFormRef.value.validate(async (valid) => {
    if (!valid) return
    
    bindSubmitting.value = true
    try {
      await changePhone({
        oldPhoneCode: '', // 绑定不需要旧手机号验证码
        newPhone: bindForm.newPhone,
        newPhoneCode: bindForm.newPhoneCode
      })
      ElMessage.success('手机号绑定成功')
      await loadPhone()
      handleBindReset()

      // 绑定/修改手机号成功后：返回驾驶舱首页
      router.push('/dashboard')
    } catch (e) {
      ElMessage.error(e.response?.data?.message || '操作失败')
    } finally {
      bindSubmitting.value = false
    }
  })
}

// 提交修改手机号
const handleChangeSubmit = async () => {
  if (!changeStep2FormRef.value) return
  
  await changeStep2FormRef.value.validate(async (valid) => {
    if (!valid) return
    
    changeSubmitting.value = true
    try {
      await changePhone({
        oldPhoneCode: changeForm.oldPhoneCode,
        newPhone: changeForm.newPhone,
        newPhoneCode: changeForm.newPhoneCode
      })
      ElMessage.success('手机号修改成功')
      await loadPhone()
      handleChangeReset()

      // 绑定/修改手机号成功后：返回驾驶舱首页
      router.push('/dashboard')
    } catch (e) {
      ElMessage.error(e.response?.data?.message || '操作失败')
    } finally {
      changeSubmitting.value = false
    }
  })
}

const handleBindReset = () => {
  if (bindFormRef.value) {
    bindFormRef.value.resetFields()
  }
  bindStep.value = 0
}

const handleChangeReset = () => {
  if (changeStep1FormRef.value) {
    changeStep1FormRef.value.resetFields()
  }
  if (changeStep2FormRef.value) {
    changeStep2FormRef.value.resetFields()
  }
  changeStep.value = 0
  changeForm.oldPhoneCode = ''
  changeForm.newPhone = ''
  changeForm.newPhoneCode = ''
}

onMounted(async () => {
  await loadPhone()
})

onUnmounted(() => {
  if (bindCountdownTimer) clearInterval(bindCountdownTimer)
  if (oldCountdownTimer) clearInterval(oldCountdownTimer)
  if (newCountdownTimer) clearInterval(newCountdownTimer)
})
</script>

<style scoped>
.phone-page {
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
