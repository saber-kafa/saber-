<template>
  <div class="login-page" @keyup.enter="submit">
    <div class="login-brand">
      <h1>学生公寓寝室分配管理系统</h1>
      <p>Student Apartment &amp; Dormitory Allocation System</p>
    </div>

    <div class="login-box">
      <h2>账号登录</h2>
      <p class="sub">请使用系统分配的账号登录</p>

      <el-form ref="formRef" :model="form" :rules="rules" size="large">
        <el-form-item prop="username">
          <el-input v-model="form.username" placeholder="请输入账号" clearable :prefix-icon="User" />
        </el-form-item>
        <el-form-item prop="password">
          <el-input
            v-model="form.password"
            type="password"
            show-password
            placeholder="请输入密码"
            :prefix-icon="Lock"
          />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" style="width: 100%" :loading="loading" @click="submit">
            登 录
          </el-button>
        </el-form-item>
      </el-form>

      <div class="tips">
        <div class="tips-title">演示账号</div>
        <div class="tips-row"><span>管理员</span><code>admin / admin123</code></div>
        <div class="tips-row"><span>公寓管理</span><code>dorm / dorm123</code></div>
        <div class="tips-row"><span>负责教师</span><code>teacher / teacher123</code></div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { User, Lock } from '@element-plus/icons-vue'
import { useUserStore } from '@/stores/user'

const router = useRouter()
const route = useRoute()
const userStore = useUserStore()

const formRef = ref(null)
const loading = ref(false)
const form = reactive({ username: '', password: '' })

const rules = {
  username: [{ required: true, message: '请输入账号', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }]
}

async function submit() {
  if (!formRef.value) return
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return
  loading.value = true
  try {
    await userStore.login({ username: form.username.trim(), password: form.password })
    ElMessage.success('登录成功')
    const redirect = route.query.redirect
    router.push(typeof redirect === 'string' && redirect ? redirect : '/dashboard')
  } catch (e) {
    // 错误提示已由 axios 拦截器统一处理
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.login-page {
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 80px;
  padding: 40px;
  background: linear-gradient(135deg, #1f3a5f 0%, #2c5364 50%, #203a43 100%);
  flex-wrap: wrap;
}

.login-brand {
  color: #fff;
  max-width: 520px;
}

.login-brand h1 {
  font-size: 34px;
  margin: 0 0 12px;
  letter-spacing: 2px;
}

.login-brand p {
  color: rgba(255, 255, 255, 0.65);
  margin: 0;
  letter-spacing: 1px;
}

.login-box {
  width: 380px;
  background: #fff;
  border-radius: 14px;
  padding: 34px 32px 28px;
  box-shadow: 0 18px 48px rgba(0, 0, 0, 0.3);
}

.login-box h2 {
  margin: 0 0 6px;
  font-size: 22px;
}

.login-box .sub {
  margin: 0 0 22px;
  color: #909399;
  font-size: 13px;
}

.tips {
  margin-top: 18px;
  background: #f7f9fc;
  border: 1px dashed #dcdfe6;
  border-radius: 8px;
  padding: 12px 14px;
  font-size: 12px;
  color: #606266;
}

.tips-title {
  font-weight: 600;
  margin-bottom: 6px;
  color: #303133;
}

.tips-row {
  display: flex;
  justify-content: space-between;
  line-height: 1.9;
}

.tips-row code {
  color: #409eff;
  font-family: Consolas, Monaco, monospace;
}
</style>
