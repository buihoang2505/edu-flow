<template>
  <div id="app">

    <!-- ── NAVBAR ── -->
    <nav v-if="auth.isLoggedIn && !isLanding" class="ud-navbar">

      <!-- Brand -->
      <router-link to="/courses" class="ud-brand">
        <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5">
          <path d="M22 10v6M2 10l10-5 10 5-10 5z"/>
          <path d="M6 12v5c3 3 9 3 12 0v-5"/>
        </svg>
        <span>EduFlow</span>
      </router-link>

      <!-- Hamburger (mobile) -->
      <button class="ud-hamburger" @click="mobileMenuOpen = !mobileMenuOpen"
              :class="{open: mobileMenuOpen}" aria-label="Menu">
        <span></span><span></span><span></span>
      </button>

      <!-- Nav links -->
      <div class="ud-nav-links" :class="{'mobile-open': mobileMenuOpen}" @click="mobileMenuOpen=false">
        <template v-if="!auth.isAdmin && auth.effectiveRole !== 'INSTRUCTOR'">
          <router-link to="/courses"    class="ud-nav-item">
            <svg width="14" height="14" fill="none" stroke="currentColor" stroke-width="2" viewBox="0 0 24 24"><path d="M4 19.5A2.5 2.5 0 0 1 6.5 17H20"/><path d="M6.5 2H20v20H6.5A2.5 2.5 0 0 1 4 19.5v-15A2.5 2.5 0 0 1 6.5 2z"/></svg>
            Khóa học
          </router-link>
          <router-link to="/my-courses" class="ud-nav-item">
            <svg width="14" height="14" fill="none" stroke="currentColor" stroke-width="2" viewBox="0 0 24 24"><path d="M22 10v6M2 10l10-5 10 5-10 5z"/><path d="M6 12v5c3 3 9 3 12 0v-5"/></svg>
            Của tôi
          </router-link>
          <router-link to="/grades"     class="ud-nav-item">
            <svg width="14" height="14" fill="none" stroke="currentColor" stroke-width="2" viewBox="0 0 24 24"><polyline points="22 12 18 12 15 21 9 3 6 12 2 12"/></svg>
            Điểm số
          </router-link>
          <router-link to="/certificates" class="ud-nav-item">
            <svg width="14" height="14" fill="none" stroke="currentColor" stroke-width="2" viewBox="0 0 24 24"><circle cx="12" cy="8" r="6"/><path d="M15.477 12.89L17 22l-5-3-5 3 1.523-9.11"/></svg>
            Chứng chỉ
          </router-link>
          <router-link to="/leaderboard" class="ud-nav-item">
            <svg width="14" height="14" fill="none" stroke="currentColor" stroke-width="2" viewBox="0 0 24 24"><polyline points="18 20 18 10"/><polyline points="12 20 12 4"/><polyline points="6 20 6 14"/></svg>
            Xếp hạng
          </router-link>
        </template>

        <router-link v-if="auth.effectiveRole === 'INSTRUCTOR'" to="/instructor" class="ud-nav-item ud-nav-item--instructor">
          <svg width="14" height="14" fill="none" stroke="currentColor" stroke-width="2" viewBox="0 0 24 24"><path d="M17 21v-2a4 4 0 0 0-4-4H5a4 4 0 0 0-4 4v2"/><circle cx="9" cy="7" r="4"/><path d="M23 21v-2a4 4 0 0 0-3-3.87"/><path d="M16 3.13a4 4 0 0 1 0 7.75"/></svg>
          Giảng viên
        </router-link>

        <router-link v-if="auth.effectiveRole === 'STUDENT'" to="/apply-instructor" class="ud-nav-item ud-nav-item--apply">
          <svg width="14" height="14" fill="none" stroke="currentColor" stroke-width="2" viewBox="0 0 24 24"><path d="M17 21v-2a4 4 0 0 0-4-4H5a4 4 0 0 0-4 4v2"/><circle cx="9" cy="7" r="4"/><path d="M19 8v6M22 11h-6"/></svg>
          Trở thành GV
        </router-link>

        <router-link v-if="auth.isAdmin" to="/admin" class="ud-nav-item ud-nav-item--admin">
          <svg width="14" height="14" fill="none" stroke="currentColor" stroke-width="2" viewBox="0 0 24 24"><circle cx="12" cy="12" r="3"/><path d="M19.07 4.93a10 10 0 0 1 0 14.14M4.93 4.93a10 10 0 0 0 0 14.14"/></svg>
          Quản lý
        </router-link>
      </div>

      <!-- Right zone -->
      <div class="ud-nav-right">
        <!-- Cart -->
        <router-link to="/cart" class="ud-icon-btn" title="Giỏ hàng"
                     v-if="!auth.isAdmin && auth.effectiveRole === 'STUDENT'">
          <svg width="18" height="18" fill="none" stroke="currentColor" stroke-width="2" viewBox="0 0 24 24">
            <circle cx="9" cy="21" r="1"/><circle cx="20" cy="21" r="1"/>
            <path d="M1 1h4l2.68 13.39a2 2 0 0 0 2 1.61h9.72a2 2 0 0 0 2-1.61L23 6H6"/>
          </svg>
          <span v-if="cartCount > 0" class="ud-badge ud-badge--blue">{{ cartCount }}</span>
        </router-link>

        <!-- Wishlist -->
        <router-link to="/wishlist" class="ud-icon-btn" title="Yêu thích"
                     v-if="!auth.isAdmin && auth.effectiveRole === 'STUDENT'">
          <svg width="18" height="18" fill="none" stroke="currentColor" stroke-width="2" viewBox="0 0 24 24">
            <path d="M20.84 4.61a5.5 5.5 0 0 0-7.78 0L12 5.67l-1.06-1.06a5.5 5.5 0 0 0-7.78 7.78l1.06 1.06L12 21.23l7.78-7.78 1.06-1.06a5.5 5.5 0 0 0 0-7.78z"/>
          </svg>
          <span v-if="wishCount > 0" class="ud-badge ud-badge--red">{{ wishCount }}</span>
        </router-link>

        <!-- Dark mode toggle -->
        <button @click="toggleDark" class="ud-icon-btn" :title="isDark ? 'Light mode' : 'Dark mode'">
          <svg v-if="isDark" width="16" height="16" fill="none" stroke="currentColor" stroke-width="2" viewBox="0 0 24 24">
            <circle cx="12" cy="12" r="5"/>
            <line x1="12" y1="1" x2="12" y2="3"/><line x1="12" y1="21" x2="12" y2="23"/>
            <line x1="4.22" y1="4.22" x2="5.64" y2="5.64"/><line x1="18.36" y1="18.36" x2="19.78" y2="19.78"/>
            <line x1="1" y1="12" x2="3" y2="12"/><line x1="21" y1="12" x2="23" y2="12"/>
            <line x1="4.22" y1="19.78" x2="5.64" y2="18.36"/><line x1="18.36" y1="5.64" x2="19.78" y2="4.22"/>
          </svg>
          <svg v-else width="16" height="16" fill="none" stroke="currentColor" stroke-width="2" viewBox="0 0 24 24">
            <path d="M21 12.79A9 9 0 1 1 11.21 3 7 7 0 0 0 21 12.79z"/>
          </svg>
        </button>

        <!-- Notifications -->
        <div class="ud-notif-wrap" ref="notifRef">
          <button class="ud-icon-btn" @click="toggleNotif" :class="{ active: showNotif }" title="Thông báo">
            <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
              <path d="M18 8A6 6 0 0 0 6 8c0 7-3 9-3 9h18s-3-2-3-9"/>
              <path d="M13.73 21a2 2 0 0 1-3.46 0"/>
            </svg>
            <span v-if="unreadCount > 0" class="ud-badge ud-badge--red">{{ unreadCount > 9 ? '9+' : unreadCount }}</span>
          </button>

          <Transition name="ud-dropdown">
            <div v-if="showNotif" class="ud-notif-panel">
              <div class="ud-notif-header">
                <div class="ud-notif-title">
                  Thông báo
                  <span v-if="unreadCount > 0" class="ud-notif-count">{{ unreadCount }}</span>
                </div>
                <div class="ud-notif-actions">
                  <button v-if="unreadCount > 0" @click="markAllRead" class="ud-notif-action">Đọc tất cả</button>
                  <button v-if="notifications.length > 0" @click="clearAll" class="ud-notif-action ud-notif-action--danger">Xóa hết</button>
                </div>
              </div>

              <div v-if="loadingNotif" class="ud-notif-loading">
                <div class="ud-spinner"></div>
              </div>
              <div v-else-if="!notifications.length" class="ud-notif-empty">
                <svg width="32" height="32" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5" style="opacity:.3"><path d="M18 8A6 6 0 0 0 6 8c0 7-3 9-3 9h18s-3-2-3-9"/><path d="M13.73 21a2 2 0 0 1-3.46 0"/></svg>
                <p>Chưa có thông báo nào</p>
              </div>
              <div v-else class="ud-notif-list">
                <div v-for="n in notifications" :key="n.id"
                     :class="['ud-notif-item', { 'ud-notif-item--unread': !n.read }]"
                     @click="clickNotif(n)">
                  <div :class="['ud-notif-icon', `ud-ni-${n.type?.toLowerCase()}`]">
                    {{ notifIcon(n.type) }}
                  </div>
                  <div class="ud-notif-body">
                    <div class="ud-notif-item-title">{{ n.title }}</div>
                    <div class="ud-notif-msg">{{ n.message }}</div>
                    <div class="ud-notif-time">{{ timeAgo(n.createdAt) }}</div>
                  </div>
                  <div v-if="!n.read" class="ud-unread-dot"></div>
                </div>
              </div>
            </div>
          </Transition>
        </div>

        <!-- Role toggle for instructors -->
        <button v-if="auth.isInstructor" @click="auth.toggleView" class="ud-icon-btn"
                :title="auth.isViewingAsStudent ? 'Chế độ giảng viên' : 'Chế độ học viên'"
                :class="{ active: auth.isViewingAsStudent }">
          <svg v-if="auth.isViewingAsStudent" width="16" height="16" fill="none" stroke="currentColor" stroke-width="2" viewBox="0 0 24 24">
            <path d="M17 21v-2a4 4 0 0 0-4-4H5a4 4 0 0 0-4 4v2"/>
            <circle cx="9" cy="7" r="4"/>
            <path d="M23 21v-2a4 4 0 0 0-3-3.87"/>
            <path d="M16 3.13a4 4 0 0 1 0 7.75"/>
          </svg>
          <svg v-else width="16" height="16" fill="none" stroke="currentColor" stroke-width="2" viewBox="0 0 24 24">
            <path d="M4 19.5A2.5 2.5 0 0 1 6.5 17H20"/>
            <path d="M6.5 2H20v20H6.5A2.5 2.5 0 0 1 4 19.5v-15A2.5 2.5 0 0 1 6.5 2z"/>
          </svg>
        </button>

        <!-- User chip -->
        <router-link to="/profile" class="ud-user-chip">
          <div class="ud-user-avatar">
            <img v-if="auth.user?.avatar" :src="auth.user.avatar" class="ud-av-img" alt="avatar"/>
            <span v-else>{{ initials }}</span>
          </div>
          <div class="ud-user-info">
            <span class="ud-user-name">{{ auth.user?.fullName || auth.user?.username }}</span>
            <span class="ud-user-role">{{ auth.effectiveRole }}</span>
          </div>
        </router-link>

        <!-- Logout -->
        <button @click="handleLogout" class="ud-icon-btn ud-icon-btn--logout" title="Đăng xuất">
          <svg width="16" height="16" fill="none" stroke="currentColor" stroke-width="2.5" viewBox="0 0 24 24">
            <path d="M9 21H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h4"/>
            <polyline points="16 17 21 12 16 7"/>
            <line x1="21" y1="12" x2="9" y2="12"/>
          </svg>
        </button>
      </div>
    </nav>

    <!-- ── MAIN CONTENT ── -->
    <main :class="{ 'ud-with-nav': auth.isLoggedIn && !isLanding, 'ud-is-landing': isLanding }">
      <router-view v-slot="{ Component }">
        <Transition :name="transitionName" mode="out-in">
          <component :is="Component" :key="$route.fullPath" />
        </Transition>
      </router-view>
    </main>
  </div>
</template>

<script setup>
import { ref, computed, watch, onMounted, onUnmounted } from 'vue'
import { useAuthStore } from './stores/auth'
import { useCartStore } from './stores/cart'
import { useRouter, useRoute } from 'vue-router'
import api from './services/api'

const auth      = useAuthStore()
const cartStore = useCartStore()
const router    = useRouter()
const route     = useRoute()

const isLanding = computed(() => route.meta?.landing === true)

// ── Page transitions ──
const transitionName = ref('page-fade')
const routeOrder = {
  '/': 0, '/login': 1, '/register': 1, '/courses': 2,
  '/my-courses': 3, '/grades': 4, '/certificates': 5,
  '/leaderboard': 6, '/profile': 7, '/instructor': 8, '/admin': 9,
}
function getRouteDepth(path) {
  return routeOrder['/' + path.split('/')[1]] ?? 5
}
router.beforeEach((to, from) => {
  const toAuth   = ['/login', '/register'].includes(to.path)
  const fromAuth = ['/login', '/register'].includes(from.path)
  if (fromAuth && !toAuth)      transitionName.value = 'page-rise'
  else if (!fromAuth && toAuth) transitionName.value = 'page-sink'
  else if (to.meta?.landing || from.meta?.landing) transitionName.value = 'page-fade'
  else {
    const d = getRouteDepth(to.path) - getRouteDepth(from.path)
    transitionName.value = d > 0 ? 'page-slide-left' : d < 0 ? 'page-slide-right' : 'page-fade'
  }
})

const initials    = computed(() => (auth.user?.username || 'U').charAt(0).toUpperCase())
const handleLogout = async () => { await auth.logout(); cartStore.clear(); router.push('/login') }

// ── Dark mode ──
const isDark = ref(localStorage.getItem('theme') === 'dark')
function applyTheme(dark) {
  document.documentElement.setAttribute('data-theme', dark ? 'dark' : 'light')
  localStorage.setItem('theme', dark ? 'dark' : 'light')
}
function toggleDark() { isDark.value = !isDark.value; applyTheme(isDark.value) }
applyTheme(isDark.value)

// ── Cart & Wishlist count ──
const cartCount = computed(() => cartStore.count)
const _wlKey    = () => auth.user?.id ? `wl_${auth.user.id}` : 'wl_guest'
const wishCount = ref(JSON.parse(localStorage.getItem(_wlKey()) || '[]').length)
function refreshWishCount() {
  try { wishCount.value = JSON.parse(localStorage.getItem(_wlKey()) || '[]').length }
  catch { wishCount.value = 0 }
}
window.addEventListener('storage', refreshWishCount)
window.addEventListener('localStorageUpdated', refreshWishCount)

// ── Mobile menu ──
const mobileMenuOpen = ref(false)

// ── Notifications ──
const showNotif    = ref(false)
const notifications = ref([])
const unreadCount  = ref(0)
const loadingNotif = ref(false)
const notifRef     = ref(null)
let pollTimer = null

const notifIcon = t => ({ GRADE: '📊', ENROLLMENT: '📚', COMPLETION: '🎉', SYSTEM: '📢' }[t] ?? '🔔')
function timeAgo(dt) {
  if (!dt) return ''
  const m = Math.floor((Date.now() - new Date(dt).getTime()) / 60000)
  if (m < 1)  return 'Vừa xong'
  if (m < 60) return `${m} phút trước`
  const h = Math.floor(m / 60)
  return h < 24 ? `${h} giờ trước` : `${Math.floor(h / 24)} ngày trước`
}

async function fetchUnreadCount() {
  if (!auth.user?.id) return
  try { unreadCount.value = (await api.get('/notifications/unread-count')).data.count ?? 0 } catch {}
}
async function fetchNotifications() {
  if (!auth.user?.id) return
  loadingNotif.value = true
  try { notifications.value = (await api.get('/notifications')).data }
  catch {} finally { loadingNotif.value = false }
}
async function toggleNotif() { showNotif.value = !showNotif.value; if (showNotif.value) await fetchNotifications() }
async function markAllRead() {
  try { await api.patch('/notifications/read-all'); notifications.value.forEach(n => n.read = true); unreadCount.value = 0 } catch {}
}
async function clearAll() {
  try { await api.delete('/notifications/clear') } catch {}
  notifications.value = []; unreadCount.value = 0
}
async function clickNotif(n) {
  if (!n.read) {
    try { await api.patch(`/notifications/${n.id}/read`); n.read = true; unreadCount.value = Math.max(0, unreadCount.value - 1) } catch {}
  }
  showNotif.value = false
  if (n.link) router.push(n.link)
}
function handleClickOutside(e) {
  if (notifRef.value && !notifRef.value.contains(e.target)) showNotif.value = false
}

watch(() => auth.isLoggedIn, v => {
  if (v) { fetchUnreadCount(); pollTimer = setInterval(fetchUnreadCount, 30000) }
  else   { clearInterval(pollTimer); unreadCount.value = 0 }
}, { immediate: true })

onMounted(() => {
  document.addEventListener('click', handleClickOutside)
  auth.refreshAvatar()
})
onUnmounted(() => {
  document.removeEventListener('click', handleClickOutside)
  window.removeEventListener('storage', refreshWishCount)
  window.removeEventListener('localStorageUpdated', refreshWishCount)
  clearInterval(pollTimer)
})
</script>

<style>
@import url('https://fonts.googleapis.com/css2?family=Plus+Jakarta+Sans:wght@400;500;600;700;800&display=swap');

/* ══════════════════════════════════════════════
   UDEMY-STYLE NAVBAR
   ══════════════════════════════════════════════ */

.ud-navbar {
  position: fixed;
  top: 0; left: 0; right: 0;
  z-index: 200;
  height: var(--ud-navbar-h, 56px);
  background: var(--surface);
  border-bottom: 1px solid var(--border);
  display: flex;
  align-items: center;
  gap: .75rem;
  padding: 0 1.5rem;
  box-shadow: 0 1px 0 var(--border);
}

/* Brand */
.ud-brand {
  display: flex;
  align-items: center;
  gap: .45rem;
  font-weight: 800;
  font-size: 1.05rem;
  color: var(--accent);
  text-decoration: none;
  flex-shrink: 0;
  letter-spacing: -.02em;
}
.ud-brand svg { stroke: var(--accent); }

/* Nav links */
.ud-nav-links {
  display: flex;
  align-items: center;
  gap: .1rem;
  flex: 1;
  overflow: hidden;
}

.ud-nav-item {
  display: flex;
  align-items: center;
  gap: .4rem;
  padding: .4rem .75rem;
  border-radius: var(--ud-radius);
  font-size: .84rem;
  font-weight: 600;
  color: var(--text2);
  text-decoration: none;
  white-space: nowrap;
  border-bottom: 2px solid transparent;
  transition: color .15s, background .15s, border-color .15s;
}
.ud-nav-item:hover {
  color: var(--text);
  background: var(--surface2);
}
.ud-nav-item.router-link-active {
  color: var(--accent);
  border-bottom-color: var(--accent);
  background: var(--accent-light);
}

/* Special nav items */
.ud-nav-item--instructor.router-link-active {
  color: var(--green);
  border-bottom-color: var(--green);
  background: var(--green-light);
}
.ud-nav-item--admin.router-link-active {
  color: var(--purple);
  border-bottom-color: var(--purple);
  background: var(--purple-light);
}
.ud-nav-item--apply {
  border: 1.5px dashed var(--accent) !important;
  color: var(--accent) !important;
  border-radius: var(--ud-radius);
}
.ud-nav-item--apply:hover {
  border-style: solid !important;
  background: var(--accent-light) !important;
}

/* Right zone */
.ud-nav-right {
  display: flex;
  align-items: center;
  gap: .4rem;
  margin-left: auto;
  flex-shrink: 0;
}

/* Icon buttons */
.ud-icon-btn {
  position: relative;
  width: 36px; height: 36px;
  display: flex; align-items: center; justify-content: center;
  border-radius: var(--ud-radius);
  background: transparent;
  border: 1px solid var(--border);
  color: var(--muted);
  cursor: pointer;
  text-decoration: none;
  transition: all .15s;
  flex-shrink: 0;
}
.ud-icon-btn:hover {
  background: var(--surface2);
  color: var(--text);
  border-color: var(--border2);
}
.ud-icon-btn.active,
.ud-icon-btn.router-link-active {
  background: var(--accent-light);
  color: var(--accent);
  border-color: var(--accent);
}
.ud-icon-btn--logout:hover {
  background: var(--red-light);
  color: var(--red);
  border-color: var(--red);
}

/* Badge */
.ud-badge {
  position: absolute;
  top: -5px; right: -5px;
  min-width: 16px; height: 16px;
  border-radius: 100px;
  font-size: .6rem; font-weight: 800;
  display: flex; align-items: center; justify-content: center;
  padding: 0 3px;
  border: 2px solid var(--surface);
}
.ud-badge--blue { background: var(--accent); color: #fff; }
.ud-badge--red  { background: var(--red);    color: #fff; }

/* User chip */
.ud-user-chip {
  display: flex;
  align-items: center;
  gap: .5rem;
  padding: .25rem .7rem .25rem .25rem;
  border-radius: 100px;
  background: var(--surface2);
  border: 1px solid var(--border);
  text-decoration: none;
  transition: all .15s;
  flex-shrink: 0;
}
.ud-user-chip:hover {
  border-color: var(--accent);
  box-shadow: 0 0 0 3px var(--accent-light);
}
.ud-user-avatar {
  width: 28px; height: 28px;
  border-radius: 50%;
  background: linear-gradient(135deg, var(--accent), var(--purple));
  color: #fff;
  font-size: .75rem; font-weight: 700;
  display: flex; align-items: center; justify-content: center;
  flex-shrink: 0; overflow: hidden;
}
.ud-av-img { width: 28px; height: 28px; border-radius: 50%; object-fit: cover; }
.ud-user-info { display: flex; flex-direction: column; }
.ud-user-name { font-size: .77rem; font-weight: 700; color: var(--text); line-height: 1.2; }
.ud-user-role { font-size: .62rem; color: var(--muted); text-transform: uppercase; letter-spacing: .05em; }

/* ── Notifications panel ── */
.ud-notif-wrap { position: relative; }

.ud-notif-panel {
  position: absolute;
  top: calc(100% + 8px); right: 0;
  width: 340px;
  background: var(--surface);
  border: 1px solid var(--border);
  border-radius: 4px;
  box-shadow: var(--shadow-lg);
  z-index: 300;
  overflow: hidden;
}
.ud-dropdown-enter-active { transition: opacity .15s, transform .15s; }
.ud-dropdown-enter-from   { opacity: 0; transform: translateY(-6px); }
.ud-dropdown-leave-active { transition: opacity .1s; }
.ud-dropdown-leave-to     { opacity: 0; }

.ud-notif-header {
  display: flex; align-items: center; justify-content: space-between;
  padding: .85rem 1.1rem;
  border-bottom: 1px solid var(--border);
}
.ud-notif-title {
  font-size: .9rem; font-weight: 800; color: var(--text);
  display: flex; align-items: center; gap: .45rem;
}
.ud-notif-count {
  font-size: .62rem; font-weight: 800;
  background: var(--red); color: #fff;
  padding: .1rem .4rem; border-radius: 100px;
}
.ud-notif-actions { display: flex; align-items: center; gap: .3rem; }
.ud-notif-action {
  font-size: .74rem; font-weight: 600; color: var(--accent);
  background: none; border: none; cursor: pointer;
  font-family: inherit; padding: .2rem .4rem; border-radius: 4px;
}
.ud-notif-action:hover { background: var(--accent-light); }
.ud-notif-action--danger { color: var(--red); }
.ud-notif-action--danger:hover { background: var(--red-light); }

.ud-notif-loading { display: flex; justify-content: center; padding: 2rem; }
.ud-spinner {
  width: 22px; height: 22px;
  border: 2.5px solid var(--border);
  border-top-color: var(--accent);
  border-radius: 50%;
  animation: ud-spin .7s linear infinite;
}
@keyframes ud-spin { to { transform: rotate(360deg); } }

.ud-notif-empty {
  display: flex; flex-direction: column; align-items: center;
  padding: 2.2rem; gap: .6rem; color: var(--muted);
}
.ud-notif-empty p { font-size: .82rem; }

.ud-notif-list { max-height: 360px; overflow-y: auto; }
.ud-notif-item {
  display: flex; align-items: flex-start; gap: .75rem;
  padding: .85rem 1.1rem;
  cursor: pointer; transition: background .12s;
  border-bottom: 1px solid var(--border);
  position: relative;
}
.ud-notif-item:last-child { border-bottom: none; }
.ud-notif-item:hover         { background: var(--surface2); }
.ud-notif-item--unread       { background: var(--accent-light); }
.ud-notif-item--unread:hover { background: var(--surface2); }

.ud-notif-icon {
  width: 34px; height: 34px; border-radius: 4px;
  display: flex; align-items: center; justify-content: center;
  font-size: 1rem; flex-shrink: 0;
}
.ud-ni-grade      { background: var(--blue-light); }
.ud-ni-enrollment { background: var(--green-light); }
.ud-ni-completion { background: var(--yellow-light); }
.ud-ni-system     { background: var(--purple-light); }

.ud-notif-body { flex: 1; min-width: 0; }
.ud-notif-item-title { font-size: .82rem; font-weight: 700; margin-bottom: .15rem; }
.ud-notif-msg  { font-size: .76rem; color: var(--muted); line-height: 1.4; display: -webkit-box; -webkit-line-clamp: 2; -webkit-box-orient: vertical; overflow: hidden; }
.ud-notif-time { font-size: .68rem; color: var(--border2); margin-top: .2rem; }
.ud-unread-dot { width: 8px; height: 8px; border-radius: 50%; background: var(--accent); flex-shrink: 0; margin-top: 5px; }

/* ── Hamburger (mobile) ── */
.ud-hamburger {
  display: none;
  flex-direction: column; justify-content: center;
  gap: 5px; width: 36px; height: 36px;
  background: none; border: 1px solid var(--border);
  border-radius: 4px; cursor: pointer; padding: 7px;
  flex-shrink: 0; order: -1;
}
.ud-hamburger span {
  display: block; width: 100%; height: 2px;
  background: var(--text2); border-radius: 2px;
  transition: all .25s;
}
.ud-hamburger.open span:nth-child(1) { transform: translateY(7px) rotate(45deg); }
.ud-hamburger.open span:nth-child(2) { opacity: 0; }
.ud-hamburger.open span:nth-child(3) { transform: translateY(-7px) rotate(-45deg); }

/* ── Main layout ── */
main { min-height: 100vh; position: relative; overflow-x: hidden; }
main.ud-with-nav  { padding-top: var(--ud-navbar-h, 56px); }
main:not(.ud-with-nav) { padding: 0; overflow: hidden; }
main.ud-is-landing { padding: 0; overflow: visible; width: 100%; }

/* ── Page transitions ── */
.page-fade-enter-active { transition: opacity .22s ease, transform .22s ease; }
.page-fade-leave-active { transition: opacity .18s ease; }
.page-fade-enter-from   { opacity: 0; transform: translateY(8px); }
.page-fade-leave-to     { opacity: 0; }

.page-slide-left-enter-active  { transition: opacity .25s ease, transform .25s ease; }
.page-slide-left-leave-active  { transition: opacity .2s ease, transform .2s ease; position: absolute; width: 100%; }
.page-slide-left-enter-from    { opacity: 0; transform: translateX(32px); }
.page-slide-left-leave-to      { opacity: 0; transform: translateX(-20px); }

.page-slide-right-enter-active { transition: opacity .25s ease, transform .25s ease; }
.page-slide-right-leave-active { transition: opacity .2s ease, transform .2s ease; position: absolute; width: 100%; }
.page-slide-right-enter-from   { opacity: 0; transform: translateX(-32px); }
.page-slide-right-leave-to     { opacity: 0; transform: translateX(20px); }

.page-rise-enter-active { transition: opacity .35s ease, transform .35s cubic-bezier(.16,1,.3,1); }
.page-rise-leave-active { transition: opacity .2s ease, transform .2s ease; }
.page-rise-enter-from   { opacity: 0; transform: translateY(24px) scale(.98); }
.page-rise-leave-to     { opacity: 0; transform: scale(.98); }

.page-sink-enter-active { transition: opacity .3s ease, transform .3s ease; }
.page-sink-leave-active { transition: opacity .25s ease, transform .25s cubic-bezier(.4,0,1,1); }
.page-sink-enter-from   { opacity: 0; transform: translateY(-16px); }
.page-sink-leave-to     { opacity: 0; transform: translateY(12px) scale(.99); }

/* ── Responsive ── */
@media (max-width: 768px) {
  .ud-hamburger { display: flex; }

  .ud-nav-links {
    display: none;
    position: fixed;
    top: var(--ud-navbar-h, 56px); left: 0; right: 0;
    background: var(--surface);
    border-bottom: 1px solid var(--border);
    flex-direction: column;
    padding: .5rem;
    box-shadow: var(--shadow);
    z-index: 199;
  }
  .ud-nav-links.mobile-open { display: flex; }
  .ud-nav-item { width: 100%; padding: .65rem 1rem; font-size: .9rem; }
  .ud-user-info { display: none; }
  .ud-notif-panel { width: 300px; right: -60px; }
}
@media (min-width: 769px) { .ud-hamburger { display: none; } }

/* ── Scrollbar ── */
::-webkit-scrollbar       { width: 6px; height: 6px; }
::-webkit-scrollbar-track { background: transparent; }
::-webkit-scrollbar-thumb { background: var(--border2); border-radius: 3px; }
</style>