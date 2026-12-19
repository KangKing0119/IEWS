<template>
  <div class="admins-page">
    <el-card>
      <template #header>
        <div class="card-header">
          <span>管理员列表</span>
          <el-button v-if="isAdvancedAdmin" type="primary" icon="Plus" @click="handleAdd">新增管理员</el-button>
        </div>
      </template>
      
      <el-table :data="adminList" v-loading="loading" stripe>
        <el-table-column type="index" label="序号" width="60" />
        <el-table-column prop="username" label="用户名" />
        <el-table-column label="角色" width="160">
          <template #default="{ row }">
            <el-tag :type="row.role === 'root_admin' ? 'danger' : (row.role === 'advanced_admin' ? 'warning' : 'primary')">
              {{ row.role === 'root_admin' ? 'Root管理员(3级)' : (row.role === 'advanced_admin' ? '高级管理员(2级)' : '普通管理员(1级)') }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="row.status === 1 ? 'success' : 'info'">
              {{ row.status === 1 ? '启用' : '禁用' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="最后登录" width="180">
          <template #default="{ row }">
            {{ formatDate(row.lastLoginTime) }}
          </template>
        </el-table-column>
        <el-table-column label="创建时间" width="180">
          <template #default="{ row }">
            {{ formatDate(row.createdAt) }}
          </template>
        </el-table-column>
        <el-table-column label="操作" width="260" fixed="right">
          <template #default="{ row }">
            <el-button
              v-if="canEditRow(row)"
              size="small"
              @click="handleEdit(row)"
            >编辑</el-button>
            <el-button
              v-if="canDeleteRow(row)"
              size="small"
              type="danger"
              @click="handleDelete(row)"
            >删除</el-button>
            <el-button
              v-if="isRootAdmin && row.role === 'normal_admin'"
              size="small"
              type="warning"
              @click="handlePromote(row)"
            >
              升级为2级
            </el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>
    
    <!-- 新增/编辑对话框 -->
    <el-dialog
      v-model="dialogVisible"
      :title="dialogTitle"
      width="500px"
    >
      <el-form :model="adminForm" :rules="rules" ref="adminFormRef" label-width="100px">
        <el-form-item label="用户名" prop="username">
          <el-input v-model="adminForm.username" placeholder="请输入用户名" />
        </el-form-item>
        
        <el-form-item label="密码" prop="password">
          <el-input
            v-model="adminForm.password"
            type="password"
            show-password
            placeholder="请输入密码"
            autocomplete="new-password"
          />
        </el-form-item>

        <el-form-item v-if="isRootAdmin" label="角色" prop="role">
          <el-select v-model="adminForm.role" placeholder="请选择角色" style="width: 100%">
            <el-option label="普通管理员(1级)" value="normal_admin" />
            <el-option label="高级管理员(2级)" value="advanced_admin" />
          </el-select>
        </el-form-item>
      </el-form>
      
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="handleSubmit">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted, computed } from 'vue'
import { getAdminList, createAdmin, updateAdmin, deleteAdmin, promoteAdmin } from '@/api/admin'
import { ElMessage, ElMessageBox } from 'element-plus'
import { useUserStore } from '@/store/user'

const loading = ref(false)
const adminList = ref([])
const dialogVisible = ref(false)
const dialogTitle = ref('新增管理员')
const adminFormRef = ref(null)
const isEdit = ref(false)
const currentId = ref(null)

const userStore = useUserStore()
const isRootAdmin = computed(() => userStore.isRootAdmin)
const isAdvancedAdmin = computed(() => userStore.isAdvancedAdmin)

const adminForm = ref({
  username: '',
  password: '',
  role: 'normal_admin'
})

// 行级权限：
// - 3级：可编辑/删除 1级、2级（列表已隐藏3级）
// - 2级：仅可编辑/删除 1级
// - 1级：不可编辑/删除任何管理员
const canManageRole = (targetRole) => {
  if (isRootAdmin.value) return targetRole === 'normal_admin' || targetRole === 'advanced_admin'
  if (isAdvancedAdmin.value) return targetRole === 'normal_admin'
  return false
}

const canEditRow = (row) => canManageRole(row.role)
const canDeleteRow = (row) => canManageRole(row.role)

const rules = {
  username: [
    { required: true, message: '请输入用户名', trigger: 'blur' }
  ],
  // 新增时必须输入密码；编辑时不要求输入
  password: [
    {
      validator: (_rule, value, callback) => {
        if (!isEdit.value && !value) return callback(new Error('请输入密码'))
        return callback()
      },
      trigger: 'blur'
    }
  ],
  role: [
    {
      validator: (_rule, value, callback) => {
        // 只有3级管理员可编辑等级；2级/1级不展示该字段，但这里再做兜底
        if (!isRootAdmin.value) return callback()
        if (!value) return callback(new Error('请选择角色'))
        if (value === 'root_admin') return callback(new Error('不可设置为3级'))
        return callback()
      },
      trigger: 'change'
    }
  ]
}

const loadData = async () => {
  loading.value = true
  try {
    const res = await getAdminList()
    // 过滤掉 root_admin（3级管理员）
    // 同时根据当前登录等级限制可见范围：
    // - 3级：可见1/2级
    // - 2级：仅可见1级
    // - 1级：可见但无操作权限（这里仍仅展示1级/2级，便于查看）
    const list = res.data.filter(admin => admin.role !== 'root_admin')

    if (isAdvancedAdmin.value && !isRootAdmin.value) {
      adminList.value = list.filter(admin => admin.role === 'normal_admin')
    } else {
      adminList.value = list
    }
  } catch (error) {
    console.error('加载数据失败:', error)
  } finally {
    loading.value = false
  }
}

const handleAdd = () => {
  isEdit.value = false
  dialogTitle.value = '新增管理员'
  adminForm.value = {
    username: '',
    password: '',
    // 2级只能创建1级；3级可创建1/2级
    role: isRootAdmin.value ? 'normal_admin' : 'normal_admin'
  }
  dialogVisible.value = true
}

const handleEdit = (row) => {
  // 前端兜底：无权限不允许打开编辑
  if (!canEditRow(row)) return

  isEdit.value = true
  currentId.value = row.id
  dialogTitle.value = '编辑管理员'
  adminForm.value = {
    username: row.username,
    password: '',
    // 2级管理员无编辑等级权限：提交时保持原角色；3级可编辑为1/2级
    role: row.role
  }
  dialogVisible.value = true
}

const handleSubmit = async () => {
  if (!adminFormRef.value) return
  
  await adminFormRef.value.validate(async (valid) => {
    if (valid) {
      try {
        if (isEdit.value) {
          // 2级管理员无编辑等级权限：提交时保持为原角色
          const payload = { ...adminForm.value }
          if (isAdvancedAdmin.value && !isRootAdmin.value) {
            const current = adminList.value.find(a => a.id === currentId.value)
            if (current) payload.role = current.role
          }
          await updateAdmin(currentId.value, payload)
          ElMessage.success('更新成功')
        } else {
          // 2级管理员只能创建1级，前端兜底强制
          const payload = { ...adminForm.value }
          if (isAdvancedAdmin.value && !isRootAdmin.value) {
            payload.role = 'normal_admin'
          }
          await createAdmin(payload)
          ElMessage.success('创建成功')
        }
        dialogVisible.value = false
        loadData()
      } catch (error) {
        console.error('操作失败:', error)
      }
    }
  })
}

const handleDelete = (row) => {
  // 前端兜底：无权限不允许删除
  if (!canDeleteRow(row)) return

  ElMessageBox.confirm('确定要删除该管理员吗？', '提示', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    type: 'warning'
  }).then(async () => {
    try {
      await deleteAdmin(row.id)
      ElMessage.success('删除成功')
      loadData()
    } catch (error) {
      console.error('删除失败:', error)
    }
  })
}

const handlePromote = (row) => {
  ElMessageBox.confirm(`确定将管理员【${row.username}】升级为2级高级管理员吗？`, '提示', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    type: 'warning'
  }).then(async () => {
    try {
      await promoteAdmin({ adminId: row.id })
      ElMessage.success('升级成功')
      loadData()
    } catch (error) {
      ElMessage.error(error.response?.data?.message || '升级失败')
    }
  })
}

const formatDate = (date) => {
  if (!date) return '-'
  return new Date(date).toLocaleString('zh-CN')
}

onMounted(() => {
  loadData()
})
</script>

<style scoped>
.admins-page {
  padding: 10px;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}
</style>
