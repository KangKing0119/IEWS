<template>
  <div class="users-page">
    <el-card>
      <template #header>
        <div class="card-header">
          <span>用户列表</span>
          <el-input
            v-model="searchKeyword"
            placeholder="搜索用户 OpenID 或邮箱"
            style="width: 200px"
            clearable
            @clear="handleSearch"
          >
            <template #append>
              <el-button icon="Search" @click="handleSearch" />
            </template>
          </el-input>
        </div>
      </template>
      
      <el-table :data="userList" v-loading="loading" stripe>
        <el-table-column type="index" label="序号" width="60" />
        <el-table-column prop="openid" label="OpenID">
          <template #default="{ row }">
            <span class="ellipsis-cell" :title="row.openid">{{ row.openid }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="email" label="邮箱">
          <template #default="{ row }">
            <span class="ellipsis-cell" :title="row.email">{{ row.email }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="itemCount" label="物品数量" width="100" />
        <el-table-column label="状态" width="90">
          <template #default="{ row }">
            <el-tag :type="row.isBanned ? 'danger' : 'success'">
              {{ row.isBanned ? '封禁' : '正常' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="注册时间" width="180">
          <template #default="{ row }">
            {{ formatDate(row.createTime) }}
          </template>
        </el-table-column>
        <el-table-column label="最后登录" width="180">
          <template #default="{ row }">
            {{ formatDate(row.lastLoginTime) }}
          </template>
        </el-table-column>

        <el-table-column label="操作" width="200" fixed="right">
          <template #default="{ row }">
            <template v-if="canManageUsers">
              <el-button
                v-if="!row.isBanned"
                type="warning"
                size="small"
                @click="handleBan(row.id)"
              >
                封禁
              </el-button>
              <el-button
                v-else
                type="success"
                size="small"
                @click="handleUnban(row.id)"
              >
                解封
              </el-button>
              <el-popconfirm
                title="确定要删除该用户吗？"
                confirm-button-text="确定"
                cancel-button-text="取消"
                @confirm="handleDelete(row.id)"
              >
                <template #reference>
                  <el-button type="danger" size="small">删除</el-button>
                </template>
              </el-popconfirm>
            </template>
            <el-tag v-else type="info">无权限</el-tag>
          </template>
        </el-table-column>
      </el-table>
      
      <el-pagination
        v-model:current-page="currentPage"
        v-model:page-size="pageSize"
        :total="total"
        layout="total, prev, pager, next, sizes"
        :page-sizes="[10, 20, 50, 100]"
        @current-change="loadData"
        @size-change="loadData"
        style="margin-top: 20px"
      />
    </el-card>
  </div>
</template>

<script setup>
import { ref, onMounted, computed } from 'vue'
import { ElMessageBox, ElMessage } from 'element-plus'
import { getUserList, searchUsers, banUser, unbanUser, deleteUser } from '@/api/user'
import { useUserStore } from '@/store/user'

const loading = ref(false)
const userList = ref([])
const currentPage = ref(1)
const pageSize = ref(10)
const total = ref(0)
const searchKeyword = ref('')

const userStore = useUserStore()
const canManageUsers = computed(() => userStore.isAdvancedAdmin)

const loadData = async () => {
  loading.value = true
  try {
    const res = searchKeyword.value
      ? await searchUsers(searchKeyword.value, currentPage.value - 1, pageSize.value)
      : await getUserList(currentPage.value - 1, pageSize.value)
    
    userList.value = res.data.content
    total.value = res.data.totalElements
  } catch (error) {
    console.error('加载数据失败:', error)
  } finally {
    loading.value = false
  }
}

const handleSearch = () => {
  currentPage.value = 1
  loadData()
}

const handleBan = async (id) => {
  try {
    await ElMessageBox.confirm('确定要封禁该用户吗？', '提示', {
      type: 'warning'
    })
    await banUser(id)
    ElMessage.success('封禁成功')
    loadData()
  } catch (error) {
    if (error !== 'cancel') {
      console.error('封禁失败:', error)
    }
  }
}

const handleUnban = async (id) => {
  try {
    await unbanUser(id)
    ElMessage.success('解封成功')
    loadData()
  } catch (error) {
    console.error('解封失败:', error)
  }
}

const handleDelete = async (id) => {
  try {
    await deleteUser(id)
    ElMessage.success('删除成功')
    loadData()
  } catch (error) {
    console.error('删除失败:', error)
  }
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
.users-page {
  padding: 10px;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}
</style>
