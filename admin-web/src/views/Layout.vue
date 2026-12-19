<template>
  <el-container class="layout-container">
    <el-aside width="200px" class="sidebar">
      <div class="logo" title="IEWS管理后台">
        <img class="logo-img" src="/assets/logo.png" alt="logo" />
        <span class="logo-text">IEWS管理后台</span>
      </div>

      <el-menu
        :default-active="activeMenu"
        router
        background-color="#304156"
        text-color="#fff"
        active-text-color="#409EFF"
      >
        <el-menu-item index="/dashboard">
          <el-icon><DataAnalysis /></el-icon>
          <span>驾驶舱</span>
        </el-menu-item>

        <el-menu-item index="/users">
          <el-icon><User /></el-icon>
          <span>用户管理</span>
        </el-menu-item>

        <el-menu-item index="/announcements">
          <el-icon><Bell /></el-icon>
          <span>公告管理</span>
        </el-menu-item>

        <template v-if="isAdvancedAdmin">
          <el-menu-item index="/admins">
            <el-icon><UserFilled /></el-icon>
            <span>管理员管理</span>
          </el-menu-item>

          <el-menu-item index="/api-configs">
            <el-icon><Key /></el-icon>
            <span>API密钥管理</span>
          </el-menu-item>

          <el-menu-item index="/backup">
            <el-icon><FolderOpened /></el-icon>
            <span>数据备份</span>
          </el-menu-item>

          <el-menu-item index="/logs">
            <el-icon><Document /></el-icon>
            <span>操作日志</span>
          </el-menu-item>
        </template>
      </el-menu>

      <!-- 左下角当前时间 -->
      <div class="sidebar-time">{{ nowText }}</div>
    </el-aside>

    <el-container>
      <el-header class="header">
        <div class="header-left">
          <h3>{{ pageTitle }}</h3>
        </div>

        <div class="header-right">
          <el-dropdown @command="handleCommand">
            <span class="user-info">
              <el-icon><User /></el-icon>
              {{ username }}
              <el-icon class="el-icon--right"><arrow-down /></el-icon>
            </span>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="password">修改密码</el-dropdown-item>
                <el-dropdown-item command="phone">{{ phoneMenuText }}</el-dropdown-item>
                <el-dropdown-item command="logout">退出登录</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </el-header>

      <el-main class="main-content">
        <router-view />
      </el-main>
    </el-container>
  </el-container>
</template>

<script setup>
import { computed, onMounted, onBeforeUnmount, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useUserStore } from '@/store/user'
import { ElMessageBox } from 'element-plus'
import { Bell } from '@element-plus/icons-vue'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

const activeMenu = computed(() => route.path)
const pageTitle = computed(() => {
  if (route.path === '/phone') {
    return userStore.hasPhone ? '修改手机号' : '绑定手机号'
  }
  return route.meta.title || '首页'
})
const username = computed(() => userStore.username)
const isAdvancedAdmin = computed(() => userStore.isAdvancedAdmin)

const phoneMenuText = computed(() => {
  return userStore.hasPhone ? '修改手机号' : '绑定手机号'
})

// 左侧导航栏左下角：当前时间（年月日 时:分:秒）
const nowText = ref('')
let clockTimer = null

const pad2 = (n) => String(n).padStart(2, '0')
const updateNow = () => {
  const d = new Date()
  const y = d.getFullYear()
  const m = pad2(d.getMonth() + 1)
  const day = pad2(d.getDate())
  const hh = pad2(d.getHours())
  const mm = pad2(d.getMinutes())
  const ss = pad2(d.getSeconds())
  nowText.value = `${y}-${m}-${day} ${hh}:${mm}:${ss}`
}

const handleCommand = (command) => {
  if (command === 'password') {
    router.push('/password')
  } else if (command === 'phone') {
    router.push('/phone')
  } else if (command === 'logout') {
    ElMessageBox.confirm('确定要退出登录吗？', '提示', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    }).then(() => {
      userStore.logout()
    })
  }
}

onMounted(() => {
  // 页面初始化时加载手机号状态（用于右上角菜单展示）
  userStore.loadPhoneStatus()

  // 启动侧边栏时钟
  updateNow()
  clockTimer = setInterval(updateNow, 1000)
})

onBeforeUnmount(() => {
  if (clockTimer) clearInterval(clockTimer)
  clockTimer = null
})
</script>

<style scoped>
.layout-container {
  height: 100vh;
}

.sidebar {
  background: linear-gradient(180deg, #2b3a4c 0%, #263445 100%);
  overflow-x: hidden;
  display: flex;
  flex-direction: column;
  border-right: 1px solid rgba(255, 255, 255, 0.06);
}

.sidebar-time {
  margin-top: auto;
  padding: 10px 12px;
  color: rgba(255, 255, 255, 0.72);
  font-size: 12px;
  border-top: 1px solid rgba(255, 255, 255, 0.08);
  background: rgba(255, 255, 255, 0.04);
  text-align: center;
}

.logo {
  height: 60px;
  padding: 0 12px;
  display: flex;
  align-items: center;
  gap: 10px;
  background: linear-gradient(180deg, rgba(255, 255, 255, 0.06), rgba(255, 255, 255, 0.02));
  color: rgba(255, 255, 255, 0.92);
}

.logo-img {
  height: 34px;
  width: 34px;
  flex: 0 0 34px;
  display: block;
  object-fit: contain;
  image-rendering: -webkit-optimize-contrast;
}

.logo-text {
  font-size: 16px;
  font-weight: 600;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  background: rgba(255, 255, 255, 0.78);
  backdrop-filter: saturate(180%) blur(14px);
  border-bottom: 1px solid rgba(0, 0, 0, 0.06);
  padding: 0 20px;
}

.header-left h3 {
  margin: 0;
  font-size: 18px;
  color: rgba(0, 0, 0, 0.88);
  letter-spacing: 0.2px;
}

.user-info {
  display: flex;
  align-items: center;
  gap: 6px;
  cursor: pointer;
  padding: 6px 10px;
  border-radius: 12px;
  transition: background-color 160ms ease, box-shadow 160ms ease;
}

.user-info:hover {
  background: rgba(0, 0, 0, 0.04);
}

.main-content {
  background-color: transparent;
  padding: 20px;
}
</style>
