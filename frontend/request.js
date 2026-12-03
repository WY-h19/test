/**
 * axios 封装（参考件，与教学源码一致）
 *
 * 前端在认证里承担三个职责：
 *   1. 请求前：把令牌塞进请求头
 *   2. 响应后：统一识别 401，清理并跳登录页
 *   3. 路由层：进页面前检查有没有令牌
 *
 * 本项目自带的页面在 src/main/resources/static/index.html，
 * 用原生 fetch 实现了同样的逻辑，无需打包构建；这个文件供接入 Vue 时参考。
 */

// 浏览器环境直接用 fetch 即可；若接入 axios，可按下面的思路封装：
// const request = axios.create({ baseURL: '', timeout: 20000 })
//
// request.interceptors.request.use((config) => {
//   const isUserApi = (config.url || '').startsWith('/user')
//   const token = isUserApi
//     ? localStorage.getItem('user_token')
//     : localStorage.getItem('admin_token')
//   if (token) {
//     config.headers.token = token
//   }
//   return config
// })
//
// request.interceptors.response.use((response) => {
//   const res = response.data
//   if (res.code === 1) return res
//   if (res.code === 401) {
//     localStorage.removeItem('admin_token')
//     localStorage.removeItem('user_token')
//     return Promise.reject(new Error('登录已失效'))
//   }
//   return Promise.reject(new Error(res.msg || '操作失败'))
// })
//
// export default request
