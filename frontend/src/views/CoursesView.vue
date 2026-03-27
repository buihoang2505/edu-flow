<template>
  <div>
    <div class="page">

      <!-- ── Page header ── -->
      <div class="page-header">
        <div>
          <div class="page-title">🔍 Khám phá khóa học</div>
          <div class="page-sub">{{ totalElements }} khóa học</div>
        </div>
      </div>

      <!-- ── Filter bar ── -->
      <div class="filter-bar">
        <div class="search-wrap">
          <svg class="search-icon" width="15" height="15" fill="none" stroke="currentColor" stroke-width="2" viewBox="0 0 24 24"><circle cx="11" cy="11" r="8"/><line x1="21" y1="21" x2="16.65" y2="16.65"/></svg>
          <input v-model="keyword" class="search-input" placeholder="Tìm theo tên, giảng viên..." />
          <button v-if="keyword" class="search-clear" @click="keyword=''">✕</button>
        </div>
        <div v-if="auth.isAdmin" class="filter-group">
          <button v-for="s in statusOptions" :key="s.val"
                  :class="['filter-btn', { active: statusFilter===s.val }]"
                  @click="statusFilter=s.val">{{ s.label }}</button>
        </div>
        <!-- Category filter -->
        <select v-if="!auth.isAdmin" v-model="categoryFilter" class="sort-select">
          <option value="">Tất cả danh mục</option>
          <option v-for="cat in categories" :key="cat" :value="cat">{{ cat }}</option>
        </select>

        <!-- Level filter -->
        <select v-if="!auth.isAdmin" v-model="levelFilter" class="sort-select">
          <option value="">Tất cả cấp độ</option>
          <option value="BEGINNER">🟢 Cơ bản</option>
          <option value="INTERMEDIATE">🟡 Trung cấp</option>
          <option value="ADVANCED">🔴 Nâng cao</option>
        </select>

        <select v-model="sortBy" class="sort-select">
          <option value="default">Mặc định</option>
          <option v-for="(label, val) in sortOptions" :key="val" :value="val">{{ label }}</option>
        </select>
        <button v-if="hasActiveFilter" class="reset-btn" @click="resetFilters">↺ Xóa lọc</button>
      </div>

      <!-- ── Skeleton ── -->
      <div v-if="loading" class="courses-grid">
        <div v-for="i in 6" :key="i" class="course-card sk-card">
          <div class="sk-top"><div class="sk sk-icon"></div><div class="sk sk-badge"></div></div>
          <div class="sk sk-title"></div>
          <div class="sk sk-desc"></div>
          <div class="sk sk-desc short"></div>
          <div class="sk sk-footer"></div>
        </div>
      </div>

      <!-- ── Empty ── -->
      <div v-else-if="!courses.length" class="empty-state">
        <div class="empty-icon">📚</div>
        <p v-if="hasActiveFilter">Không tìm thấy khóa học phù hợp</p>
        <p v-else>Chưa có khóa học nào</p>
        <button v-if="hasActiveFilter" class="reset-btn mt" @click="resetFilters">↺ Xóa bộ lọc</button>
      </div>

      <!-- ── Grid ── -->
      <div v-else class="courses-grid">
        <div v-for="(course, idx) in courses" :key="course.id"
             class="course-card"
             :style="`animation-delay:${idx * 0.04}s`"
             :class="{ 'card-inactive': course.status==='INACTIVE', 'card-draft': course.status==='DRAFT' }"
             @mouseenter="onCardEnter($event, course, idx)"
             @mouseleave="startHideTimer()">

          <!-- Banner thumbnail -->
          <div class="card-banner"
               :style="!course.thumbnail ? `background:${courseBannerGradient(course)}` : ''">
            <img v-if="course.thumbnail" :src="course.thumbnail" class="card-banner-img" alt=""/>
            <div v-else class="card-banner-fallback">
              <span class="card-banner-initial">{{ (course.title || 'K').charAt(0).toUpperCase() }}</span>
            </div>
            <div class="card-badges-overlay">
              <span class="badge badge-blue">{{ course.credits }} TC</span>
              <span :class="['badge', statusBadgeClass(course.status)]">{{ course.status }}</span>
            </div>
          </div>

          <h3 class="course-title"
              :class="keyword ? 'title-plain' : titleColorClass(course.status)"
              v-html="highlight(course.title)"></h3>
          <p class="course-desc">{{ course.description || 'Chưa có mô tả.' }}</p>
          <p v-if="course.price > 0" class="c-price-tag">
            💰 {{ formatPrice(course.price) }}
          </p>

          <div class="course-inst">
            <span :class="['inst-dot', { 'dot-gray': course.status !== 'ACTIVE' }]"></span>
            <span>{{ course.instructor || 'Chưa xác định' }}</span>
          </div>
          <div class="card-stats">
          <span v-if="course.avgRating" class="stat-item">
            <span class="star-icon">⭐</span>
            <span class="stat-val">{{ course.avgRating }}</span>
            <span class="stat-label">({{ course.reviewCount }})</span>
          </span>
            <span v-else class="stat-item muted">⭐ Chưa có đánh giá</span>
            <span class="stat-sep">·</span>
            <span class="stat-item">
            <span>👥</span>
            <span class="stat-val">{{ course.enrollCount || 0 }}</span>
            <span class="stat-label">học viên</span>
          </span>
          </div>

          <div v-if="!auth.isAdmin && course.status === 'INACTIVE' && isEnrolled(course.id)"
               class="inactive-notice">
            ⚠️ Khóa học đã đóng — Bạn vẫn có thể xem nội dung
          </div>

          <div class="card-footer">
            <span v-if="course.status==='DRAFT' && auth.isAdmin" class="draft-tag">🔒 Chưa công khai</span>
            <router-link :to="`/courses/${course.id}`" class="btn btn-outline">Chi tiết</router-link>
            <template v-if="!auth.isAdmin">
              <button v-if="isEnrolled(course.id)" class="btn btn-enrolled" disabled>✓ Đã đăng ký</button>
              <template v-else-if="course.status === 'ACTIVE'">
                <button v-if="course.price > 0"
                        @click="enrollCourse(course)"
                        class="btn btn-accent btn-pay" :disabled="enrolling === course.id">
                  {{ enrolling === course.id ? '...' : '💳 ' + formatPrice(course.price) }}
                </button>
                <button v-else @click="enrollCourse(course)"
                        class="btn btn-accent" :disabled="enrolling === course.id">
                  {{ enrolling === course.id ? '...' : 'Đăng ký miễn phí' }}
                </button>
              </template>
              <button v-else-if="course.status === 'INACTIVE'" class="btn btn-disabled" disabled>Đã đóng</button>
            </template>
          </div>
        </div>
      </div>

      <!-- ── Phân trang ── -->

      <div v-if="toast" :class="['toast', toast.type]">{{ toast.msg }}</div>
    </div>

    <!-- ── HOVER POPUP — Teleport ra ngoài mọi stacking context ── -->

    <!-- ── Infinite scroll sentinel ── -->
    <div ref="sentinel" class="scroll-sentinel"></div>
    <div v-if="loadingMore" class="loading-more">
      <div class="lm-spinner"></div>
      <span>Đang tải thêm...</span>
    </div>
    <div v-if="isLast && courses.length > 0" class="all-loaded">
      ✓ Đã hiển thị tất cả {{ totalElements }} khóa học
    </div>

    <Teleport to="body">
      <div v-show="hoveredCourse?.status === 'ACTIVE'"
           class="card-popup-fixed"
           :style="{ left: popupPos.x + 'px', top: popupPos.y + 'px',
                     opacity: hoveredCourse ? 1 : 0,
                     pointerEvents: hoveredCourse ? 'auto' : 'none' }"
           @mouseenter="clearHideTimer(); lockedCourse = hoveredCourse || lockedCourse"
           @mouseleave="startHideTimer()">
        <div class="popup-header">
          <div class="popup-thumb">
            <img v-if="hoveredCourse?.thumbnail" :src="hoveredCourse.thumbnail" class="popup-thumb-img" alt=""/>
            <span v-else class="popup-emoji">{{ hoveredCourse?._icon }}</span>
          </div>
          <div>
            <div class="popup-title">{{ hoveredCourse?.title }}</div>
            <div class="popup-inst">👨‍🏫 {{ hoveredCourse?.instructor || 'Chưa xác định' }}</div>
          </div>
        </div>
        <div class="popup-stats">
          <span v-if="hoveredCourse?.avgRating" class="pstat">
            ⭐ <strong>{{ hoveredCourse?.avgRating }}</strong>
            <span class="pstat-muted">({{ hoveredCourse?.reviewCount }})</span>
          </span>
          <span v-else class="pstat">⭐ Chưa có đánh giá</span>
          <span class="pstat">👥 {{ hoveredCourse?.enrollCount || 0 }} học viên</span>
          <span class="pstat">📖 {{ hoveredCourse?.credits }} TC</span>
        </div>
        <p class="popup-desc">{{ hoveredCourse?.description || 'Khóa học chất lượng cao.' }}</p>
        <div class="popup-price">
          <span v-if="hoveredCourse && hoveredCourse.price > 0" class="pp-paid">
            {{ formatPrice(hoveredCourse?.price) }}
          </span>
          <span v-else class="pp-free">🎁 Miễn phí</span>
        </div>
        <div class="popup-actions" v-if="!auth.isAdmin">
          <template v-if="isEnrolled(hoveredCourse?.id)">
            <router-link :to="`/courses/${hoveredCourse?.id}`" class="popup-btn primary full">
              Vào học →
            </router-link>
          </template>
          <template v-else>
            <button v-if="hoveredCourse && hoveredCourse.price > 0"
                    @click.stop="enrollCourse(lockedCourse)"
                    class="popup-btn primary" :disabled="enrolling === lockedCourse?.id">
              {{ enrolling === lockedCourse?.id ? '...' : '💳 Mua ngay' }}
            </button>
            <button v-else @click.stop="enrollCourse(lockedCourse)"
                    class="popup-btn primary" :disabled="enrolling === lockedCourse?.id">
              {{ enrolling === lockedCourse?.id ? '...' : '🚀 Đăng ký' }}
            </button>
            <button @click.stop="toggleWish(lockedCourse?.id)"
                    :class="['popup-btn', 'wish', { active: inWish(lockedCourse?.id) }]"
                    :title="inWish(lockedCourse?.id) ? 'Bỏ yêu thích' : 'Thêm vào yêu thích'">
              {{ inWish(lockedCourse?.id) ? '❤️' : '🤍' }}
            </button>
          </template>
        </div>
        <router-link :to="`/courses/${hoveredCourse?.id}`" class="popup-link">Xem chi tiết →</router-link>
      </div>
    </Teleport>
  </div>
</template>


<script setup>
import { ref, computed, onMounted, onUnmounted, watch, nextTick } from 'vue'
import { useRouter } from 'vue-router'
import api from '../services/api'
import { useAuthStore } from '../stores/auth'
import { useCartStore } from '../stores/cart'

const router    = useRouter()
const auth      = useAuthStore()
const cartStore = useCartStore()

// ── Wishlist key theo userId ───────────────────────────────────────────────
const _authWl = useAuthStore()
const wlKeyCv = _authWl.user?.id ? `wl_${_authWl.user.id}` : 'wl_guest'
const wishlist = ref(new Set(JSON.parse(localStorage.getItem(wlKeyCv) || '[]').map(Number)))

// ── Hover popup state ──────────────────────────────────────────────────────
const hoveredCourse = ref(null)
const lockedCourse  = ref(null)
const popupPos      = ref({ x: 0, y: 0 })
const icons_arr = ['🖥️','📐','🔬','📊','🎨','⚙️','🌐','📱','🤖','🧮']

let _hideTimer = null
function clearHideTimer() {
  if (_hideTimer) { clearTimeout(_hideTimer); _hideTimer = null }
}
function startHideTimer() {
  clearHideTimer()
  _hideTimer = setTimeout(() => { hoveredCourse.value = null }, 150)
}
function onCardEnter(event, course, idx) {
  clearHideTimer()
  hoveredCourse.value = { ...course, _icon: icons_arr[idx % icons_arr.length] }
  lockedCourse.value  = hoveredCourse.value
  const rect = event.currentTarget.getBoundingClientRect()
  const popW = 320, popH = 400
  let x = rect.right + 10
  if (x + popW > window.innerWidth - 8) x = rect.left - popW - 10
  let y = rect.top
  if (y + popH > window.innerHeight - 8) y = window.innerHeight - popH - 8
  if (y < 8) y = 8
  popupPos.value = { x, y }
}

// ── Filter state ───────────────────────────────────────────────────────────
const keyword        = ref('')
const sortBy         = ref('newest')
const statusFilter   = ref('ALL')
const categoryFilter = ref('')
const levelFilter    = ref('')
const categories     = ref([])
const enrolling    = ref(null)
const toast        = ref(null)

const statusOptions = [
  { val: 'ALL',      label: 'Tất cả' },
  { val: 'ACTIVE',   label: '✅ Active' },
  { val: 'INACTIVE', label: '⏸ Inactive' },
  { val: 'DRAFT',    label: '📝 Draft' },
]
const sortOptions = {
  newest:      'Mới nhất',
  title_asc:   'Tên A→Z',
  title_desc:  'Tên Z→A',
  price_asc:   'Giá tăng',
  price_desc:  'Giá giảm',
}

const icons      = ['🖥️','📐','🔬','📊','🎨','⚙️','🌐','📱','🤖','🧮']
const courseIcon = idx => icons[idx % icons.length]

function statusBadgeClass(s) {
  return { ACTIVE:'badge-green', INACTIVE:'badge-gray', DRAFT:'badge-yellow' }[s] || 'badge-gray'
}
function titleColorClass(s) {
  return { ACTIVE:'title-active', INACTIVE:'title-inactive', DRAFT:'title-draft' }[s] || ''
}
function highlight(text) {
  if (!keyword.value.trim() || !text) return text
  const escaped = keyword.value.trim().replace(/[.*+?^${}()|[\]\\]/g, '\\$&')
  return text.replace(new RegExp(`(${escaped})`, 'gi'), '<mark>$1</mark>')
}

const hasActiveFilter = computed(() =>
    keyword.value.trim() || statusFilter.value !== 'ALL' || sortBy.value !== 'newest' || categoryFilter.value !== '' || levelFilter.value !== ''
)
function resetFilters() {
  keyword.value        = ''
  statusFilter.value   = 'ALL'
  sortBy.value         = 'newest'
  categoryFilter.value = ''
  levelFilter.value    = ''
  resetPagination()
}

// ── Infinite scroll state ──────────────────────────────────────────────────
const PAGE_SIZE     = 12
const courses       = ref([])
const enrolledIds   = ref([])
const loading       = ref(true)
const loadingMore   = ref(false)
const currentPage   = ref(0)
const totalElements = ref(0)
const totalPages    = ref(0)
const isLast        = ref(false)
const sentinel      = ref(null)   // ref đến DOM element
let   observer      = null

// Reset về trang đầu khi filter thay đổi
let _filterTimer = null
watch([keyword, statusFilter, sortBy, categoryFilter, levelFilter], () => {
  clearTimeout(_filterTimer)
  _filterTimer = setTimeout(() => { resetPagination() }, 300)  // debounce 300ms
})

function resetPagination() {
  courses.value     = []
  currentPage.value = 0
  isLast.value      = false
  fetchCourses(0)
}

// ── Fetch từ BE ────────────────────────────────────────────────────────────
async function fetchCourses(page = 0) {
  if (page === 0) loading.value = true
  else            loadingMore.value = true

  try {
    const params = new URLSearchParams({
      page:    page,
      size:    PAGE_SIZE,
      sortBy:  sortBy.value,
    })
    if (keyword.value.trim())         params.set('keyword', keyword.value.trim())
    if (categoryFilter.value)            params.set('category', categoryFilter.value)
    if (levelFilter.value)               params.set('level', levelFilter.value)
    if (statusFilter.value !== 'ALL' && auth.isAdmin)
      params.set('status', statusFilter.value)

    const res = await api.get(`/courses/paged?${params}`)
    const data = res.data

    if (page === 0) courses.value = data.content
    else            courses.value = [...courses.value, ...data.content]

    currentPage.value   = data.page
    totalElements.value = data.totalElements
    totalPages.value    = data.totalPages
    isLast.value        = data.last

  } catch {
    showToast('Không thể tải danh sách khóa học!', 'error')
  } finally {
    loading.value     = false
    loadingMore.value = false
  }
}

// ── IntersectionObserver — tự load thêm khi scroll đến cuối ──────────────
function setupObserver() {
  if (observer) observer.disconnect()
  observer = new IntersectionObserver(
      (entries) => {
        if (entries[0].isIntersecting && !isLast.value && !loadingMore.value && !loading.value) {
          fetchCourses(currentPage.value + 1)
        }
      },
      { rootMargin: '200px' }   // trigger trước 200px để load mượt
  )
  if (sentinel.value) observer.observe(sentinel.value)
}

// ── Enroll ────────────────────────────────────────────────────────────────
async function fetchEnrolledCourses() {
  if (auth.isAdmin || !auth.user?.id) return
  try {
    const res = await api.get(`/enrollments/user/${auth.user.id}`)
    enrolledIds.value = res.data.map(e => Number(e.course?.id)).filter(Boolean)
  } catch {}
}

const isEnrolled = courseId => enrolledIds.value.includes(Number(courseId))

async function enrollCourse(courseOrId) {
  const course = (typeof courseOrId === 'object' && courseOrId !== null)
      ? courseOrId
      : courses.value.find(c => Number(c.id) === Number(courseOrId))

  if (!course?.id) { showToast('Không tìm thấy khóa học!', 'error'); return }

  // Kiểm tra nếu giảng viên cố gắng mua khóa học của chính mình
  if (auth.isInstructor && course.instructor === auth.user?.username) {
    showToast('❌ Bạn không thể mua khóa học do chính mình tạo ra!', 'error')
    return
  }

  const safeId = Number(course.id)
  enrolling.value = safeId
  try {
    if (course.price > 0) {
      const r = await api.post(`/payment/create?courseId=${safeId}`)
      cartStore.remove(safeId)
      router.push({ path: '/payment/confirm', query: {
          txnRef: r.data.txnRef, amount: r.data.amount,
          courseId: r.data.courseId, courseTitle: r.data.courseTitle
        }})
      return
    }
    await api.post(`/enrollments/enroll?courseId=${safeId}`)
    enrolledIds.value.push(safeId)
    showToast('🎉 Đăng ký khóa học thành công!')
  } catch (e) {
    showToast(e.response?.data?.error || 'Đăng ký thất bại!', 'error')
  } finally {
    enrolling.value = null
  }
}

// ── Wishlist ──────────────────────────────────────────────────────────────
function toggleWish(id) {
  const nid = Number(id)
  if (wishlist.value.has(nid)) wishlist.value.delete(nid)
  else wishlist.value.add(nid)
  localStorage.setItem(wlKeyCv, JSON.stringify([...wishlist.value]))
  window.dispatchEvent(new Event('localStorageUpdated'))
}
function inWish(id) { return wishlist.value.has(Number(id)) }

// ── Helpers ───────────────────────────────────────────────────────────────
function formatPrice(price) {
  if (!price || price === 0) return 'Miễn phí'
  return new Intl.NumberFormat('vi-VN', { style: 'currency', currency: 'VND' }).format(price)
}
const GRADIENTS = [
  'linear-gradient(135deg,#6366f1,#8b5cf6)',
  'linear-gradient(135deg,#0ea5e9,#2563eb)',
  'linear-gradient(135deg,#10b981,#059669)',
  'linear-gradient(135deg,#f59e0b,#d97706)',
  'linear-gradient(135deg,#ef4444,#dc2626)',
  'linear-gradient(135deg,#8b5cf6,#ec4899)',
  'linear-gradient(135deg,#06b6d4,#0891b2)',
  'linear-gradient(135deg,#84cc16,#65a30d)',
]
function courseBannerGradient(course) {
  return GRADIENTS[(course.id || 0) % GRADIENTS.length]
}

function showToast(msg, type = 'success') {
  toast.value = { msg, type }
  setTimeout(() => toast.value = null, 3000)
}

// ── Lifecycle ─────────────────────────────────────────────────────────────
onMounted(async () => {
  // Lấy danh sách category từ BE
  try { categories.value = (await api.get('/courses/categories')).data } catch {}
  await Promise.all([fetchCourses(0), fetchEnrolledCourses()])
  await nextTick()
  setupObserver()
})

onUnmounted(() => {
  clearHideTimer()
  if (observer) observer.disconnect()
  hoveredCourse.value = null
})
</script>

<style scoped>
.page { padding: 2rem 2.5rem; max-width: 1280px; margin: 0 auto; }
@media(max-width:600px) { .page { padding:1rem; } }

.page-header {
  display: flex; align-items: center; justify-content: space-between;
  margin-bottom: 1.2rem; gap: 1rem; flex-wrap: wrap;
  padding-bottom: 1rem; border-bottom: 1px solid var(--border);
}
.page-title {
  font-size: 1.35rem; font-weight: 800; color: var(--text);
  margin-bottom: .2rem;
}
.page-sub { font-size: .82rem; color: var(--muted); }

/* ── Filter bar ── */
.filter-bar {
  display: flex; align-items: center; gap: .75rem;
  flex-wrap: wrap; margin-bottom: 1.25rem;
  background: var(--surface); border: 1px solid var(--border);
  border-radius: 4px; padding: .75rem 1rem;
}

/* Search */
.search-wrap { position: relative; flex: 1; min-width: 200px; max-width: 320px; }
.search-icon {
  position: absolute; left: .85rem; top: 50%; transform: translateY(-50%);
  color: var(--muted); pointer-events: none;
}
.search-input {
  width: 100%; padding: .5rem 2.2rem .5rem 2.4rem;
  background: var(--surface2); border: 1px solid var(--border);
  border-radius: 4px; color: var(--text); font-size: .84rem;
  outline: none; font-family: 'Plus Jakarta Sans', sans-serif;
  transition: border-color .15s, box-shadow .15s; box-sizing: border-box;
}
.search-input:focus { border-color: var(--accent); box-shadow: 0 0 0 3px var(--accent-light); }
.search-input::placeholder { color: var(--muted); }
.search-clear {
  position: absolute; right: .6rem; top: 50%; transform: translateY(-50%);
  background: none; border: none; color: var(--muted); cursor: pointer;
  font-size: .8rem; padding: .1rem .3rem; border-radius: 4px; line-height: 1;
}
.search-clear:hover { color: var(--text); }

/* Status filter */
.filter-group { display: flex; gap: .3rem; flex-wrap: wrap; }
.filter-btn {
  padding: .35rem .75rem; border-radius: 4px; border: 1px solid var(--border);
  background: var(--surface2); color: var(--muted);
  font-size: .76rem; font-weight: 600; cursor: pointer;
  font-family: 'Plus Jakarta Sans', sans-serif; transition: all .15s;
}
.filter-btn:hover { border-color: var(--accent); color: var(--accent); }
.filter-btn.active { background: var(--accent); color: #fff; border-color: var(--accent); }

/* Sort & filter selects */
.sort-select {
  padding: .4rem .8rem; border-radius: 4px;
  border: 1px solid var(--border); background: var(--surface2);
  color: var(--text); font-size: .8rem; cursor: pointer;
  font-family: 'Plus Jakarta Sans', sans-serif; outline: none;
  transition: border-color .15s;
}
.sort-select:focus { border-color: var(--accent); }
.sort-select option { background: var(--surface); }

/* Reset */
.reset-btn {
  padding: .35rem .8rem; border-radius: 4px;
  border: 1px solid var(--border); background: none;
  color: var(--muted); font-size: .77rem; font-weight: 600;
  cursor: pointer; font-family: 'Plus Jakarta Sans', sans-serif;
  transition: all .15s; white-space: nowrap;
}
.reset-btn:hover { border-color: var(--red); color: var(--red); background: var(--red-light); }
.reset-btn.mt { margin-top: .5rem; }

/* Filter chips */
.filter-chips { display: flex; gap: .4rem; flex-wrap: wrap; margin-bottom: .8rem; }
.chip {
  display: inline-flex; align-items: center; gap: .3rem;
  background: var(--accent-light); color: var(--accent);
  border: 1px solid var(--accent-light); border-radius: 4px;
  font-size: .72rem; font-weight: 600; padding: .2rem .65rem;
}
.chip button {
  background: none; border: none; color: var(--accent);
  cursor: pointer; font-size: .72rem; line-height: 1; padding: 0; margin: 0;
}
.chip button:hover { color: var(--accent-dark); }

/* Grid */
.courses-grid {
  display: grid; grid-template-columns: repeat(3, 1fr); gap: 1.2rem;

  overflow: visible;
}
@media (max-width: 1024px) { .courses-grid { grid-template-columns: repeat(2, 1fr); } }
@media (max-width: 640px)  { .courses-grid { grid-template-columns: 1fr; } }

/* Card */
.course-card {
  background: var(--surface); border: 1px solid var(--border);
  border-radius: 4px; padding: 1.25rem; overflow: hidden;
  display: flex; flex-direction: column; gap: .65rem;
  transition: box-shadow .2s, transform .2s; animation: fadeUp .35s ease both; position: relative;
}
.course-card:hover {
  border-color: var(--accent); transform: translateY(-2px);
  box-shadow: 0 4px 20px rgba(86,36,208,.1);
}
.card-inactive { opacity: .72; }
.card-inactive:hover { border-color: var(--border2); box-shadow: 0 4px 12px rgba(0,0,0,.06); transform: none; }
.card-draft { border-style: dashed; border-color: var(--yellow); background: var(--yellow-light); }

@keyframes fadeUp {
  from { opacity:0; transform:translateY(14px); }
  to   { opacity:1; transform:translateY(0); }
}

/* ── Card banner thumbnail ── */
.card-banner { position:relative; height:130px; overflow:hidden; flex-shrink:0; border-radius:4px 4px 0 0; margin:-1.25rem -1.25rem .65rem; }
.card-banner-img { width:100%; height:100%; object-fit:cover; display:block; }
.card-banner-fallback { width:100%; height:100%; display:flex; align-items:center; justify-content:center; }
.card-banner-initial { font-size:2.5rem; font-weight:900; color:rgba(255,255,255,.9); line-height:1; }
.card-badges-overlay { position:absolute; top:.6rem; right:.6rem; display:flex; flex-direction:column; align-items:flex-end; gap:.3rem; }

.course-title { font-size: .95rem; font-weight: 700; line-height: 1.35; color: var(--text); }
.title-active  { color: var(--accent); }
.title-inactive { color: var(--muted); }
.title-draft    { color: var(--yellow); }

/* Highlight search match */
:deep(mark) {
  background: #fbbf24; color: #1e1e1e;
  border-radius: 2px; padding: 0 2px; font-weight: 700;
}

.title-plain {
  color: var(--text);
  background: none;
  -webkit-text-fill-color: unset;
}

.course-desc {
  font-size: .8rem; color: var(--muted); line-height: 1.6;
  display: -webkit-box; -webkit-line-clamp: 2; -webkit-box-orient: vertical; overflow: hidden; flex: 1;
}
.course-inst {
  display: flex; align-items: center; gap: .42rem;
  font-size: .77rem; color: var(--muted);
}
.card-stats { display:flex; align-items:center; gap:.4rem; flex-wrap:wrap; font-size:.74rem; }
.stat-item  { display:flex; align-items:center; gap:.2rem; color:var(--muted); }
.stat-item.muted { opacity:.7; }
.stat-val   { font-weight:700; color:var(--text); }
.stat-label { color:var(--muted); }
.stat-sep   { color:var(--border2); }
.star-icon  { font-size:.8rem; }
.inst-dot { width: 6px; height: 6px; border-radius: 50%; background: var(--green); flex-shrink: 0; }
.dot-gray { background: var(--border2); }
.inactive-notice {
  font-size: .73rem; color: var(--yellow); background: var(--yellow-light);
  border: 1px solid var(--yellow); border-radius: 4px; padding: .35rem .65rem;
}
.draft-tag { font-size: .73rem; color: var(--yellow); font-weight: 600; margin-right: auto; }
.card-footer { display: flex; align-items: center; gap: .5rem; margin-top: .3rem; }

.btn {
  display: inline-flex; align-items: center; justify-content: center;
  border-radius: 4px; font-size: .8rem; font-weight: 700;
  cursor: pointer; border: none; transition: all .15s;
  font-family: 'Plus Jakarta Sans', sans-serif; padding: .5rem .95rem; white-space: nowrap;
}
.btn-outline { background: transparent; border: 1px solid var(--border2); color: var(--text2); flex: 1; }
.btn-outline:hover { border-color: var(--accent); color: var(--accent); background: var(--accent-light); }
.btn-accent { background: var(--accent); color: #fff; flex: 1; }
.btn-accent:hover:not(:disabled) { background: var(--accent-dark); transform: translateY(-1px); box-shadow: 0 4px 12px rgba(86,36,208,.3); }
.btn-accent:disabled { opacity: .5; cursor: not-allowed; transform: none; }
.btn-enrolled { background: var(--green-light); color: var(--green); border: 1px solid rgba(27,173,78,.3); flex: 1; cursor: default; font-weight: 700; }
.btn-disabled { background: var(--surface2); color: var(--muted); border: 1px solid var(--border); flex: 1; cursor: not-allowed; opacity: .6; }

.badge { font-size: .63rem; font-weight: 700; padding: .15rem .5rem; border-radius: 4px; }
.badge-green  { background: var(--green-light);   color: var(--green);   border: 1px solid rgba(27,173,78,.25); }
.badge-blue   { background: var(--accent-light);   color: var(--accent);  border: 1px solid rgba(86,36,208,.25); }
.badge-gray   { background: var(--surface2); color: var(--muted); border: 1px solid var(--border); }
.badge-yellow { background: var(--yellow-light); color: var(--yellow); border: 1px solid rgba(244,160,33,.3); }

/* Skeleton */
.sk-card { pointer-events: none; }
.sk { background: var(--surface2); animation: shimmer 1.4s ease-in-out infinite; border-radius:4px; }
@keyframes shimmer { 0%,100%{opacity:1} 50%{opacity:.4} }
.sk-top { display:flex; justify-content:space-between; align-items:center; }
.sk-icon  { width:40px; height:40px; border-radius:4px; }
.sk-badge { width:60px; height:18px; }
.sk-title { width:80%; height:18px; }
.sk-desc  { width:100%; height:12px; }
.sk-desc.short { width:65%; }
.sk-footer{ width:100%; height:34px; border-radius:4px; }

/* Phân trang */
.pagination {
  display: flex; justify-content: center; align-items: center;
  gap: .35rem; margin-top: 2rem; flex-wrap: wrap;
}
.pg-btn {
  min-width: 36px; height: 36px; padding: 0 .5rem;
  border-radius: 4px; border: 1px solid var(--border);
  background: var(--surface); color: var(--text2);
  font-size: .82rem; font-weight: 600; cursor: pointer;
  font-family: 'Plus Jakarta Sans', sans-serif; transition: all .15s;
  display: flex; align-items: center; justify-content: center;
}
.pg-btn:hover:not(:disabled):not(.ellipsis) {
  border-color: var(--accent); color: var(--accent); background: var(--accent-light);
}
.pg-btn.active { background: var(--accent); color: #fff; border-color: var(--accent); }
.pg-btn:disabled { opacity: .4; cursor: not-allowed; }
.pg-btn.ellipsis { cursor: default; border-color: transparent; background: none; }

/* Empty */
.empty-state { display:flex; flex-direction:column; align-items:center; padding:4rem 2rem; gap:.8rem; color:var(--muted); }
.empty-icon  { font-size:3rem; opacity:.4; }
.empty-state p { font-size:.9rem; }

/* Toast */
.toast { position:fixed; bottom:2rem; right:2rem; padding:.72rem 1.1rem; border-radius:4px; font-size:.84rem; font-weight:600; z-index:999; animation:toastIn .25s ease; border:1px solid; box-shadow:var(--shadow); }
.toast.success { background:var(--green-light); color:var(--green); border-color:rgba(27,173,78,.3); }
.toast.error   { background:var(--red-light);   color:var(--red);   border-color:rgba(220,38,38,.3); }
@keyframes toastIn { from{transform:translateX(110%);opacity:0} to{transform:translateX(0);opacity:1} }

@media(max-width:640px) {
  .filter-bar { padding:.6rem .75rem; gap:.5rem; }
  .search-wrap { max-width:100%; }
  .filter-group { display:none; }
}

.c-price-tag { font-size:.78rem; font-weight:700; color:var(--orange, #e65c00); margin:.3rem 0 0; }
.btn-pay { background: var(--accent) !important; }

/* ── Hover popup (Udemy-style) ── */
.card-wrap { position: relative; }
.card-popup-fixed {
  position: fixed;
  width: 320px;
  z-index: 99999;
  background: var(--surface);
  border: 1px solid var(--border);
  border-radius: 4px;
  padding: 1.1rem 1.2rem;
  box-shadow: 0 8px 32px rgba(0,0,0,.15);
  display: flex;
  flex-direction: column;
  gap: .75rem;
}

/* Mũi tên trái popup */



.popup-header { display:flex; gap:.65rem; align-items:flex-start; }
.popup-emoji  { font-size:1.6rem; flex-shrink:0; line-height:1.2; }
.popup-thumb  { width:48px; height:48px; border-radius:4px; overflow:hidden; flex-shrink:0; background:var(--surface2); border:1px solid var(--border); display:flex; align-items:center; justify-content:center; }
.popup-thumb-img { width:100%; height:100%; object-fit:cover; display:block; }
.popup-title  { font-size:.9rem; font-weight:700; line-height:1.3; color:var(--text);
  display:-webkit-box; -webkit-line-clamp:2; -webkit-box-orient:vertical; overflow:hidden; }
.popup-inst   { font-size:.74rem; color:var(--muted); margin-top:.15rem; }

.popup-stats  { display:flex; flex-wrap:wrap; gap:.5rem; }
.pstat        { font-size:.75rem; color:var(--muted); display:flex; align-items:center; gap:.2rem; }
.pstat strong { color:var(--accent); font-weight:700; }
.pstat-muted  { color:var(--muted); }

.popup-desc {
  font-size:.8rem; color:var(--muted); line-height:1.6; margin:0;
  display:-webkit-box; -webkit-line-clamp:3; -webkit-box-orient:vertical; overflow:hidden;
}

.popup-price { border-top:1px dashed var(--border); padding-top:.6rem; }
.pp-paid { font-size:1.1rem; font-weight:800; color:var(--accent); }
.pp-free { font-size:.9rem;  font-weight:700; color:var(--green); }

.popup-actions { display:flex; gap:.5rem; }
.popup-btn {
  display:inline-flex; align-items:center; justify-content:center;
  border-radius:4px; font-size:.82rem; font-weight:700;
  cursor:pointer; border:none; padding:.5rem .9rem;
  font-family:inherit; transition:all .15s; white-space:nowrap;
}
.popup-btn.primary       { background:var(--accent); color:#fff; flex:1; }
.popup-btn.primary:hover:not(:disabled) { background:var(--accent-dark); }
.popup-btn.primary:disabled { opacity:.5; cursor:not-allowed; }
.popup-btn.primary.full  { width:100%; }
.popup-btn.wish          { width:42px; flex-shrink:0; background:var(--surface2); border:1px solid var(--border); font-size:1rem; border-radius:4px; }
.popup-btn.wish:hover    { border-color:var(--red); background:var(--red-light); }
.popup-btn.wish.active   { border-color:var(--red); background:var(--red-light); }

.popup-link {
  font-size:.76rem; color:var(--accent); font-weight:600;
  text-decoration:none; text-align:center;
}
.popup-link:hover { text-decoration:underline; }

/* Popup transition */
.card-popup-fixed { transition: opacity .15s ease, transform .15s ease; }

/* Ẩn popup trên mobile */
@media(max-width:900px) { .card-popup-fixed { display:none !important; } }

.scroll-sentinel { height: 1px; }
.loading-more {
  display: flex; align-items: center; justify-content: center;
  gap: .6rem; padding: 1.5rem;
  font-size: .85rem; color: var(--muted);
}
.lm-spinner {
  width: 18px; height: 18px;
  border: 2px solid var(--border);
  border-top-color: var(--accent);
  border-radius: 50%;
  animation: spin .7s linear infinite;
}
@keyframes spin { to { transform: rotate(360deg); } }
.all-loaded {
  text-align: center; padding: 1rem;
  font-size: .78rem; color: var(--muted);
}

</style>