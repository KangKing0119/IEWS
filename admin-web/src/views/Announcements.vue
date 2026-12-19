<template>
  <div class="announcements-page">
    <el-card>
      <template #header>
        <div class="card-header">
          <span>系统公告管理</span>
          <el-button type="primary" icon="Plus" @click="showCreateDialog">发布公告</el-button>
        </div>
      </template>

      <!-- 数据表格 -->
      <el-table :data="announcements" v-loading="loading" stripe>
        <el-table-column prop="id" label="ID" width="60" />
        <el-table-column prop="title" label="标题" show-overflow-tooltip />
        <el-table-column label="类型" width="120">
          <template #default="{ row }">
            <el-tag :type="getTypeTagType(row.type)">
              {{ row.typeDisplay }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="优先级" width="100">
          <template #default="{ row }">
            <el-tag :type="getPriorityTagType(row.priority)">
              {{ row.priorityDisplay }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="row.status ? 'success' : 'info'">
              {{ row.status ? '启用' : '禁用' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="发布时间" width="180">
          <template #default="{ row }">
            {{ formatDateTime(row.publishTime) }}
          </template>
        </el-table-column>
        <el-table-column label="过期时间" width="180">
          <template #default="{ row }">
            {{ row.expireTime ? formatDateTime(row.expireTime) : '永久' }}
          </template>
        </el-table-column>
        <el-table-column prop="createdByName" label="创建者" width="100" />
        <el-table-column label="操作" width="300" fixed="right">
          <template #default="{ row }">
            <div style="display: flex; gap: 4px; flex-wrap: nowrap;">
              <el-button size="small" @click="viewAnnouncement(row)">查看</el-button>
              <el-button size="small" @click="editAnnouncement(row)">编辑</el-button>
              <el-button size="small" :type="row.status ? 'warning' : 'success'" @click="toggleStatus(row)">
                {{ row.status ? '禁用' : '启用' }}
              </el-button>
              <el-button size="small" type="danger" @click="deleteAnnouncement(row)">删除</el-button>
            </div>
          </template>
        </el-table-column>
      </el-table>

      <!-- 分页 -->
      <el-pagination
        v-model:current-page="currentPageDisplay"
        v-model:page-size="pageSize"
        :total="total"
        layout="total, prev, pager, next, sizes"
        :page-sizes="[10, 20, 50, 100]"
        @current-change="handleCurrentChange"
        @size-change="handleSizeChange"
        style="margin-top: 20px"
      />
    </el-card>

    <!-- 创建/编辑公告对话框 -->
    <el-dialog
      v-model="showDialog"
      :title="isEditing ? '编辑公告' : '发布新公告'"
      width="700px"
    >
      <el-form :model="formData" :rules="formRules" ref="formRef" label-width="100px">
        <el-form-item label="公告标题" prop="title">
          <el-input v-model="formData.title" placeholder="请输入公告标题" maxlength="100" show-word-limit />
        </el-form-item>

        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="公告类型" prop="type">
              <el-select v-model="formData.type" placeholder="请选择公告类型" style="width: 100%">
                <el-option label="系统通知" value="SYSTEM" />
                <el-option label="维护通知" value="MAINTENANCE" />
                <el-option label="新功能" value="FEATURE" />
                <el-option label="其他" value="OTHER" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="优先级" prop="priority">
              <el-select v-model="formData.priority" placeholder="请选择优先级" style="width: 100%">
                <el-option label="普通" :value="0" />
                <el-option label="重要" :value="1" />
                <el-option label="紧急" :value="2" />
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>

        <el-form-item label="公告内容" prop="content">
          <el-input 
            v-model="formData.content" 
            type="textarea" 
            :rows="8"
            placeholder="请输入公告内容，支持换行"
            show-word-limit
          />
        </el-form-item>

        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="发布时间">
              <el-date-picker
                v-model="formData.publishTime"
                type="datetime"
                placeholder="留空则立即发布"
                style="width: 100%"
              />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="过期时间">
              <el-date-picker
                v-model="formData.expireTime"
                type="datetime"
                placeholder="留空则永久有效"
                style="width: 100%"
              />
            </el-form-item>
          </el-col>
        </el-row>

        <el-form-item label="状态">
          <el-switch v-model="formData.status" active-text="启用" inactive-text="禁用" />
        </el-form-item>
      </el-form>

      <template #footer>
        <el-button @click="closeDialog">取消</el-button>
        <el-button type="primary" @click="submitForm">{{ isEditing ? '保存' : '发布' }}</el-button>
      </template>
    </el-dialog>

    <!-- 查看公告对话框 -->
    <el-dialog
      v-model="showViewDialog"
      title="公告详情"
      width="700px"
    >
      <el-descriptions :column="2" border>
        <el-descriptions-item label="公告标题" :span="2">{{ viewData.title }}</el-descriptions-item>
        <el-descriptions-item label="公告类型">
          <el-tag :type="getTypeTagType(viewData.type)">{{ viewData.typeDisplay }}</el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="优先级">
          <el-tag :type="getPriorityTagType(viewData.priority)">{{ viewData.priorityDisplay }}</el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="状态">
          <el-tag :type="viewData.status ? 'success' : 'info'">
            {{ viewData.status ? '启用' : '禁用' }}
          </el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="创建者">{{ viewData.createdByName }}</el-descriptions-item>
        <el-descriptions-item label="发布时间" :span="2">{{ formatDateTime(viewData.publishTime) }}</el-descriptions-item>
        <el-descriptions-item label="过期时间" :span="2">
          {{ viewData.expireTime ? formatDateTime(viewData.expireTime) : '永久' }}
        </el-descriptions-item>
        <el-descriptions-item label="公告内容" :span="2">
          <div style="white-space: pre-wrap; line-height: 1.8;">{{ viewData.content }}</div>
        </el-descriptions-item>
      </el-descriptions>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { 
  getAnnouncementList, 
  createAnnouncement, 
  updateAnnouncement, 
  deleteAnnouncement as deleteAnnouncementApi,
  toggleAnnouncementStatus 
} from '@/api/announcement'
import { ElMessage, ElMessageBox } from 'element-plus'

const loading = ref(false)
const announcements = ref([])
const currentPage = ref(0)
const pageSize = ref(10)
const totalPages = ref(0)
const total = ref(0)
const showDialog = ref(false)
const showViewDialog = ref(false)
const isEditing = ref(false)
const editingId = ref(null)
const formRef = ref(null)

const formData = ref({
  title: '',
  content: '',
  type: 'SYSTEM',
  priority: 0,
  status: true,
  publishTime: null,
  expireTime: null
})

const viewData = ref({})

const formRules = {
  title: [
    { required: true, message: '请输入公告标题', trigger: 'blur' }
  ],
  content: [
    { required: true, message: '请输入公告内容', trigger: 'blur' }
  ],
  type: [
    { required: true, message: '请选择公告类型', trigger: 'change' }
  ],
  priority: [
    { required: true, message: '请选择优先级', trigger: 'change' }
  ]
}

// 将后端的 page(0-based) 转换为前端显示的 page(1-based)
const currentPageDisplay = computed({
  get: () => currentPage.value + 1,
  set: (val) => { currentPage.value = val - 1 }
})

const loadAnnouncements = async () => {
  loading.value = true
  try {
    const res = await getAnnouncementList({
      page: currentPage.value,
      size: pageSize.value
    })
    if (res.success) {
      announcements.value = res.data
      total.value = res.total
      totalPages.value = res.totalPages
    }
  } catch (error) {
    ElMessage.error('公告列表加载失败，请检查网络连接或稍后重试')
    console.error(error)
  } finally {
    loading.value = false
  }
}

const showCreateDialog = () => {
  isEditing.value = false
  resetForm()
  showDialog.value = true
}

const editAnnouncement = (item) => {
  isEditing.value = true
  editingId.value = item.id
  formData.value = {
    title: item.title,
    content: item.content,
    type: item.type,
    priority: item.priority,
    status: item.status,
    publishTime: item.publishTime ? new Date(item.publishTime) : null,
    expireTime: item.expireTime ? new Date(item.expireTime) : null
  }
  showDialog.value = true
}

const viewAnnouncement = (item) => {
  viewData.value = { ...item }
  showViewDialog.value = true
}

const submitForm = async () => {
  if (!formRef.value) return
  
  await formRef.value.validate(async (valid) => {
    if (valid) {
      try {
        const data = {
          ...formData.value,
          publishTime: formData.value.publishTime ? new Date(formData.value.publishTime).toISOString() : null,
          expireTime: formData.value.expireTime ? new Date(formData.value.expireTime).toISOString() : null
        }
        
        if (isEditing.value) {
          await updateAnnouncement(editingId.value, data)
          ElMessage.success('公告更新成功')
        } else {
          await createAnnouncement(data)
          ElMessage.success('公告发布成功')
        }
        
        closeDialog()
        loadAnnouncements()
      } catch (error) {
        ElMessage.error('操作失败：' + (error.response?.data?.message || error.message || '请稍后重试'))
        console.error(error)
      }
    }
  })
}

const toggleStatus = (item) => {
  ElMessageBox.confirm(
    `确定要${item.status ? '禁用' : '启用'}该公告吗？`,
    '提示',
    {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    }
  ).then(async () => {
    try {
      await toggleAnnouncementStatus(item.id)
      ElMessage.success('状态切换成功')
      loadAnnouncements()
    } catch (error) {
      ElMessage.error('操作失败: ' + (error.message || '未知错误'))
    }
  }).catch(() => {})
}

const deleteAnnouncement = (item) => {
  ElMessageBox.confirm(
    `确定要删除公告"${item.title}"吗？删除后无法恢复！`,
    '提示',
    {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    }
  ).then(async () => {
    try {
      await deleteAnnouncementApi(item.id)
      ElMessage.success('公告删除成功')
      loadAnnouncements()
    } catch (error) {
      ElMessage.error('公告删除失败：' + (error.response?.data?.message || error.message || '请稍后重试'))
    }
  }).catch(() => {})
}

const handleCurrentChange = () => {
  loadAnnouncements()
}

const handleSizeChange = () => {
  currentPage.value = 0
  loadAnnouncements()
}

const closeDialog = () => {
  showDialog.value = false
  resetForm()
}

const resetForm = () => {
  formData.value = {
    title: '',
    content: '',
    type: 'SYSTEM',
    priority: 0,
    status: true,
    publishTime: null,
    expireTime: null
  }
  editingId.value = null
  if (formRef.value) {
    formRef.value.clearValidate()
  }
}

const formatDateTime = (dateStr) => {
  if (!dateStr) return '-'
  const date = new Date(dateStr)
  return date.toLocaleString('zh-CN', {
    year: 'numeric',
    month: '2-digit',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit'
  })
}

const getTypeTagType = (type) => {
  const typeMap = {
    'SYSTEM': 'primary',
    'MAINTENANCE': 'warning',
    'FEATURE': 'success',
    'OTHER': 'info'
  }
  return typeMap[type] || 'info'
}

const getPriorityTagType = (priority) => {
  const priorityMap = {
    0: 'info',
    1: 'warning',
    2: 'danger'
  }
  return priorityMap[priority] || 'info'
}

onMounted(() => {
  loadAnnouncements()
})
</script>

<style scoped>
.announcements-page {
  padding: 10px;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}
</style>
