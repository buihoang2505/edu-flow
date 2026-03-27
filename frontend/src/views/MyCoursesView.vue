<template>
  <div class="page">

    <!-- ── PAGE HEADER ── -->
    <div class="page-header">
      <div class="ph-left">
        <h1>Khóa học của tôi</h1>
        <p>Theo dõi và tiếp tục hành trình học tập của bạn</p>
      </div>
      <div class="ph-right" v-if="!loading && enrollments.length">
        <div class="op-label">Tổng tiến độ</div>
        <div class="op-bar-wrap">
          <div class="op-bar-fill" :style="`width:${overallProgress}%`"></div>
        </div>
        <div class="op-pct">{{ overallProgress }}%</div>
      </div>
    </div>

    <!-- ── STAT CARDS ── -->
    <div class="stats-row">
      <div v-for="s in statCards" :key="s.label"
           :class="['stat-card', s.cls]"
           @click="s.filter && (statusFilter = s.filter)">
        <div class="sc-icon" v-html="s.svg"></div>
        <div class="sc-body">
          <div class="sc-num">
            <span v-if="!loading">{{ s.value }}</span>
            <div v-else class="sk sk-num"></div>
          </div>
          <div class="sc-label">{{ s.label }}</div>
        </div>
        <div v-if="!loading && s.bar !== undefined" class="sc-mini-bar">
          <div class="sc-mini-fill" :style="`width:${s.bar}%;background:${s.barColor}`"></div>
        </div>
      </div>
    </div>

    <!-- ── FILTER BAR ── -->
    <div class="filter-bar">
      <div class="search-wrap">
        <svg class="search-icon" width="14" height="14" fill="none" stroke="currentColor" stroke-width="2" viewBox="0 0 24 24"><circle cx="11" cy="11" r="8"/><line x1="21" y1="21" x2="16.65" y2="16.65"/></svg>
        <input v-model="keyword" placeholder="Tìm theo tên, giảng viên..." class="search-input"/>
        <button v-if="keyword" class="search-clear" @click="keyword=''">✕</button>
      </div>

      <div class="filter-tabs">
        <button v-for="f in filterOptions" :key="f.val"
                :class="['filter-tab', { active: statusFilter===f.val }]"
                @click="statusFilter=f.val">
          <span class="ft-dot" :style="`background:${f.color}`"></span>
          {{ f.label }}
          <span class="ft-count">{{ f.count }}</span>
        </button>
      </div>

      <select v-model="sortBy" class="sort-select">
        <option value="date_desc">Mới đăng ký</option>
        <option value="date_asc">Cũ nhất</option>
        <option value="progress_desc">Tiến độ cao nhất</option>
        <option value="progress_asc">Tiến độ thấp nhất</option>
        <option value="title_asc">Tên A→Z</option>
      </select>
    </div>

    <!-- ── CONTENT ── -->
    <div class="content-panel">

      <!-- SKELETON -->
      <div v-if="loading" class="enroll-grid">
        <div v-for="i in 4" :key="i" class="enroll-card sk-card">
          <div class="sk sk-banner"></div>
          <div class="sk-body-pad">
            <div class="sk sk-title" style="width:70%;margin-bottom:.4rem"></div>
            <div class="sk sk-sub" style="width:45%;margin-bottom:.8rem"></div>
            <div class="sk sk-prog"></div>
            <div class="sk-footer" style="margin-top:.8rem">
              <div class="sk sk-btns"></div>
            </div>
          </div>
        </div>
      </div>

      <!-- EMPTY: chưa đăng ký -->
      <div v-else-if="!enrollments.length" class="empty-state">
        <div class="es-visual">
          <div class="es-orb es-orb1"></div>
          <div class="es-orb es-orb2"></div>
          <div class="es-icon-wrap">
            <svg width="48" height="48" fill="none" stroke="var(--accent)" stroke-width="1.5" viewBox="0 0 24 24">
              <path d="M22 10v6M2 10l10-5 10 5-10 5z"/><path d="M6 12v5c3.33 1.33 8.67 1.33 12 0v-5"/>
            </svg>
          </div>
        </div>
        <h2 class="es-title">Bắt đầu hành trình học tập</h2>
        <p class="es-sub">Bạn chưa đăng ký khóa học nào. Hãy khám phá hàng trăm khóa học chất lượng và bắt đầu ngay hôm nay!</p>
        <router-link to="/courses" class="btn btn-accent btn-lg">
          <svg width="16" height="16" fill="none" stroke="currentColor" stroke-width="2.5" viewBox="0 0 24 24"><circle cx="11" cy="11" r="8"/><line x1="21" y1="21" x2="16.65" y2="16.65"/></svg>
          Khám phá khóa học
        </router-link>
        <div class="es-features">
          <div class="esf-item">
            <svg width="14" height="14" fill="none" stroke="currentColor" stroke-width="2" viewBox="0 0 24 24"><path d="M4 19.5A2.5 2.5 0 0 1 6.5 17H20"/><path d="M6.5 2H20v20H6.5A2.5 2.5 0 0 1 4 19.5v-15A2.5 2.5 0 0 1 6.5 2z"/></svg>
            500+ khóa học
          </div>
          <div class="esf-item">
            <svg width="14" height="14" fill="none" stroke="currentColor" stroke-width="2" viewBox="0 0 24 24"><circle cx="12" cy="8" r="6"/><path d="M15.477 12.89L17 22l-5-3-5 3 1.523-9.11"/></svg>
            Chứng chỉ uy tín
          </div>
          <div class="esf-item">
            <svg width="14" height="14" fill="none" stroke="currentColor" stroke-width="2" viewBox="0 0 24 24"><rect x="5" y="2" width="14" height="20" rx="2"/><line x1="12" y1="18" x2="12.01" y2="18"/></svg>
            Học mọi lúc, mọi nơi
          </div>
        </div>
      </div>

      <!-- EMPTY: filter không có kết quả -->
      <div v-else-if="!filteredEnrollments.length" class="empty-filter">
        <div class="ef-icon">🔍</div>
        <p class="ef-title">Không tìm thấy kết quả</p>
        <p class="ef-sub">Thử thay đổi bộ lọc hoặc từ khóa tìm kiếm</p>
        <button class="btn btn-ghost" @click="resetFilters">↺ Xóa bộ lọc</button>
      </div>

      <!-- GRID -->
      <div v-else>
        <div class="enroll-grid">
          <div v-for="e in pagedEnrollments" :key="e.id"
               :class="['enroll-card', { 'card-done': prog(e).courseCompleted }]">

            <!-- Banner -->
            <div class="ec-banner" :style="!e.course?.thumbnail ? `background:${courseBannerGradient(e)}` : ''">
              <img v-if="e.course?.thumbnail" :src="e.course.thumbnail" class="ec-banner-img" alt=""/>
              <div v-else class="ec-banner-fallback">
                <span class="ec-banner-initial">{{ (e.course?.title || 'K').charAt(0).toUpperCase() }}</span>
                <span class="ec-banner-title">{{ e.course?.title || 'Khóa học' }}</span>
              </div>
              <span :class="['ec-status-chip', statusBadge(e)]">{{ statusLabel(e) }}</span>
              <span v-if="prog(e).courseCompleted" class="ec-done-badge">
                <svg width="10" height="10" fill="none" stroke="#fff" stroke-width="3" viewBox="0 0 24 24"><polyline points="20 6 9 17 4 12"/></svg>
              </span>
            </div>

            <!-- Body -->
            <div class="ec-body">
              <h3 class="ec-title">{{ e.course?.title || 'Khóa học' }}</h3>
              <div class="ec-meta">
                <span>{{ e.course?.instructor || '—' }}</span>
                <span class="sep">·</span>
                <span>{{ e.course?.credits || 0 }} TC</span>
              </div>

              <!-- Progress -->
              <div class="progress-section">
                <div class="ps-header">
                  <div>
                    <span class="ps-done">{{ prog(e).completedLessons }}</span>
                    <span class="ps-total">/{{ prog(e).totalLessons }} bài</span>
                  </div>
                  <span class="ps-pct" :class="{'pct-done': prog(e).courseCompleted}">{{ prog(e).percentage }}%</span>
                </div>
                <div class="progress-track">
                  <div class="progress-fill"
                       :class="{'fill-done': prog(e).courseCompleted}"
                       :style="`width:${prog(e).percentage}%`"></div>
                </div>
                <div class="ps-footer">
                  <span v-if="prog(e).courseCompleted"         class="chip chip-done">Hoàn thành</span>
                  <span v-else-if="prog(e).percentage >= 80"   class="chip chip-almost">Sắp xong</span>
                  <span v-else-if="prog(e).percentage > 0"     class="chip chip-progress">Đang học</span>
                  <span v-else                                  class="chip chip-new">Chưa học</span>
                  <span class="ps-date">{{ fmt(e.enrolledAt) }}</span>
                </div>
              </div>

              <!-- Footer -->
              <div class="ec-footer">
                <router-link :to="`/courses/${e.course?.id}`"
                             :class="['btn-continue', { 'btn-continue-done': prog(e).courseCompleted }]">
                  <svg v-if="!prog(e).courseCompleted" width="12" height="12" fill="currentColor" viewBox="0 0 24 24"><polygon points="5 3 19 12 5 21 5 3"/></svg>
                  <svg v-else width="12" height="12" fill="none" stroke="currentColor" stroke-width="2.5" viewBox="0 0 24 24"><path d="M1 12s4-8 11-8 11 8 11 8-4 8-11 8-11-8-11-8z"/><circle cx="12" cy="12" r="3"/></svg>
                  {{ prog(e).courseCompleted ? 'Xem lại' : prog(e).percentage > 0 ? 'Tiếp tục học' : 'Bắt đầu học' }}
                </router-link>
                <button @click="unenroll(e)" class="btn-unenroll" title="Hủy đăng ký">
                  <svg width="13" height="13" fill="none" stroke="currentColor" stroke-width="2" viewBox="0 0 24 24"><polyline points="3 6 5 6 21 6"/><path d="M19 6l-1 14H6L5 6"/><path d="M10 11v6M14 11v6"/></svg>
                </button>
              </div>
            </div>
          </div>
        </div>

        <div v-if="totalPages > 1" class="pagination">
          <button class="pg-btn" :disabled="page===1" @click="page--">‹</button>
          <button v-for="p in pageNumbers" :key="p"
                  :class="['pg-btn', { active: p===page, ellipsis: p==='...' }]"
                  :disabled="p==='...'"
                  @click="p !== '...' && (page=p)">{{ p }}</button>
          <button class="pg-btn" :disabled="page===totalPages" @click="page++">›</button>
        </div>
      </div>
    </div>

    <div v-if="toast" :class="['toast', toast.type]">{{ toast.msg }}</div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, watch } from 'vue'
import api from '../services/api'
import { useAuthStore } from '../stores/auth'

const auth = useAuthStore()
const enrollments  = ref([])
const progressMap  = ref({})
const loading      = ref(true)
const toast        = ref(null)
const keyword      = ref('')
const statusFilter = ref('ALL')
const sortBy       = ref('date_desc')
const page         = ref(1)
const PAGE_SIZE    = 6

const prog = e => progressMap.value[e.course?.id] ?? { percentage:0, completedLessons:0, totalLessons:0, courseCompleted:false }

const bannerGradients = [
  'linear-gradient(135deg,#1d4ed8,#6366f1)',
  'linear-gradient(135deg,#7c3aed,#a855f7)',
  'linear-gradient(135deg,#059669,#10b981)',
  'linear-gradient(135deg,#d97706,#f59e0b)',
  'linear-gradient(135deg,#dc2626,#f87171)',
  'linear-gradient(135deg,#0891b2,#06b6d4)',
  'linear-gradient(135deg,#db2777,#ec4899)',
  'linear-gradient(135deg,#65a30d,#84cc16)',
  'linear-gradient(135deg,#ea580c,#f97316)',
  'linear-gradient(135deg,#4f46e5,#818cf8)',
]
const courseBannerGradient = e => bannerGradients[(e.course?.id || 0) % bannerGradients.length]
const fmt         = dt => dt ? new Date(dt).toLocaleDateString('vi-VN') : '—'

const statusLabel = e => {
  if (prog(e).courseCompleted) return 'Hoàn thành'
  if (prog(e).percentage > 0)  return 'Đang học'
  return 'Chưa học'
}
const statusBadge = e => {
  if (prog(e).courseCompleted) return 'badge-green'
  if (prog(e).percentage > 0)  return 'badge-blue'
  return 'badge-gray'
}

const completedCount  = computed(() => enrollments.value.filter(e => prog(e).courseCompleted).length)
const inProgressCount = computed(() => enrollments.value.filter(e => !prog(e).courseCompleted && prog(e).percentage > 0).length)
const newCount        = computed(() => enrollments.value.filter(e => prog(e).percentage === 0).length)

const overallProgress = computed(() => {
  if (!enrollments.value.length) return 0
  return Math.round(enrollments.value.reduce((s, e) => s + prog(e).percentage, 0) / enrollments.value.length)
})

const filterOptions = computed(() => [
  { val:'ALL',       color:'var(--muted)',   label:'Tất cả',     count: enrollments.value.length },
  { val:'ACTIVE',    color:'var(--accent)',  label:'Đang học',   count: inProgressCount.value },
  { val:'COMPLETED', color:'var(--green)',   label:'Hoàn thành', count: completedCount.value },
  { val:'NEW',       color:'var(--purple)',  label:'Chưa học',   count: newCount.value },
])

const svgBook   = `<svg width="20" height="20" fill="none" stroke="currentColor" stroke-width="1.8" viewBox="0 0 24 24"><path d="M4 19.5A2.5 2.5 0 0 1 6.5 17H20"/><path d="M6.5 2H20v20H6.5A2.5 2.5 0 0 1 4 19.5v-15A2.5 2.5 0 0 1 6.5 2z"/></svg>`
const svgCheck  = `<svg width="20" height="20" fill="none" stroke="currentColor" stroke-width="2" viewBox="0 0 24 24"><circle cx="12" cy="12" r="10"/><polyline points="9 12 11 14 15 10"/></svg>`
const svgPlay   = `<svg width="20" height="20" fill="none" stroke="currentColor" stroke-width="2" viewBox="0 0 24 24"><circle cx="12" cy="12" r="10"/><polygon points="10 8 16 12 10 16 10 8" fill="currentColor" stroke="none"/></svg>`
const svgTrend  = `<svg width="20" height="20" fill="none" stroke="currentColor" stroke-width="2" viewBox="0 0 24 24"><polyline points="23 6 13.5 15.5 8.5 10.5 1 18"/><polyline points="17 6 23 6 23 12"/></svg>`

const statCards = computed(() => [
  { svg:svgBook,  label:'Tổng khóa học', value: enrollments.value.length,  cls:'sc-total',    filter:null },
  { svg:svgCheck, label:'Hoàn thành',    value: completedCount.value,       cls:'sc-done',     filter:'COMPLETED',
    bar: enrollments.value.length ? completedCount.value/enrollments.value.length*100 : 0, barColor:'var(--green)' },
  { svg:svgPlay,  label:'Đang học',      value: inProgressCount.value,      cls:'sc-active',   filter:'ACTIVE',
    bar: enrollments.value.length ? inProgressCount.value/enrollments.value.length*100 : 0, barColor:'var(--accent)' },
  { svg:svgTrend, label:'Tiến độ TB',    value: overallProgress.value+'%',  cls:'sc-avg',      filter:null,
    bar: overallProgress.value, barColor: overallProgress.value>=80?'var(--green)':overallProgress.value>=50?'var(--accent)':'var(--yellow)' },
])

function resetFilters() { keyword.value=''; statusFilter.value='ALL'; sortBy.value='date_desc'; page.value=1 }
watch([keyword, statusFilter, sortBy], () => { page.value=1 })

const filteredEnrollments = computed(() => {
  let list = [...enrollments.value]
  if      (statusFilter.value === 'COMPLETED') list = list.filter(e => prog(e).courseCompleted)
  else if (statusFilter.value === 'ACTIVE')    list = list.filter(e => !prog(e).courseCompleted && prog(e).percentage > 0)
  else if (statusFilter.value === 'NEW')       list = list.filter(e => prog(e).percentage === 0)
  const kw = keyword.value.trim().toLowerCase()
  if (kw) list = list.filter(e => e.course?.title?.toLowerCase().includes(kw) || e.course?.instructor?.toLowerCase().includes(kw))
  if (sortBy.value === 'date_desc')     list.sort((a,b) => new Date(b.enrolledAt)-new Date(a.enrolledAt))
  if (sortBy.value === 'date_asc')      list.sort((a,b) => new Date(a.enrolledAt)-new Date(b.enrolledAt))
  if (sortBy.value === 'progress_desc') list.sort((a,b) => prog(b).percentage-prog(a).percentage)
  if (sortBy.value === 'progress_asc')  list.sort((a,b) => prog(a).percentage-prog(b).percentage)
  if (sortBy.value === 'title_asc')     list.sort((a,b) => (a.course?.title||'').localeCompare(b.course?.title||''))
  return list
})

const totalPages       = computed(() => Math.ceil(filteredEnrollments.value.length / PAGE_SIZE))
const pagedEnrollments = computed(() => filteredEnrollments.value.slice((page.value-1)*PAGE_SIZE, page.value*PAGE_SIZE))
const pageNumbers = computed(() => {
  const total=totalPages.value, cur=page.value
  if (total<=7) return Array.from({length:total},(_,i)=>i+1)
  const pages=[1]
  if (cur>3) pages.push('...')
  for(let i=Math.max(2,cur-1);i<=Math.min(total-1,cur+1);i++) pages.push(i)
  if(cur<total-2) pages.push('...')
  pages.push(total)
  return pages
})

function showToast(msg, type='success') { toast.value={msg,type}; setTimeout(()=>toast.value=null,3000) }

async function loadProgress(courseId) {
  try { const r = await api.get(`/progress?courseId=${courseId}`); progressMap.value[courseId]=r.data } catch {}
}

async function load() {
  loading.value=true
  try {
    const r = await api.get(`/enrollments/user/${auth.user?.id}`)
    enrollments.value = r.data
    await Promise.all(enrollments.value.filter(e=>e.course?.id).map(e=>loadProgress(e.course.id)))
  } catch(e){ console.error(e) }
  finally { loading.value=false }
}

async function unenroll(e) {
  if (!confirm('Bạn có chắc muốn hủy đăng ký?\n⚠️ Toàn bộ tiến độ học tập và điểm quiz sẽ bị xóa!')) return
  try {
    await api.delete(`/enrollments/unenroll?courseId=${e.course?.id}`)
    enrollments.value = enrollments.value.filter(en => en.id !== e.id)
    showToast('Đã hủy đăng ký!')
  } catch (err) { showToast(err.response?.data?.error || 'Hủy thất bại!', 'error') }
}

onMounted(load)
</script>

<style scoped>
.page { padding:2rem 2.5rem; max-width:1280px; margin:0 auto; }
@media(max-width:600px) { .page { padding:1rem; } }

/* ── HEADER ── */
.page-header { display:flex; justify-content:space-between; align-items:center; margin-bottom:1.4rem; gap:1rem; flex-wrap:wrap; padding-bottom:1rem; border-bottom:1px solid var(--border); }
.ph-left h1 { font-size:1.45rem; font-weight:800; margin-bottom:.25rem; color:var(--text); }
.ph-left p  { color:var(--muted); font-size:.84rem; }
.ph-right { display:flex; align-items:center; gap:.75rem; background:var(--surface); border:1px solid var(--border); border-radius:4px; padding:.75rem 1.2rem; min-width:220px; }
.op-label { font-size:.72rem; color:var(--muted); font-weight:600; white-space:nowrap; }
.op-bar-wrap { flex:1; height:5px; background:var(--border); border-radius:100px; overflow:hidden; min-width:80px; }
.op-bar-fill { height:100%; background:var(--accent); border-radius:100px; transition:width .9s ease; }
.op-pct { font-size:.88rem; font-weight:800; color:var(--accent); min-width:36px; text-align:right; }

/* ── STATS ── */
.stats-row { display:grid; grid-template-columns:repeat(4,1fr); gap:.75rem; margin-bottom:1.25rem; }
@media(max-width:700px) { .stats-row { grid-template-columns:repeat(2,1fr); } }
.stat-card { background:var(--surface); border:1px solid var(--border); border-radius:4px; padding:1rem 1.2rem; display:flex; align-items:center; gap:.85rem; cursor:pointer; transition:border-color .15s, box-shadow .15s, transform .15s; position:relative; overflow:hidden; }
.stat-card:hover { border-color:var(--accent); box-shadow:0 4px 16px rgba(86,36,208,.08); transform:translateY(-1px); }
.sc-icon { width:38px; height:38px; border-radius:4px; background:var(--surface2); border:1px solid var(--border); display:flex; align-items:center; justify-content:center; flex-shrink:0; color:var(--muted); }
.sc-body { flex:1; min-width:0; }
.sc-num  { font-size:1.5rem; font-weight:800; line-height:1; color:var(--text); min-height:26px; }
.sc-label { font-size:.71rem; color:var(--muted); margin-top:.25rem; font-weight:500; }
.sc-done   .sc-num { color:var(--green); }
.sc-active .sc-num { color:var(--accent); }
.sc-avg    .sc-num { color:var(--purple); }
.sc-done   .sc-icon { color:var(--green);  background:var(--green-light);   border-color:rgba(27,173,78,.2); }
.sc-active .sc-icon { color:var(--accent); background:var(--accent-light);  border-color:rgba(86,36,208,.2); }
.sc-avg    .sc-icon { color:var(--purple); background:var(--purple-light);  border-color:rgba(124,58,237,.2); }
.sc-mini-bar { position:absolute; bottom:0; left:0; right:0; height:3px; background:var(--border); }
.sc-mini-fill { height:100%; transition:width .9s ease; }
.sk-num { width:40px; height:26px; border-radius:4px; }

/* ── FILTER BAR ── */
.filter-bar { display:flex; align-items:center; gap:.7rem; flex-wrap:wrap; margin-bottom:1.25rem; background:var(--surface); border:1px solid var(--border); border-radius:4px; padding:.7rem 1rem; }
.search-wrap { position:relative; flex:1; min-width:180px; max-width:260px; }
.search-icon { position:absolute; left:.75rem; top:50%; transform:translateY(-50%); color:var(--muted); pointer-events:none; }
.search-input { width:100%; padding:.42rem 1.9rem .42rem 2.1rem; background:var(--surface2); border:1px solid var(--border); border-radius:4px; color:var(--text); font-size:.82rem; outline:none; font-family:inherit; transition:border-color .15s; box-sizing:border-box; }
.search-input:focus { border-color:var(--accent); box-shadow:0 0 0 3px var(--accent-light); }
.search-input::placeholder { color:var(--muted); }
.search-clear { position:absolute; right:.5rem; top:50%; transform:translateY(-50%); background:none; border:none; color:var(--muted); cursor:pointer; font-size:.75rem; padding:0; }
.filter-tabs { display:flex; gap:.25rem; flex-wrap:wrap; }
.filter-tab { display:flex; align-items:center; gap:.3rem; padding:.35rem .72rem; border-radius:4px; border:1px solid transparent; background:transparent; color:var(--muted); font-size:.76rem; font-weight:600; cursor:pointer; font-family:inherit; transition:all .15s; }
.filter-tab:hover { background:var(--surface2); color:var(--text2); border-color:var(--border); }
.filter-tab.active { background:var(--accent); color:#fff; border-color:var(--accent); }
.ft-dot { width:6px; height:6px; border-radius:50%; flex-shrink:0; }
.ft-count { font-size:.67rem; font-weight:700; padding:.05rem .38rem; border-radius:100px; background:rgba(0,0,0,.1); }
.filter-tab.active .ft-count { background:rgba(255,255,255,.25); }
.sort-select { padding:.38rem .75rem; border-radius:4px; border:1px solid var(--border); background:var(--surface2); color:var(--text); font-size:.79rem; cursor:pointer; font-family:inherit; outline:none; }
.sort-select option { background:var(--surface); }

/* ── CONTENT ── */
.content-panel { min-height:320px; }

/* ── EMPTY STATE ── */
.empty-state { display:flex; flex-direction:column; align-items:center; padding:3.5rem 2rem 2.5rem; text-align:center; gap:.7rem; }
.es-visual { position:relative; width:100px; height:100px; margin-bottom:1.2rem; }
.es-orb { position:absolute; border-radius:50%; }
.es-orb1 { inset:0; background:rgba(86,36,208,.06); }
.es-orb2 { top:12px; left:12px; right:12px; bottom:12px; background:rgba(86,36,208,.04); }
.es-icon-wrap { position:absolute; inset:0; display:flex; align-items:center; justify-content:center; background:var(--surface); border:1px solid var(--border); border-radius:50%; }
.es-title { font-size:1.15rem; font-weight:800; color:var(--text); }
.es-sub   { font-size:.86rem; color:var(--muted); line-height:1.65; max-width:380px; margin-bottom:.5rem; }
.es-features { display:flex; gap:1.8rem; flex-wrap:wrap; justify-content:center; margin-top:1.5rem; }
.esf-item { display:flex; align-items:center; gap:.4rem; font-size:.8rem; color:var(--muted); }

.empty-filter { display:flex; flex-direction:column; align-items:center; padding:3rem 2rem; text-align:center; gap:.5rem; }
.ef-icon  { font-size:2.5rem; opacity:.4; }
.ef-title { font-size:.95rem; font-weight:700; color:var(--text); }
.ef-sub   { font-size:.82rem; color:var(--muted); margin-bottom:.4rem; }

/* ── GRID ── */
.enroll-grid { display:grid; grid-template-columns:repeat(auto-fill, minmax(300px,1fr)); gap:1rem; }
@media(max-width:720px) { .enroll-grid { grid-template-columns:1fr; } }

/* ── CARD ── */
.enroll-card { background:var(--surface); border:1px solid var(--border); border-radius:4px; display:flex; flex-direction:column; transition:border-color .18s, box-shadow .18s, transform .18s; overflow:hidden; }
.enroll-card:hover { border-color:var(--accent); transform:translateY(-2px); box-shadow:0 4px 20px rgba(86,36,208,.1); }
.card-done { border-color:rgba(27,173,78,.3); }
.card-done:hover { border-color:var(--green); box-shadow:0 4px 20px rgba(27,173,78,.1); }

/* Banner */
.ec-banner { position:relative; height:110px; overflow:hidden; flex-shrink:0; }
.ec-banner-img { width:100%; height:100%; object-fit:cover; display:block; }
.ec-banner-fallback { width:100%; height:100%; display:flex; flex-direction:column; align-items:center; justify-content:center; gap:.4rem; }
.ec-banner-initial { font-size:2rem; font-weight:900; color:rgba(255,255,255,.9); line-height:1; }
.ec-banner-title { font-size:.7rem; font-weight:600; color:rgba(255,255,255,.6); max-width:80%; text-align:center; white-space:nowrap; overflow:hidden; text-overflow:ellipsis; }
.ec-status-chip { position:absolute; top:.6rem; right:.6rem; font-size:.62rem; font-weight:700; padding:.18rem .55rem; border-radius:4px; background:rgba(0,0,0,.5); color:#fff; backdrop-filter:blur(4px); }
.ec-done-badge { position:absolute; top:.6rem; left:.6rem; width:22px; height:22px; border-radius:50%; background:var(--green); display:flex; align-items:center; justify-content:center; }

/* Body */
.ec-body { display:flex; flex-direction:column; gap:.7rem; padding:1rem 1.1rem; flex:1; }
.ec-title { font-size:.88rem; font-weight:700; color:var(--text); white-space:nowrap; overflow:hidden; text-overflow:ellipsis; }
.ec-meta  { font-size:.73rem; color:var(--muted); display:flex; align-items:center; gap:.3rem; }
.sep { opacity:.4; }

.progress-section { display:flex; flex-direction:column; gap:.35rem; }
.ps-header { display:flex; justify-content:space-between; align-items:baseline; }
.ps-done  { font-size:.97rem; font-weight:800; color:var(--text); }
.ps-total { font-size:.73rem; color:var(--muted); }
.ps-pct   { font-size:.8rem; font-weight:800; color:var(--accent); }
.ps-pct.pct-done { color:var(--green); }
.progress-track { height:6px; background:var(--surface2); border:1px solid var(--border); border-radius:100px; overflow:hidden; }
.progress-fill { height:100%; background:var(--accent); border-radius:100px; transition:width .9s cubic-bezier(.4,0,.2,1); min-width:2px; }
.progress-fill.fill-done { background:var(--green); }
.ps-footer { display:flex; justify-content:space-between; align-items:center; }
.ps-date   { font-size:.69rem; color:var(--muted); }

.chip { font-size:.67rem; font-weight:700; padding:.16rem .55rem; border-radius:4px; }
.chip-done     { background:var(--green-light);   color:var(--green);   border:1px solid rgba(27,173,78,.25); }
.chip-almost   { background:var(--yellow-light);  color:var(--yellow);  border:1px solid rgba(244,160,33,.3); }
.chip-progress { background:var(--accent-light);  color:var(--accent);  border:1px solid rgba(86,36,208,.2); }
.chip-new      { background:var(--purple-light);  color:var(--purple);  border:1px solid rgba(124,58,237,.2); }

.ec-footer { display:flex; align-items:center; gap:.5rem; }
.btn-continue { flex:1; display:inline-flex; align-items:center; justify-content:center; gap:.45rem; padding:.52rem 1rem; border-radius:4px; border:none; background:var(--accent); color:#fff; font-size:.82rem; font-weight:700; cursor:pointer; font-family:inherit; transition:all .15s; text-decoration:none; }
.btn-continue:hover { background:var(--accent-dark); transform:translateY(-1px); box-shadow:0 4px 12px rgba(86,36,208,.3); }
.btn-continue-done { background:var(--surface); color:var(--text2); border:1px solid var(--border); }
.btn-continue-done:hover { border-color:var(--accent); color:var(--accent); background:var(--accent-light); transform:none; box-shadow:none; }
.btn-unenroll { width:34px; height:34px; border-radius:4px; border:1px solid var(--border); background:none; color:var(--muted); cursor:pointer; display:flex; align-items:center; justify-content:center; flex-shrink:0; transition:all .15s; }
.btn-unenroll:hover { border-color:var(--red); color:var(--red); background:var(--red-light); }

.badge { font-size:.63rem; font-weight:700; padding:.15rem .5rem; border-radius:4px; flex-shrink:0; white-space:nowrap; }
.badge-green { background:var(--green-light);   color:var(--green);   border:1px solid rgba(27,173,78,.25); }
.badge-blue  { background:var(--accent-light);  color:var(--accent);  border:1px solid rgba(86,36,208,.2); }
.badge-gray  { background:var(--surface2); color:var(--muted); border:1px solid var(--border); }

.btn { display:inline-flex; align-items:center; gap:.4rem; padding:.52rem 1.1rem; border-radius:4px; font-size:.85rem; font-weight:600; cursor:pointer; border:none; transition:all .15s; font-family:inherit; text-decoration:none; white-space:nowrap; }
.btn-lg { padding:.65rem 1.5rem; font-size:.9rem; }
.btn-accent { background:var(--accent); color:#fff; }
.btn-accent:hover { background:var(--accent-dark); transform:translateY(-1px); box-shadow:0 4px 12px rgba(86,36,208,.3); }
.btn-ghost { background:var(--surface); color:var(--text2); border:1px solid var(--border); }
.btn-ghost:hover { border-color:var(--accent); color:var(--accent); }

.pagination { display:flex; justify-content:center; align-items:center; gap:.3rem; margin-top:1.4rem; flex-wrap:wrap; }
.pg-btn { min-width:34px; height:34px; padding:0 .4rem; border-radius:4px; border:1px solid var(--border); background:var(--surface); color:var(--text2); font-size:.8rem; font-weight:600; cursor:pointer; font-family:inherit; transition:all .15s; display:flex; align-items:center; justify-content:center; }
.pg-btn:hover:not(:disabled):not(.ellipsis) { border-color:var(--accent); color:var(--accent); background:var(--accent-light); }
.pg-btn.active { background:var(--accent); color:#fff; border-color:var(--accent); }
.pg-btn:disabled { opacity:.4; cursor:not-allowed; }
.pg-btn.ellipsis { cursor:default; border-color:transparent; background:none; }

.sk { background:var(--surface2); animation:shimmer 1.4s ease-in-out infinite; border-radius:4px; }
@keyframes shimmer { 0%,100%{opacity:1} 50%{opacity:.4} }
.sk-banner { width:100%; height:110px; border-radius:0; }
.sk-body-pad { padding:1rem 1.1rem; display:flex; flex-direction:column; gap:.4rem; }
.sk-title { height:14px; }
.sk-sub   { height:12px; }
.sk-prog  { width:100%; height:6px; border-radius:100px; }
.sk-btns  { width:130px; height:30px; border-radius:4px; }
.sk-card  { pointer-events:none; }
.sk-footer { display:flex; justify-content:flex-end; }

.toast { position:fixed; bottom:2rem; right:2rem; padding:.72rem 1.1rem; border-radius:4px; font-size:.84rem; font-weight:600; z-index:999; animation:toastIn .25s ease; border:1px solid; box-shadow:var(--shadow); }
.toast.success { background:var(--green-light); color:var(--green); border-color:rgba(27,173,78,.3); }
.toast.error   { background:var(--red-light);   color:var(--red);   border-color:rgba(220,38,38,.3); }
@keyframes toastIn { from{transform:translateX(110%);opacity:0} to{transform:translateX(0);opacity:1} }

@media(max-width:480px) {
  .filter-bar { flex-direction:column; align-items:stretch; }
  .search-wrap { max-width:100%; }
  .filter-tabs { justify-content:center; }
  .ph-right { display:none; }
}
</style>