<template>
  <el-container class="layout">
    <el-aside width="220px" class="aside">
      <div class="logo">
        <el-icon :size="22"><OfficeBuilding /></el-icon>
        <span>学生公寓管理</span>
      </div>
      <el-menu
        :default-active="route.path"
        router
        class="menu"
        background-color="#1f2d3d"
        text-color="#c0c4cc"
        active-text-color="#ffd04b"
      >
        <el-menu-item v-for="item in menus" :key="item.path" :index="item.path">
          <el-icon><component :is="item.icon" /></el-icon>
          <span>{{ item.title }}</span>
        </el-menu-item>
      </el-menu>
      <div class="aside-footer">v1.0.0 · MySQL 8.0</div>
    </el-aside>

    <el-container>
      <el-header class="header">
        <div class="header-left">
          <el-icon><Menu /></el-icon>
          <span>{{ route.meta.title || '首页' }}</span>
        </div>
        <div class="header-right">
          <el-tag :type="isAdmin ? 'danger' : 'success'" effect="dark" size="small">
            {{ roleName }}
          </el-tag>
          <span class="username">{{ displayName }}</span>
          <el-button link type="danger" @click="handleLogout">
            <el-icon><SwitchButton /></el-icon>
            <span style="margin-left: 4px">退出登录</span>
          </el-button>
        </div>
      </el-header>

      <el-main class="main">
        <router-view />
      </el-main>
    </el-container>
  </el-container>
</template>

<script setup>
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { useUserStore } from '@/stores/user'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

const isAdmin = computed(() => userStore.isAdmin)
const roleName = computed(() => userStore.roleName)
const displayName = computed(() => userStore.displayName)

const allMenus = [
  { path: '/dashboard', title: '统计看板', icon: 'Odometer' },
  { path: '/students', title: '学生管理', icon: 'User' },
  { path: '/apartments', title: '公寓楼管理', icon: 'OfficeBuilding', adminOnly: true },
  { path: '/rooms', title: '寝室管理', icon: 'House' },
  { path: '/allocations', title: '寝室分配', icon: 'Switch' },
  { path: '/logs', title: '操作日志', icon: 'Document', adminOnly: true }
]

const menus = computed(() => allMenus.filter((m) => !m.adminOnly || isAdmin.value))

async function handleLogout() {
  try {
    await ElMessageBox.confirm('确定要退出登录吗？', '提示', {
      confirmButtonText: '退出',
      cancelButtonText: '取消',
      type: 'warning'
    })
  } catch (e) {
    return
  }
  userStore.logout()
  ElMessage.success('已退出登录')
  router.push('/login')
}
</script>

<style scoped>
.layout {
  height: 100vh;
}

.aside {
  background: #1f2d3d;
  display: flex;
  flex-direction: column;
}

.logo {
  height: 60px;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  color: #fff;
  font-size: 16px;
  font-weight: 600;
  letter-spacing: 1px;
  border-bottom: 1px solid rgba(255, 255, 255, 0.08);
}

.menu {
  border-right: none;
  flex: 1;
  overflow-y: auto;
}

.aside-footer {
  height: 34px;
  line-height: 34px;
  text-align: center;
  color: #6b7a8d;
  font-size: 12px;
  border-top: 1px solid rgba(255, 255, 255, 0.06);
}

.header {
  height: 60px;
  background: #fff;
  display: flex;
  align-items: center;
  justify-content: space-between;
  box-shadow: 0 1px 4px rgba(0, 21, 41, 0.08);
  z-index: 10;
}

.header-left {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 16px;
  font-weight: 600;
  color: #303133;
}

.header-right {
  display: flex;
  align-items: center;
  gap: 12px;
}

.username {
  font-size: 14px;
  color: #606266;
}

.main {
  background: #f0f2f5;
  padding: 16px;
  overflow-y: auto;
}
</style>
