<template>
  <div class="api-configs-container">
    <el-card>
      <template #header>
        <div class="card-header">
          <span>API密钥管理</span>
        </div>
      </template>

      <el-table :data="apiConfigs" border stripe>
        <el-table-column prop="id" label="ID" width="80" align="center" />
        <el-table-column prop="apiName" label="API名称" width="150">
          <template #default="{ row }">
            <el-tag v-if="row.apiName === 'deepseek'" type="primary">DeepSeek</el-tag>
            <el-tag v-else-if="row.apiName === 'barcode'" type="success">条码查询</el-tag>
            <el-tag v-else>{{ row.apiName }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="description" label="描述" />
        <el-table-column prop="baseUrl" label="API地址">
          <template #default="{ row }">
            <span class="ellipsis-cell" :title="row.baseUrl">{{ row.baseUrl }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="apiKey" label="API密钥">
          <template #default="{ row }">
            <span
              v-if="!row.showKey"
              class="ellipsis-cell"
              :title="maskApiKey(row.apiKey)"
            >
              {{ maskApiKey(row.apiKey) }}
            </span>
            <span
              v-else
              class="ellipsis-cell"
              :title="row.apiKey"
            >
              {{ row.apiKey }}
            </span>
            <el-button 
              link 
              type="primary" 
              @click="toggleShowKey(row)"
              style="margin-left: 10px"
            >
              <el-icon><View v-if="!row.showKey" /><Hide v-else /></el-icon>
            </el-button>
          </template>
        </el-table-column>
        <el-table-column prop="status" label="状态" width="100" align="center">
          <template #default="{ row }">
            <el-switch
              v-model="row.status"
              :active-value="1"
              :inactive-value="0"
              @change="handleStatusChange(row)"
            />
          </template>
        </el-table-column>
        <el-table-column prop="updatedAt" label="更新时间" width="180">
          <template #default="{ row }">
            {{ formatDate(row.updatedAt) }}
          </template>
        </el-table-column>
        <el-table-column label="操作" width="100" align="center" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="handleEdit(row)">编辑</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <!-- 编辑对话框 -->
    <el-dialog
      v-model="dialogVisible"
      title="编辑API配置"
      width="600px"
      :close-on-click-modal="false"
    >
      <el-form :model="form" :rules="rules" ref="formRef" label-width="100px">
        <el-form-item label="API名称">
          <el-input v-model="form.apiName" disabled />
        </el-form-item>
        <el-form-item label="描述" prop="description">
          <el-input v-model="form.description" />
        </el-form-item>
        <el-form-item label="API地址" prop="baseUrl">
          <el-input v-model="form.baseUrl" placeholder="请输入API基础URL" />
        </el-form-item>
        <el-form-item label="API密钥" prop="apiKey">
          <el-input v-model="form.apiKey" placeholder="请输入API密钥" show-password />
        </el-form-item>
      </el-form>
      <template #footer>
        <span class="dialog-footer">
          <el-button @click="dialogVisible = false">取消</el-button>
          <el-button type="primary" @click="handleSubmit" :loading="submitLoading">
            确定
          </el-button>
        </span>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { getApiConfigs, updateApiConfig, toggleApiConfigStatus } from '@/api/apiConfig'

const apiConfigs = ref([])
const dialogVisible = ref(false)
const submitLoading = ref(false)
const formRef = ref(null)

const form = ref({
  id: null,
  apiName: '',
  apiKey: '',
  baseUrl: '',
  description: ''
})

const rules = {
  apiKey: [
    { required: true, message: 'API密钥不能为空', trigger: 'blur' }
  ],
  baseUrl: [
    { required: true, message: 'API地址不能为空', trigger: 'blur' }
  ]
}

// 获取API配置列表
const fetchApiConfigs = async () => {
  try {
    const res = await getApiConfigs()
    apiConfigs.value = res.data.map(item => ({
      ...item,
      showKey: false
    }))
  } catch (error) {
    console.error('获取API配置失败:', error)
  }
}

// 掩码显示API密钥
const maskApiKey = (key) => {
  if (!key || key.length <= 8) return '********'
  return key.substring(0, 8) + '********'
}

// 切换密钥显示/隐藏
const toggleShowKey = (row) => {
  row.showKey = !row.showKey
}

// 格式化日期
const formatDate = (dateStr) => {
  if (!dateStr) return '-'
  const date = new Date(dateStr)
  return date.toLocaleString('zh-CN', {
    year: 'numeric',
    month: '2-digit',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit',
    second: '2-digit',
    hour12: false
  })
}

// 编辑API配置
const handleEdit = (row) => {
  form.value = {
    id: row.id,
    apiName: row.apiName,
    apiKey: row.apiKey,
    baseUrl: row.baseUrl,
    description: row.description
  }
  dialogVisible.value = true
}

// 提交编辑
const handleSubmit = async () => {
  if (!formRef.value) return
  
  await formRef.value.validate(async (valid) => {
    if (valid) {
      submitLoading.value = true
      try {
        await updateApiConfig(form.value.id, {
          apiKey: form.value.apiKey,
          baseUrl: form.value.baseUrl,
          description: form.value.description
        })
        ElMessage.success('更新成功')
        dialogVisible.value = false
        fetchApiConfigs()
      } catch (error) {
        console.error('更新失败:', error)
      } finally {
        submitLoading.value = false
      }
    }
  })
}

// 切换状态
const handleStatusChange = async (row) => {
  try {
    await toggleApiConfigStatus(row.id)
    ElMessage.success('状态切换成功')
    fetchApiConfigs()
  } catch (error) {
    console.error('状态切换失败:', error)
    // 恢复原状态
    row.status = row.status === 1 ? 0 : 1
  }
}

onMounted(() => {
  fetchApiConfigs()
})
</script>

<style scoped>
.api-configs-container {
  padding: 20px;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.dialog-footer {
  display: flex;
  justify-content: flex-end;
  gap: 10px;
}
</style>
