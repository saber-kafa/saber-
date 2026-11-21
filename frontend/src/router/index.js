import { createRouter, createWebHistory } from 'vue-router'
import Layout from '@/layout/index.vue'
import { TOKEN_KEY, ROLE_KEY } from '@/api/request'

const routes = [
  {
    path: '/login',
    name: 'Login',
    component: () => import('@/views/Login.vue'),
    meta: { public: true, title: '登录' }
  },
  {
    path: '/',
    component: Layout,
    redirect: '/dashboard',
    children: [
      {
        path: 'dashboard',
        name: 'Dashboard',
        component: () => import('@/views/Dashboard.vue'),
        meta: { title: '统计看板', icon: 'Odometer' }
      },
      {
        path: 'students',
        name: 'Students',
        component: () => import('@/views/Students.vue'),
        meta: { title: '学生管理', icon: 'User' }
      },
      {
        path: 'apartments',
        name: 'Apartments',
        component: () => import('@/views/Apartments.vue'),
        meta: { title: '公寓楼管理', icon: 'OfficeBuilding' }
      },
      {
        path: 'rooms',
        name: 'Rooms',
        component: () => import('@/views/Rooms.vue'),
        meta: { title: '寝室管理', icon: 'House' }
      },
      {
        path: 'allocations',
        name: 'Allocations',
        component: () => import('@/views/Allocations.vue'),
        meta: { title: '寝室分配', icon: 'Switch' }
      },
      {
        path: 'logs',
        name: 'Logs',
        component: () => import('@/views/Logs.vue'),
        meta: { title: '操作日志', icon: 'Document', roles: ['ADMIN'] }
      }
    ]
  },
  {
    path: '/:pathMatch(.*)*',
    redirect: '/dashboard'
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

// 路由守卫：未登录跳登录页；角色不匹配回首页
router.beforeEach((to, from, next) => {
  const token = localStorage.getItem(TOKEN_KEY)
  if (to.meta.public) {
    if (token && to.path === '/login') {
      next('/dashboard')
      return
    }
    next()
    return
  }
  if (!token) {
    next({ path: '/login', query: { redirect: to.fullPath } })
    return
  }
  const role = localStorage.getItem(ROLE_KEY)
  if (to.meta.roles && !to.meta.roles.includes(role)) {
    next('/dashboard')
    return
  }
  next()
})

router.afterEach((to) => {
  document.title = to.meta.title ? `${to.meta.title} - 学生公寓管理系统` : '学生公寓管理系统'
})

export default router
