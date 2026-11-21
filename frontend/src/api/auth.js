import request from './request'

/** 登录 */
export const login = (data) => request.post('/auth/login', data)

/** 当前用户信息 */
export const getMe = () => request.get('/auth/me')
