import axios from 'axios'
import { ElMessage } from 'element-plus'

/**
 * 统一 axios 实例
 * - 请求：自动携带 JWT
 * - 响应：后端统一返回 { code, message, data }，这里直接解包出 data
 * - code != 200：弹出中文提示（包括触发器 SIGNAL 抛出的中文错误）
 */
const service = axios.create({
  baseURL: '/api',
  timeout: 20000
})

const TOKEN_KEY = 'dorm_token'
const USER_KEY = 'dorm_user'
const ROLE_KEY = 'dorm_role'

function clearLogin() {
  localStorage.removeItem(TOKEN_KEY)
  localStorage.removeItem(USER_KEY)
  localStorage.removeItem(ROLE_KEY)
}

function goLogin() {
  clearLogin()
  if (window.location.pathname !== '/login') {
    window.location.href = '/login'
  }
}

service.interceptors.request.use(
  (config) => {
    const token = localStorage.getItem(TOKEN_KEY)
    if (token) {
      config.headers.Authorization = `Bearer ${token}`
    }
    return config
  },
  (error) => Promise.reject(error)
)

service.interceptors.response.use(
  (response) => {
    const res = response.data
    // 非标准响应（例如文件流）直接返回
    if (!res || typeof res.code === 'undefined') {
      return res
    }
    if (res.code === 200) {
      return res.data
    }
    if (res.code === 401) {
      ElMessage.error(res.message || '登录已过期，请重新登录')
      goLogin()
      return Promise.reject(new Error(res.message || '未登录'))
    }
    ElMessage.error(res.message || '请求失败')
    return Promise.reject(new Error(res.message || '请求失败'))
  },
  (error) => {
    const status = error.response?.status
    const message = error.response?.data?.message
    if (status === 401) {
      ElMessage.error(message || '登录已过期，请重新登录')
      goLogin()
      return Promise.reject(error)
    }
    ElMessage.error(message || error.message || '网络异常，请检查后端服务是否已启动')
    return Promise.reject(error)
  }
)

export { TOKEN_KEY, USER_KEY, ROLE_KEY, clearLogin }
export default service
