import { createRouter, createWebHistory } from 'vue-router'

const routes = [
  {
    path: '/login',
    name: 'Login',
    component: () => import('@/views/Login.vue')
  },
  {
    path: '/',
    component: () => import('@/views/Layout.vue'),
    redirect: '/dashboard',
    children: [
      {
        path: 'dashboard',
        name: 'Dashboard',
        component: () => import('@/views/Dashboard.vue'),
        meta: { title: '驾驶舱' }
      },
      {
        path: 'users',
        name: 'Users',
        component: () => import('@/views/Users.vue'),
        meta: { title: '用户管理' }
      },
      {
        path: 'admins',
        name: 'Admins',
        component: () => import('@/views/Admins.vue'),
        meta: { title: '管理员管理', requireAdvancedAdmin: true }
      },
      {
        path: 'api-configs',
        name: 'ApiConfigs',
        component: () => import('@/views/ApiConfigs.vue'),
        meta: { title: 'API密钥管理', requireAdvancedAdmin: true }
      },
      {
        path: 'announcements',
        name: 'Announcements',
        component: () => import('@/views/Announcements.vue'),
        meta: { title: '公告管理' }
      },
      {
        path: 'backup',
        name: 'Backup',
        component: () => import('@/views/Backup.vue'),
        meta: { title: '数据备份', requireAdvancedAdmin: true }
      },
      {
        path: 'logs',
        name: 'Logs',
        component: () => import('@/views/Logs.vue'),
        meta: { title: '操作日志', requireAdvancedAdmin: true }
      },
      {
        path: 'password',
        name: 'Password',
        component: () => import('@/views/Password.vue'),
        meta: { title: '修改密码' }
      },
      {
        path: 'phone',
        name: 'Phone',
        component: () => import('@/views/Phone.vue'),
        meta: { title: '绑定手机号' }
      }
    ]
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

// 路由守卫
// 需求：关闭浏览器/标签页后再打开才需要重新登录；刷新页面不需要重新登录。
// 实现方式：把登录态从 localStorage 改为 sessionStorage（刷新不丢、关闭标签页/浏览器会清空）。
router.beforeEach((to, from, next) => {
  const role = sessionStorage.getItem('role')

  // 进入登录页：不做拦截
  if (to.path === '/login') {
    next()
    return
  }

  // 按 token 控制
  const token = sessionStorage.getItem('token')
  if (!token) {
    next('/login')
    return
  }

  // 检查是否需要高级管理员权限（2级/3级）
  if (to.meta.requireAdvancedAdmin && role !== 'advanced_admin' && role !== 'root_admin') {
    next('/dashboard')
    return
  }

  next()
})

export default router
