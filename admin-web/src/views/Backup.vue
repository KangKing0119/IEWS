<template>
  <div class="backup-page">
    <el-card>
      <template #header>
        <div class="card-header">
          <span>数据备份</span>
          <el-button type="primary" icon="Download" @click="handleBackup" :loading="backupLoading">
            立即备份
          </el-button>
        </div>
      </template>
      
      <el-table :data="backupList" v-loading="loading" stripe>
        <el-table-column type="index" label="序号" width="60" />
        <el-table-column prop="backupName" label="备份文件名" show-overflow-tooltip />
        <el-table-column label="文件大小" width="120">
          <template #default="{ row }">
            {{ formatSize(row.fileSize) }}
          </template>
        </el-table-column>
        <el-table-column label="备份类型" width="100">
          <template #default="{ row }">
            <el-tag :type="row.backupType === 'manual' ? 'primary' : 'success'">
              {{ row.backupType === 'manual' ? '手动' : '自动' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="row.status === 'success' ? 'success' : 'danger'">
              {{ row.status === 'success' ? '成功' : '失败' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="备份时间" width="180">
          <template #default="{ row }">
            {{ formatDate(row.createdAt) }}
          </template>
        </el-table-column>
        <el-table-column label="操作" width="100" fixed="right">
          <template #default="{ row }">
            <el-button size="small" type="danger" @click="handleDelete(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
      
      <el-pagination
        v-model:current-page="currentPage"
        v-model:page-size="pageSize"
        :total="total"
        layout="total, prev, pager, next"
        @current-change="loadData"
        style="margin-top: 20px"
      />
    </el-card>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { getBackupList, manualBackup, deleteBackup } from '@/api/backup'
import { ElMessage, ElMessageBox } from 'element-plus'

const loading = ref(false)
const backupLoading = ref(false)
const backupList = ref([])
const currentPage = ref(1)
const pageSize = ref(10)
const total = ref(0)

const loadData = async () => {
  loading.value = true
  try {
    const res = await getBackupList(currentPage.value - 1, pageSize.value)
    if (res.code === 200) {
      backupList.value = res.data.content || []
      total.value = res.data.totalElements || 0
    } else {
      ElMessage.error(res.message || '备份列表加载失败，请稍后重试')
    }
  } catch (error) {
    console.error('加载数据失败:', error)
    ElMessage.error('备份列表加载失败，请检查网络连接后重试')
  } finally {
    loading.value = false
  }
}

const handleBackup = async () => {
  backupLoading.value = true
  try {
    const res = await manualBackup()
    if (res.code === 200) {
      ElMessage.success('备份任务已开始')
      setTimeout(() => {
        loadData()
      }, 2000)
    } else {
      ElMessage.error(res.message || '备份任务创建失败，请检查服务器状态')
    }
  } catch (error) {
    console.error('备份失败:', error)
    ElMessage.error(error.response?.data?.message || '备份请求失败，请检查网络连接或稍后重试')
  } finally {
    backupLoading.value = false
  }
}

const handleDelete = (row) => {
  ElMessageBox.confirm('确定要删除该备份吗？', '提示', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    type: 'warning'
  }).then(async () => {
    try {
      const res = await deleteBackup(row.id)
      if (res.code === 200) {
        ElMessage.success('删除成功')
        loadData()
      } else {
        ElMessage.error(res.message || '备份删除失败，请稍后重试')
      }
    } catch (error) {
      console.error('删除失败:', error)
      ElMessage.error('备份删除失败，请检查网络连接后重试')
    }
  })
}

const formatSize = (size) => {
  if (!size) return '-'
  if (size < 1024) return size + ' B'
  if (size < 1024 * 1024) return (size / 1024).toFixed(2) + ' KB'
  return (size / (1024 * 1024)).toFixed(2) + ' MB'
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
.backup-page {
  padding: 10px;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}
</style>
