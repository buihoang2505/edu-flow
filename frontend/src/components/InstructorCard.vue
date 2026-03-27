<template>
  <div class="ic-root">

    <!-- ── Loading skeleton ── -->
    <template v-if="loading">
      <div class="ic-skeleton">
        <div class="sk sk-avatar"></div>
        <div class="sk-info">
          <div class="sk sk-name"></div>
          <div class="sk sk-role"></div>
          <div class="sk sk-stats"></div>
        </div>
      </div>
      <div class="sk sk-bio"></div>
      <div class="sk sk-bio" style="width:80%;margin-top:.5rem"></div>
    </template>

    <!-- ── Main card ── -->
    <template v-else-if="instructor">
      <div class="ic-header">
        <!-- Avatar -->
        <div class="ic-avatar" :style="avatarBg">
          <img v-if="instructor.avatarUrl" :src="instructor.avatarUrl" :alt="instructor.fullName" class="ic-avatar-img"/>
          <span v-else class="ic-avatar-letter">{{ initials }}</span>
        </div>

        <!-- Info -->
        <div class="ic-info">
          <a v-if="profileLink" :href="profileLink" class="ic-name">{{ instructor.fullName || instructor.username }}</a>
          <span v-else class="ic-name">{{ instructor.fullName || instructor.username }}</span>
          <div class="ic-role">Giảng viên EduFlow</div>

          <!-- Stats row -->
          <div class="ic-stats">
            <div v-if="instructor.avgRating" class="ic-stat">
              <svg width="12" height="12" fill="#f59e0b" viewBox="0 0 24 24">
                <polygon points="12 2 15.09 8.26 22 9.27 17 14.14 18.18 21.02 12 17.77 5.82 21.02 7 14.14 2 9.27 8.91 8.26 12 2"/>
              </svg>
              <span>{{ instructor.avgRating }} điểm giảng viên</span>
            </div>
            <div v-if="instructor.totalStudents" class="ic-stat">
              <svg width="12" height="12" fill="none" stroke="currentColor" stroke-width="2" viewBox="0 0 24 24">
                <path d="M17 21v-2a4 4 0 0 0-4-4H5a4 4 0 0 0-4 4v2"/>
                <circle cx="9" cy="7" r="4"/>
                <path d="M23 21v-2a4 4 0 0 0-3-3.87M16 3.13a4 4 0 0 1 0 7.75"/>
              </svg>
              <span>{{ formatNumber(instructor.totalStudents) }} học viên</span>
            </div>
            <div v-if="instructor.totalCourses" class="ic-stat">
              <svg width="12" height="12" fill="none" stroke="currentColor" stroke-width="2" viewBox="0 0 24 24">
                <path d="M2 3h6a4 4 0 0 1 4 4v14a3 3 0 0 0-3-3H2z"/>
                <path d="M22 3h-6a4 4 0 0 0-4 4v14a3 3 0 0 1 3-3h7z"/>
              </svg>
              <span>{{ instructor.totalCourses }} khóa học</span>
            </div>
          </div>
        </div>
      </div>

      <!-- Bio -->
      <div v-if="instructor.bio" class="ic-bio">
        <p :class="['ic-bio-text', { clamped: !bioExpanded }]">{{ instructor.bio }}</p>
        <button v-if="isBioLong" class="ic-bio-toggle" @click="bioExpanded = !bioExpanded">
          {{ bioExpanded ? 'Thu gọn ▲' : 'Xem thêm ▼' }}
        </button>
      </div>

      <!-- Other courses by this instructor -->
      <div v-if="otherCourses.length" class="ic-other-courses">
        <div class="ic-section-title">Khóa học khác của giảng viên</div>
        <div class="ic-courses-list">
          <router-link
              v-for="c in otherCourses"
              :key="c.id"
              :to="`/courses/${c.id}`"
              class="ic-course-card"
          >
            <div class="ic-course-thumb">
              <img v-if="c.thumbnail" :src="c.thumbnail" :alt="c.title" class="ic-course-img"/>
              <div v-else class="ic-course-thumb-placeholder" :style="thumbGrad(c.id)">
                {{ courseIcon(c.id) }}
              </div>
            </div>
            <div class="ic-course-body">
              <div class="ic-course-title">{{ c.title }}</div>
              <div class="ic-course-meta">
                <span v-if="c.enrollCount" class="ic-course-students">
                  <svg width="10" height="10" fill="none" stroke="currentColor" stroke-width="2" viewBox="0 0 24 24">
                    <path d="M17 21v-2a4 4 0 0 0-4-4H5a4 4 0 0 0-4 4v2"/>
                    <circle cx="9" cy="7" r="4"/>
                  </svg>
                  {{ formatNumber(c.enrollCount) }}
                </span>
                <span v-if="c.price !== undefined" class="ic-course-price">
                  {{ c.isFree || !c.price ? 'Miễn phí' : formatPrice(c.price) }}
                </span>
              </div>
            </div>
          </router-link>
        </div>
      </div>
    </template>

    <!-- ── Fallback: chỉ có tên ── -->
    <div v-else class="ic-fallback">
      <div class="ic-avatar" :style="fallbackAvatarBg">
        <span class="ic-avatar-letter">{{ (instructorName || '?').charAt(0).toUpperCase() }}</span>
      </div>
      <div>
        <div class="ic-name">{{ instructorName || 'Chưa xác định' }}</div>
        <div class="ic-role">Giảng viên EduFlow</div>
      </div>
    </div>

  </div>
</template>

<script setup>
import { ref, computed, watch, onMounted } from 'vue'
import api from '../services/api'

const props = defineProps({
  instructorName: { type: String, default: '' },
  courseId:       { type: [Number, String], default: null },
})

// ── State ────────────────────────────────────────────────────────────────────
const instructor   = ref(null)
const otherCourses = ref([])
const loading      = ref(false)
const bioExpanded  = ref(false)

// ── Computed ─────────────────────────────────────────────────────────────────
const initials = computed(() => {
  const name = instructor.value?.fullName || instructor.value?.username || ''
  return name.split(' ').map(w => w[0]).slice(0, 2).join('').toUpperCase() || '?'
})

const GRADS = [
  'linear-gradient(135deg,#6366f1,#8b5cf6)',
  'linear-gradient(135deg,#0ea5e9,#2563eb)',
  'linear-gradient(135deg,#10b981,#059669)',
  'linear-gradient(135deg,#f59e0b,#d97706)',
  'linear-gradient(135deg,#ef4444,#dc2626)',
  'linear-gradient(135deg,#8b5cf6,#ec4899)',
]

const avatarBg = computed(() => {
  if (instructor.value?.avatarUrl) return {}
  const idx = (instructor.value?.id || 0) % GRADS.length
  return { background: GRADS[idx] }
})

const fallbackAvatarBg = computed(() => {
  const name = props.instructorName || ''
  let hash = 0
  for (let i = 0; i < name.length; i++) hash = name.charCodeAt(i) + ((hash << 5) - hash)
  return { background: GRADS[Math.abs(hash) % GRADS.length] }
})

const profileLink = computed(() =>
    instructor.value?.id ? `/instructor/${instructor.value.id}` : null
)

const isBioLong = computed(() => (instructor.value?.bio || '').length > 200)

function thumbGrad(id) {
  return { background: GRADS[(id || 0) % GRADS.length] }
}

const ICONS = ['🖥️','📐','🔬','📊','🎨','⚙️','🌐','📱','🤖','🧮']
function courseIcon(id) { return ICONS[(id || 0) % ICONS.length] }

// ── Helpers ───────────────────────────────────────────────────────────────────
function formatNumber(n) {
  if (!n) return '0'
  if (n >= 1000) return (n / 1000).toFixed(1).replace('.0', '') + 'k'
  return String(n)
}

function formatPrice(price) {
  return new Intl.NumberFormat('vi-VN', { style: 'currency', currency: 'VND' }).format(price)
}

// ── Data fetching ─────────────────────────────────────────────────────────────
async function fetchInstructor() {
  if (!props.instructorName) return
  loading.value = true
  try {
    // Lấy thông tin giảng viên theo username
    const r = await api.get(`/users/profile/${props.instructorName}`)
    instructor.value = r.data

    // Lấy các khóa học khác của giảng viên (loại trừ khóa hiện tại)
    const cr = await api.get(`/courses?instructor=${props.instructorName}&status=ACTIVE`)
    const all = Array.isArray(cr.data?.content) ? cr.data.content
        : Array.isArray(cr.data) ? cr.data : []
    otherCourses.value = all
        .filter(c => String(c.id) !== String(props.courseId))
        .slice(0, 4)
  } catch (e) {
    // Fallback — API chưa có endpoint này thì hiện null (sẽ dùng fallback UI)
    instructor.value = null
    console.warn('[InstructorCard] fetch failed:', e.message)
  } finally {
    loading.value = false
  }
}

onMounted(fetchInstructor)
watch(() => props.instructorName, fetchInstructor)
</script>

<style scoped>
.ic-root { width: 100%; }

/* ── Skeleton ── */
.sk { background: var(--border); border-radius: 8px; animation: shimmer 1.4s ease-in-out infinite; }
@keyframes shimmer { 0%,100%{opacity:1} 50%{opacity:.35} }
.ic-skeleton { display: flex; gap: .9rem; margin-bottom: .9rem; }
.sk-avatar { width: 64px; height: 64px; border-radius: 50%; flex-shrink: 0; }
.sk-info { flex: 1; display: flex; flex-direction: column; gap: .45rem; justify-content: center; }
.sk-name  { height: 16px; width: 160px; }
.sk-role  { height: 12px; width: 100px; }
.sk-stats { height: 12px; width: 220px; }
.sk-bio   { height: 13px; width: 100%; }

/* ── Header ── */
.ic-header { display: flex; align-items: flex-start; gap: .9rem; margin-bottom: .85rem; }

/* ── Avatar ── */
.ic-avatar {
  width: 64px; height: 64px; border-radius: 50%;
  flex-shrink: 0; display: flex; align-items: center; justify-content: center;
  overflow: hidden;
}
.ic-avatar-img { width: 100%; height: 100%; object-fit: cover; }
.ic-avatar-letter { font-size: 1.35rem; font-weight: 800; color: #fff; }

/* ── Info ── */
.ic-info { flex: 1; min-width: 0; }
.ic-name {
  font-size: .92rem; font-weight: 800; color: var(--accent);
  text-decoration: none; display: block; margin-bottom: .15rem;
}
.ic-name:not(a) { color: var(--text); }
a.ic-name:hover { text-decoration: underline; }
.ic-role { font-size: .74rem; color: var(--muted); margin-bottom: .5rem; }

/* ── Stats ── */
.ic-stats { display: flex; flex-wrap: wrap; gap: .35rem .9rem; }
.ic-stat {
  display: flex; align-items: center; gap: .3rem;
  font-size: .75rem; color: var(--text2);
}

/* ── Bio ── */
.ic-bio { margin-bottom: .9rem; }
.ic-bio-text {
  font-size: .84rem; color: var(--text2); line-height: 1.75;
  margin: 0; white-space: pre-line;
}
.ic-bio-text.clamped {
  display: -webkit-box;
  -webkit-line-clamp: 4;
  -webkit-box-orient: vertical;
  overflow: hidden;
}
.ic-bio-toggle {
  background: none; border: none; color: var(--accent);
  font-size: .78rem; font-weight: 700; cursor: pointer;
  padding: .25rem 0; font-family: inherit;
}
.ic-bio-toggle:hover { text-decoration: underline; }

/* ── Other courses ── */
.ic-other-courses { margin-top: .75rem; }
.ic-section-title {
  font-size: .78rem; font-weight: 800; color: var(--text);
  margin-bottom: .65rem; padding-bottom: .4rem;
  border-bottom: 1.5px solid var(--border);
}
.ic-courses-list { display: flex; flex-direction: column; gap: .55rem; }

.ic-course-card {
  display: flex; gap: .7rem; align-items: center;
  padding: .5rem; border-radius: 9px; text-decoration: none;
  border: 1px solid var(--border); background: var(--surface);
  transition: all .15s;
}
.ic-course-card:hover { border-color: var(--accent); background: var(--accent-light); }

.ic-course-thumb {
  width: 60px; height: 40px; border-radius: 6px;
  flex-shrink: 0; overflow: hidden;
}
.ic-course-img { width: 100%; height: 100%; object-fit: cover; }
.ic-course-thumb-placeholder {
  width: 100%; height: 100%;
  display: flex; align-items: center; justify-content: center;
  font-size: 1.1rem;
}

.ic-course-body { flex: 1; min-width: 0; }
.ic-course-title {
  font-size: .78rem; font-weight: 700; color: var(--text);
  display: -webkit-box; -webkit-line-clamp: 2;
  -webkit-box-orient: vertical; overflow: hidden;
  line-height: 1.35; margin-bottom: .25rem;
}
.ic-course-card:hover .ic-course-title { color: var(--accent); }
.ic-course-meta { display: flex; align-items: center; justify-content: space-between; gap: .5rem; }
.ic-course-students {
  display: inline-flex; align-items: center; gap: .25rem;
  font-size: .68rem; color: var(--muted);
}
.ic-course-price {
  font-size: .71rem; font-weight: 700;
  color: var(--accent);
}

/* ── Fallback ── */
.ic-fallback { display: flex; align-items: center; gap: .75rem; }
</style>