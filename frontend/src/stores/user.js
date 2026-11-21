import { defineStore } from 'pinia'
import { login as loginApi, getMe } from '@/api/auth'
import { TOKEN_KEY, USER_KEY, ROLE_KEY, clearLogin } from '@/api/request'

function readUser() {
  try {
    return JSON.parse(localStorage.getItem(USER_KEY) || 'null')
  } catch (e) {
    return null
  }
}

export const useUserStore = defineStore('user', {
  state: () => ({
    token: localStorage.getItem(TOKEN_KEY) || '',
    user: readUser()
  }),
  getters: {
    isAdmin: (state) => state.user?.role === 'ADMIN',
    roleName: (state) => (state.user?.role === 'ADMIN' ? '管理员' : '负责教师'),
    displayName: (state) => state.user?.realName || state.user?.username || ''
  },
  actions: {
    async login(form) {
      const data = await loginApi(form)
      this.token = data.token
      this.user = data.user
      localStorage.setItem(TOKEN_KEY, data.token)
      localStorage.setItem(USER_KEY, JSON.stringify(data.user))
      localStorage.setItem(ROLE_KEY, data.user.role)
      return data
    },
    async fetchMe() {
      const data = await getMe()
      this.user = data
      localStorage.setItem(USER_KEY, JSON.stringify(data))
      localStorage.setItem(ROLE_KEY, data.role)
      return data
    },
    logout() {
      this.token = ''
      this.user = null
      clearLogin()
    }
  }
})
