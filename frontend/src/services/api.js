import axios from 'axios'

const api = axios.create({
    baseURL: import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080/api'
})

// ===== REQUEST INTERCEPTOR: gắn JWT vào header =====
api.interceptors.request.use(config => {
    const token = localStorage.getItem('token')
    if (token) config.headers.Authorization = `Bearer ${token}`
    if (!(config.data instanceof FormData)) {
        config.headers['Content-Type'] = 'application/json'
    } else {
        delete config.headers['Content-Type']
    }
    return config
})

// ===== RESPONSE INTERCEPTOR: tự refresh token khi 401 =====
let isRefreshing = false
let failedQueue  = []  // hàng đợi request bị fail khi đang refresh

function processQueue(error, token = null) {
    failedQueue.forEach(prom => error ? prom.reject(error) : prom.resolve(token))
    failedQueue = []
}

api.interceptors.response.use(
    response => response,
    async error => {
        const originalRequest = error.config
        const status  = error.response?.status
        const errBody = error.response?.data

        // 401: thử refresh token trước khi logout
        if (status === 401 && !originalRequest._retry) {
            const refreshToken = localStorage.getItem('refreshToken')

            // Không có refresh token → logout ngay
            if (!refreshToken) {
                localStorage.removeItem('token')
                localStorage.removeItem('refreshToken')
                localStorage.removeItem('user')
                window.location.href = '/login'
                return Promise.reject(error)
            }

            // Đang refresh → xếp hàng đợi
            if (isRefreshing) {
                return new Promise((resolve, reject) => {
                    failedQueue.push({ resolve, reject })
                }).then(token => {
                    originalRequest.headers.Authorization = `Bearer ${token}`
                    return api(originalRequest)
                }).catch(err => Promise.reject(err))
            }

            originalRequest._retry = true
            isRefreshing = true

            try {
                const res = await axios.post(`${import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080/api'}/auth/refresh`, {
                    refreshToken
                })
                const { token, refreshToken: newRt } = res.data
                localStorage.setItem('token', token)
                localStorage.setItem('refreshToken', newRt)

                // Request interceptor tự đọc token mới từ localStorage ở lần gọi tiếp theo
                api.defaults.headers.common['Authorization'] = `Bearer ${token}`
                processQueue(null, token)
                originalRequest.headers.Authorization = `Bearer ${token}`
                return api(originalRequest)
            } catch (refreshError) {
                processQueue(refreshError, null)
                localStorage.removeItem('token')
                localStorage.removeItem('refreshToken')
                localStorage.removeItem('user')
                window.location.href = '/login'
                return Promise.reject(refreshError)
            } finally {
                isRefreshing = false
            }
        }

        // 403: tài khoản bị ban → thông báo + logout
        if (status === 403 && errBody?.error === 'Account is banned') {
            localStorage.removeItem('token')
            localStorage.removeItem('refreshToken')
            localStorage.removeItem('user')
            window.location.href = '/login?banned=1'
            return Promise.reject(error)
        }

        return Promise.reject(error)
    }
)

export default api