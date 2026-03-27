import { createRouter, createWebHistory } from 'vue-router'
import { useAuthStore } from '../stores/auth'

const routes = [
    // Public
    {
        path: '/',
        component: () => import('../views/LandingView.vue'),
        meta: { title: 'Trang chủ' }
    },
    {
        path: '/login',
        component: () => import('../views/LoginView.vue'),
        meta: { guest: true, title: 'Đăng nhập' }
    },
    {
        path: '/register',
        component: () => import('../views/RegisterView.vue'),
        meta: { guest: true, title: 'Đăng ký' }
    },
    {
        path: '/forgot-password',
        component: () => import('../views/ForgotPasswordView.vue'),
        meta: { title: 'Quên mật khẩu' }
    },
    {
        path: '/reset-password',
        component: () => import('../views/ResetPasswordView.vue'),
        meta: { title: 'Đặt lại mật khẩu' }
    },
    {
        path: '/verify-email',
        component: () => import('../views/VerifyEmailView.vue'),
        meta: { title: 'Xác minh email' }
    },

    // User
    {
        path: '/courses',
        component: () => import('../views/CoursesView.vue'),
        meta: { requiresAuth: true, title: 'Khóa học' }
    },
    {
        path: '/courses/:id',
        component: () => import('../views/CourseDetailView.vue'),
        meta: { requiresAuth: true, title: 'Chi tiết khóa học' }
    },
    {
        path: '/my-courses',
        component: () => import('../views/MyCoursesView.vue'),
        meta: { requiresAuth: true, title: 'Khóa học của tôi' }
    },
    {
        path: '/grades',
        component: () => import('../views/GradesView.vue'),
        meta: { requiresAuth: true, title: 'Điểm số' }
    },
    {
        path: '/profile',
        component: () => import('../views/ProfileView.vue'),
        meta: { requiresAuth: true, title: 'Hồ sơ cá nhân' }
    },
    {
        path: '/cart',
        component: () => import('../views/CartView.vue'),
        meta: { requiresAuth: true, title: 'Giỏ hàng' }
    },
    {
        path: '/wishlist',
        component: () => import('../views/WishlistView.vue'),
        meta: { requiresAuth: true, title: 'Yêu thích' }
    },

    // Instructor / Admin
    {
        path: '/admin',
        component: () => import('../views/AdminView.vue'),
        meta: { requiresAuth: true, adminOnly: true, title: 'Admin Dashboard' }
    },
    {
        path: '/instructor',
        component: () => import('../views/InstructorView.vue'),
        meta: { requiresAuth: true, instructorOnly: true, title: 'Instructor Dashboard' }
    },
    {
        path: '/apply-instructor',
        component: () => import('../views/ApplyInstructorView.vue'),
        meta: { requiresAuth: true, studentOnly: true, title: 'Đăng ký Instructor' }
    },

    // Other
    {
        path: '/certificates',
        component: () => import('../views/CertificatesView.vue'),
        meta: { requiresAuth: true, title: 'Chứng chỉ' }
    },
    {
        path: '/leaderboard',
        component: () => import('../views/LeaderboardView.vue'),
        meta: { requiresAuth: true, title: 'Bảng xếp hạng' }
    },
    {
        path: '/verify/:code',
        component: () => import('../views/CertificateVerifyView.vue'),
        meta: { title: 'Xác minh chứng chỉ' }
    },

    // Payment
    {
        path: '/checkout/success',
        component: () => import('../views/CheckoutSuccessView.vue'),
        meta: { requiresAuth: true, title: 'Thanh toán thành công' }
    },
    {
        path: '/payment/result',
        component: () => import('../views/PaymentResultView.vue'),
        meta: { title: 'Kết quả thanh toán' }
    },
    {
        path: '/payment/confirm',
        component: () => import('../views/PaymentConfirmView.vue'),
        meta: { requiresAuth: true, title: 'Xác nhận thanh toán' }
    },

    // 404
    {
        path: '/:pathMatch(.*)*',
        component: () => import('../views/NotFoundView.vue'),
        meta: { title: '404 - Không tìm thấy' }
    }
]

const router = createRouter({
    history: createWebHistory(),
    routes
})

/* ===================== AUTH GUARD ===================== */
router.beforeEach((to, from, next) => {
    const auth = useAuthStore()

    if (to.meta.requiresAuth && !auth.isLoggedIn) {
        return next('/login')
    }

    if (to.meta.guest && auth.isLoggedIn) {
        return next('/courses')
    }

    if (to.meta.adminOnly && !auth.isAdmin) {
        return next('/courses')
    }

    if (to.meta.instructorOnly && auth.isInstructor === false && !auth.isAdmin) {
        return next('/courses')
    }

    if (to.meta.studentOnly) {
        if (auth.isInstructor) return next('/instructor')
        if (auth.isAdmin) return next('/admin')
    }

    next()
})

/* ===================== DYNAMIC TITLE ===================== */
router.afterEach((to) => {
    const base = 'EduFlow'
    document.title = to.meta.title ? `${to.meta.title} | ${base}` : base
})

export default router