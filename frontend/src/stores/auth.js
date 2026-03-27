import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import api from '../services/api'
import router from '../router/index.js'

export const useAuthStore = defineStore('auth', () => {
    const token = ref(localStorage.getItem('token') || null)
    const user  = ref(JSON.parse(localStorage.getItem('user') || 'null'))
    const viewAs = ref(localStorage.getItem('viewAs') || null) // For instructors to view as student

    const isLoggedIn   = computed(() => !!token.value)
    const isAdmin      = computed(() => user.value?.role === 'ADMIN')
    const isInstructor = computed(() => user.value?.role === 'INSTRUCTOR')
    const canManage    = computed(() => user.value?.role === 'ADMIN' || user.value?.role === 'INSTRUCTOR')
    
    // Effective role for UI - uses viewAs if set, otherwise actual role
    const effectiveRole = computed(() => {
        if (viewAs.value && user.value?.role === 'INSTRUCTOR') {
            return viewAs.value
        }
        return user.value?.role || 'STUDENT'
    })
    
    const isViewingAsStudent = computed(() => effectiveRole.value === 'STUDENT')
    const isViewingAsInstructor = computed(() => effectiveRole.value === 'INSTRUCTOR')

    function login(data) {
        token.value = data.token
        if (data.refreshToken) localStorage.setItem('refreshToken', data.refreshToken)
        user.value = {
            id:       data.id,
            email:    data.email,
            username: data.username,
            role:     data.role,
            avatar:   data.avatar || ''
        }
        localStorage.setItem('token', token.value)
        localStorage.setItem('user', JSON.stringify(user.value))
        fetchAvatar(data.id)
    }

    function updateTokens(newToken, newRefreshToken) {
        token.value = newToken
        localStorage.setItem('token', newToken)
        if (newRefreshToken) localStorage.setItem('refreshToken', newRefreshToken)
    }

    function setAvatar(url) {
        if (user.value) {
            user.value = { ...user.value, avatar: url }
            localStorage.setItem('user', JSON.stringify(user.value))
        }
    }

    async function fetchAvatar(userId) {
        try {
            const res = await api.get(`/users/${userId}/profile`)
            if (res.data?.avatar || res.data?.fullName !== undefined) {
                if (user.value) {
                    user.value = {
                        ...user.value,
                        avatar:   res.data.avatar   || user.value.avatar || '',
                        fullName: res.data.fullName || user.value.fullName || ''
                    }
                    localStorage.setItem('user', JSON.stringify(user.value))
                }
            }
        } catch { /* ignore */ }
    }

    function setFullName(name) {
        if (user.value) {
            user.value = { ...user.value, fullName: name }
            localStorage.setItem('user', JSON.stringify(user.value))
        }
    }

    // Google OAuth
    async function googleLogin(idToken) {
        const res = await api.post('/auth/google', { idToken })
        login(res.data)
        return res.data
    }

    /**
     * Đăng ký tài khoản mới.
     * Backend KHÔNG trả token sau register vì cần xác minh email trước.
     * Chỉ lưu thông tin cơ bản để hiển thị thông báo, không set token.
     */
    async function register(username, email, password) {
        const res = await api.post('/auth/register', { username, email, password })
        // Không gọi login() ở đây — user phải verify email rồi mới login được
        // Chỉ trả data về để view hiển thị thông báo "kiểm tra email"
        return res.data
    }

    async function logout() {
        // Xóa state trước để router guard không thấy token cũ trong lúc await API
        token.value = null
        user.value  = null
        viewAs.value = null
        localStorage.removeItem('token')
        localStorage.removeItem('refreshToken')
        localStorage.removeItem('user')
        localStorage.removeItem('viewAs')
        localStorage.removeItem('cart')
        try { await api.post('/auth/logout') } catch {}
    }

    function refreshAvatar() {
        if (user.value?.id) fetchAvatar(user.value.id)
    }

    function toggleView() {
        if (user.value?.role === 'INSTRUCTOR') {
            if (viewAs.value === 'STUDENT') {
                viewAs.value = null // Switch back to instructor view
                localStorage.removeItem('viewAs')
                // Redirect to instructor page
                router.push('/instructor')
            } else {
                viewAs.value = 'STUDENT' // Switch to student view
                localStorage.setItem('viewAs', 'STUDENT')
                // If switching to student view and currently on instructor-only page, redirect to courses
                if (router.currentRoute.value.meta?.instructorOnly) {
                    router.push('/courses')
                }
            }
        }
    }

    return {
        token, user,
        isLoggedIn, isAdmin, isInstructor, canManage,
        login, googleLogin, register, logout,
        updateTokens, setAvatar, setFullName, refreshAvatar,
        viewAs, effectiveRole, isViewingAsStudent, isViewingAsInstructor,
        toggleView
    }
})