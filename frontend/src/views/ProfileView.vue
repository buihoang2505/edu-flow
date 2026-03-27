<template>
  <div class="ud-profile-page">

    <!-- ── Page Header ── -->
    <div class="ud-page-header">
      <h1>Hồ sơ công khai</h1>
      <p>Thêm thông tin về bản thân bạn</p>
    </div>

    <div class="ud-profile-layout">

      <!-- ── LEFT SIDEBAR ── -->
      <aside class="ud-sidebar">

        <!-- Avatar card -->
        <div class="ud-avatar-card">
          <div class="ud-avatar-wrap">
            <img v-if="avatarUrl" :src="avatarUrl" class="ud-avatar-img"
                 alt="avatar" @click="showLightbox=true" title="Xem ảnh"/>
            <div v-else class="ud-avatar-initials">{{ initials }}</div>

            <label class="ud-avatar-btn" title="Đổi ảnh đại diện">
              <input type="file" accept="image/jpeg,image/png,image/webp"
                     style="display:none" @change="onAvatarChange"/>
              <svg width="13" height="13" fill="none" stroke="currentColor"
                   stroke-width="2.5" viewBox="0 0 24 24">
                <path d="M21 15v4a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-4"/>
                <polyline points="17 8 12 3 7 8"/>
                <line x1="12" y1="3" x2="12" y2="15"/>
              </svg>
              <span>Thay đổi ảnh</span>
            </label>

            <div v-if="uploadingAvatar" class="ud-avatar-overlay">
              <div class="ud-spinner-ring"></div>
            </div>
          </div>

          <div v-if="avatarMsg" :class="['ud-av-msg', avatarMsg.type]">
            {{ avatarMsg.text }}
          </div>

          <div class="ud-user-info">
            <div class="ud-user-name">{{ auth.user?.fullName || auth.user?.username }}</div>
            <span :class="['ud-role-pill', auth.isAdmin?'admin':auth.effectiveRole==='INSTRUCTOR'?'instructor':'student']">
              {{ auth.isAdmin ? '⚙️ Admin' : auth.effectiveRole === 'INSTRUCTOR' ? '👨‍🏫 Giảng viên' : '🎓 Học viên' }}
            </span>
            <div class="ud-user-email">{{ auth.user?.email || '—' }}</div>
          </div>
        </div>

        <!-- Stats -->
        <div class="ud-stats-card">
          <div class="ud-stats-title">Thống kê</div>
          <template v-if="loadingStats">
            <div v-for="i in 3" :key="i" class="ud-sk-row"></div>
          </template>
          <template v-else-if="auth.isInstructor">
            <div class="ud-stat-row">
              <span class="ud-stat-label">Khóa học</span>
              <span class="ud-stat-val purple">{{ myStats.totalCourses }}</span>
            </div>
            <div class="ud-stat-row">
              <span class="ud-stat-label">Đang hoạt động</span>
              <span class="ud-stat-val green">{{ myStats.activeCourses }}</span>
            </div>
            <div class="ud-stat-row">
              <span class="ud-stat-label">Học viên</span>
              <span class="ud-stat-val accent">{{ myStats.totalStudents }}</span>
            </div>
          </template>
          <template v-else>
            <div class="ud-stat-row">
              <span class="ud-stat-label">Khóa đã học</span>
              <span class="ud-stat-val accent">{{ myStats.totalEnrolled }}</span>
            </div>
            <div class="ud-stat-row">
              <span class="ud-stat-label">Hoàn thành</span>
              <span class="ud-stat-val green">{{ myStats.completed }}</span>
            </div>
            <div class="ud-stat-row">
              <span class="ud-stat-label">Điểm trung bình</span>
              <span class="ud-stat-val purple">{{ myStats.avgScore || '—' }}</span>
            </div>
          </template>
        </div>

        <!-- Nav links -->
        <nav class="ud-side-nav">
          <button :class="['ud-nav-item', {active: tab==='info'}]" @click="tab='info'">
            <svg width="16" height="16" fill="none" stroke="currentColor" stroke-width="2" viewBox="0 0 24 24">
              <path d="M20 21v-2a4 4 0 0 0-4-4H8a4 4 0 0 0-4 4v2"/><circle cx="12" cy="7" r="4"/>
            </svg>
            Hồ sơ
          </button>
          <button :class="['ud-nav-item', {active: tab==='password'}]" @click="tab='password'">
            <svg width="16" height="16" fill="none" stroke="currentColor" stroke-width="2" viewBox="0 0 24 24">
              <rect x="3" y="11" width="18" height="11" rx="2"/><path d="M7 11V7a5 5 0 0 1 10 0v4"/>
            </svg>
            Bảo mật tài khoản
          </button>
        </nav>
      </aside>

      <!-- ── RIGHT MAIN PANEL ── -->
      <main class="ud-main">

        <!-- ── TAB: HỒ SƠ ── -->
        <div v-show="tab==='info'" class="ud-section">
          <div class="ud-section-header">
            <h2>Thông tin cơ bản</h2>
          </div>

          <!-- Account (readonly) -->
          <div class="ud-field-group">
            <div class="ud-field-label">Thông tin tài khoản</div>
            <div class="ud-two-col">
              <div class="ud-field">
                <label>Tên đăng nhập</label>
                <input type="text" :value="auth.user?.username" disabled class="ud-input ud-input--disabled"/>
                <span class="ud-hint">Dùng để đăng nhập — không thể thay đổi</span>
              </div>
              <div class="ud-field">
                <label>Email <span class="ud-lock-badge">🔒 Không thể đổi</span></label>
                <div class="ud-input ud-input--readonly">{{ auth.user?.email }}</div>
              </div>
            </div>
          </div>

          <div class="ud-divider"></div>

          <!-- Editable info -->
          <form @submit.prevent="saveInfo" novalidate>
            <div class="ud-field-label">Thông tin cá nhân</div>

            <div class="ud-two-col">
              <div class="ud-field" :class="{error: infoErrors.fullName, ok: isInfoOk('fullName')}">
                <label>Họ và tên *</label>
                <div class="ud-input-wrap">
                  <input v-model="infoForm.fullName"
                         @blur="touchInfo('fullName')" @input="onInfoInput('fullName')"
                         type="text" placeholder="Nguyễn Văn A" class="ud-input"/>
                  <svg v-if="isInfoOk('fullName')" class="ud-check-icon" width="14" height="14"
                       fill="none" stroke="#1bad4e" stroke-width="2.5" viewBox="0 0 24 24">
                    <polyline points="20 6 9 17 4 12"/>
                  </svg>
                </div>
                <span v-if="infoErrors.fullName" class="ud-err">{{ infoErrors.fullName }}</span>
              </div>

              <div class="ud-field">
                <label>Số điện thoại</label>
                <div class="ud-input-wrap">
                  <input v-model="infoForm.phone" type="text"
                         placeholder="0912 345 678" class="ud-input"/>
                </div>
              </div>
            </div>

            <div class="ud-field">
              <label>Tiêu đề (Headline)</label>
              <div class="ud-input-wrap">
                <input v-model="infoForm.headline" type="text"
                       placeholder='Thêm tiêu đề nghề nghiệp như "Giảng viên tại..." hoặc "Kỹ sư phần mềm"'
                       class="ud-input" maxlength="60"/>
              </div>
              <span class="ud-hint">Liên kết và mã giảm giá không được phép.</span>
            </div>

            <div class="ud-field">
              <label>Tiểu sử</label>
              <div class="ud-bio-wrap">
                <div class="ud-bio-toolbar">
                  <button type="button" class="ud-bio-tool">B</button>
                  <button type="button" class="ud-bio-tool ud-italic">I</button>
                </div>
                <textarea v-model="infoForm.bio" rows="4"
                          placeholder="Viết vài dòng giới thiệu về bạn..."
                          class="ud-textarea"></textarea>
              </div>
              <span class="ud-hint">Liên kết và mã giảm giá không được phép trong phần này.</span>
            </div>

            <!-- Language -->
            <div class="ud-field">
              <label>Ngôn ngữ</label>
              <div class="ud-select-wrap">
                <select v-model="infoForm.language" class="ud-select">
                  <option value="vi">Tiếng Việt</option>
                  <option value="en">English (US)</option>
                  <option value="ja">日本語</option>
                  <option value="ko">한국어</option>
                </select>
                <svg class="ud-select-arrow" width="14" height="14" fill="none"
                     stroke="currentColor" stroke-width="2.5" viewBox="0 0 24 24">
                  <polyline points="6 9 12 15 18 9"/>
                </svg>
              </div>
            </div>

            <div class="ud-divider"></div>

            <!-- Links section -->
            <div class="ud-field-label">Liên kết mạng xã hội</div>
            <div class="ud-link-list">
              <div class="ud-link-row" v-for="link in socialLinks" :key="link.key">
                <div class="ud-link-prefix">{{ link.prefix }}</div>
                <input v-model="infoForm.links[link.key]" type="text"
                       :placeholder="link.placeholder" class="ud-input ud-input--link"/>
              </div>
            </div>

            <div v-if="infoMsg" :class="['ud-msg', infoMsg.type]">
              <svg v-if="infoMsg.type==='success'" width="14" height="14" fill="none"
                   stroke="currentColor" stroke-width="2.5" viewBox="0 0 24 24">
                <polyline points="20 6 9 17 4 12"/>
              </svg>
              <svg v-else width="14" height="14" fill="none" stroke="currentColor"
                   stroke-width="2" viewBox="0 0 24 24">
                <circle cx="12" cy="12" r="10"/>
                <line x1="12" y1="8" x2="12" y2="12"/>
              </svg>
              {{ infoMsg.text }}
            </div>

            <div class="ud-actions">
              <button type="submit" class="ud-btn ud-btn--primary" :disabled="savingInfo">
                <div v-if="savingInfo" class="ud-btn-spin"></div>
                {{ savingInfo ? 'Đang lưu...' : 'Lưu thay đổi' }}
              </button>
            </div>
          </form>
        </div>

        <!-- ── TAB: BẢO MẬT ── -->
        <div v-show="tab==='password'" class="ud-section">
          <div class="ud-section-header">
            <h2>Bảo mật tài khoản</h2>
            <p>Thay đổi mật khẩu để bảo vệ tài khoản của bạn.</p>
          </div>

          <form @submit.prevent="savePassword" novalidate class="ud-pwd-form">
            <div class="ud-field" :class="{error: pwdErrors.current}">
              <label>Mật khẩu hiện tại *</label>
              <div class="ud-input-wrap">
                <input v-model="pwdForm.current"
                       @blur="touchPwd('current')" @input="onPwdInput('current')"
                       :type="showCurrent?'text':'password'"
                       placeholder="Nhập mật khẩu hiện tại" class="ud-input ud-input--pwd"/>
                <button type="button" class="ud-eye" @click="showCurrent=!showCurrent" tabindex="-1">
                  <svg width="16" height="16" fill="none" stroke="currentColor" stroke-width="2" viewBox="0 0 24 24">
                    <path v-if="!showCurrent" d="M1 12s4-8 11-8 11 8 11 8-4 8-11 8-11-8-11-8z"/>
                    <circle v-if="!showCurrent" cx="12" cy="12" r="3"/>
                    <path v-if="showCurrent" d="M17.94 17.94A10.07 10.07 0 0 1 12 20c-7 0-11-8-11-8a18.45 18.45 0 0 1 5.06-5.94M9.9 4.24A9.12 9.12 0 0 1 12 4c7 0 11 8 11 8a18.5 18.5 0 0 1-2.16 3.19m-6.72-1.07a3 3 0 1 1-4.24-4.24"/>
                    <line v-if="showCurrent" x1="1" y1="1" x2="23" y2="23"/>
                  </svg>
                </button>
              </div>
              <span v-if="pwdErrors.current" class="ud-err">{{ pwdErrors.current }}</span>
            </div>

            <div class="ud-field" :class="{error: pwdErrors.newpwd}">
              <label>Mật khẩu mới *</label>
              <div class="ud-input-wrap">
                <input v-model="pwdForm.newpwd"
                       @blur="touchPwd('newpwd')" @input="onPwdInput('newpwd')"
                       :type="showNew?'text':'password'"
                       placeholder="Ít nhất 8 ký tự" class="ud-input ud-input--pwd"/>
                <button type="button" class="ud-eye" @click="showNew=!showNew" tabindex="-1">
                  <svg width="16" height="16" fill="none" stroke="currentColor" stroke-width="2" viewBox="0 0 24 24">
                    <path v-if="!showNew" d="M1 12s4-8 11-8 11 8 11 8-4 8-11 8-11-8-11-8z"/>
                    <circle v-if="!showNew" cx="12" cy="12" r="3"/>
                    <path v-if="showNew" d="M17.94 17.94A10.07 10.07 0 0 1 12 20c-7 0-11-8-11-8a18.45 18.45 0 0 1 5.06-5.94M9.9 4.24A9.12 9.12 0 0 1 12 4c7 0 11 8 11 8a18.5 18.5 0 0 1-2.16 3.19m-6.72-1.07a3 3 0 1 1-4.24-4.24"/>
                    <line v-if="showNew" x1="1" y1="1" x2="23" y2="23"/>
                  </svg>
                </button>
              </div>
              <div v-if="pwdForm.newpwd" class="ud-strength">
                <div class="ud-str-bars">
                  <div v-for="i in 4" :key="i"
                       :class="['ud-str-bar', {on: strength.score >= i}, `s${strength.score}`]"></div>
                </div>
                <span :class="['ud-str-label', `s${strength.score}`]">{{ strength.label }}</span>
              </div>
              <span v-if="pwdErrors.newpwd" class="ud-err">{{ pwdErrors.newpwd }}</span>
            </div>

            <div class="ud-field" :class="{error: pwdErrors.confirmpwd}">
              <label>Xác nhận mật khẩu mới *</label>
              <div class="ud-input-wrap">
                <input v-model="pwdForm.confirmpwd"
                       @blur="touchPwd('confirmpwd')" @input="onPwdInput('confirmpwd')"
                       :type="showConfirm?'text':'password'"
                       placeholder="Nhập lại mật khẩu mới" class="ud-input ud-input--pwd"/>
                <button type="button" class="ud-eye" @click="showConfirm=!showConfirm" tabindex="-1">
                  <svg width="16" height="16" fill="none" stroke="currentColor" stroke-width="2" viewBox="0 0 24 24">
                    <path v-if="!showConfirm" d="M1 12s4-8 11-8 11 8 11 8-4 8-11 8-11-8-11-8z"/>
                    <circle v-if="!showConfirm" cx="12" cy="12" r="3"/>
                    <path v-if="showConfirm" d="M17.94 17.94A10.07 10.07 0 0 1 12 20c-7 0-11-8-11-8a18.45 18.45 0 0 1 5.06-5.94M9.9 4.24A9.12 9.12 0 0 1 12 4c7 0 11 8 11 8a18.5 18.5 0 0 1-2.16 3.19m-6.72-1.07a3 3 0 1 1-4.24-4.24"/>
                    <line v-if="showConfirm" x1="1" y1="1" x2="23" y2="23"/>
                  </svg>
                </button>
              </div>
              <span v-if="pwdErrors.confirmpwd" class="ud-err">{{ pwdErrors.confirmpwd }}</span>
            </div>

            <div v-if="pwdMsg" :class="['ud-msg', pwdMsg.type]">
              <svg v-if="pwdMsg.type==='success'" width="14" height="14" fill="none"
                   stroke="currentColor" stroke-width="2.5" viewBox="0 0 24 24">
                <polyline points="20 6 9 17 4 12"/>
              </svg>
              <svg v-else width="14" height="14" fill="none" stroke="currentColor"
                   stroke-width="2" viewBox="0 0 24 24">
                <circle cx="12" cy="12" r="10"/>
                <line x1="12" y1="8" x2="12" y2="12"/>
              </svg>
              {{ pwdMsg.text }}
            </div>

            <div class="ud-actions">
              <button type="submit" class="ud-btn ud-btn--primary"
                      :disabled="savingPwd || !isPwdValid">
                <div v-if="savingPwd" class="ud-btn-spin"></div>
                {{ savingPwd ? 'Đang lưu...' : 'Đổi mật khẩu' }}
              </button>
            </div>
          </form>
        </div>

      </main>
    </div>

    <!-- Lightbox -->
    <Teleport to="body">
      <div v-if="showLightbox" class="ud-lightbox" @click="showLightbox=false">
        <button class="ud-lb-close" @click="showLightbox=false">✕</button>
        <img :src="avatarUrl" class="ud-lb-img" @click.stop alt="avatar"/>
      </div>
    </Teleport>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import api from '../services/api'
import { useAuthStore } from '../stores/auth'

const auth = useAuthStore()
const tab  = ref('info')

const initials  = computed(() => (auth.user?.username || 'U').slice(0, 2).toUpperCase())
const avatarUrl = ref('')
const uploadingAvatar = ref(false)
const avatarMsg = ref(null)
const showLightbox = ref(false)

const socialLinks = [
  { key: 'website',   prefix: 'Website (https://...)',   placeholder: 'URL trang web của bạn' },
  { key: 'facebook',  prefix: 'facebook.com/',           placeholder: 'Username' },
  { key: 'instagram', prefix: 'instagram.com/',          placeholder: 'Username' },
  { key: 'linkedin',  prefix: 'linkedin.com/',           placeholder: 'Public Profile URL' },
  { key: 'tiktok',    prefix: 'tiktok.com/',             placeholder: '@Username' },
  { key: 'x',         prefix: 'x.com/',                  placeholder: 'Username' },
  { key: 'youtube',   prefix: 'youtube.com/',            placeholder: 'Username' },
]

async function onAvatarChange(e) {
  const file = e.target.files?.[0]
  if (!file) return
  if (file.size > 5 * 1024 * 1024) {
    avatarMsg.value = { type: 'error', text: 'Ảnh tối đa 5MB!' }
    return
  }
  avatarUrl.value = URL.createObjectURL(file)
  uploadingAvatar.value = true
  avatarMsg.value = null
  try {
    const fd = new FormData()
    fd.append('file', file)
    const r = await api.post('/upload/avatar', fd, {
      headers: { 'Content-Type': 'multipart/form-data' }
    })
    avatarUrl.value = r.data.avatarUrl
    auth.setAvatar(r.data.avatarUrl)
    avatarMsg.value = { type: 'success', text: 'Cập nhật ảnh thành công!' }
    setTimeout(() => avatarMsg.value = null, 3000)
  } catch (err) {
    avatarMsg.value = { type: 'error', text: err.response?.data?.error || 'Upload thất bại!' }
    avatarUrl.value = ''
  } finally {
    uploadingAvatar.value = false
    e.target.value = ''
  }
}

const myStats      = reactive({ totalEnrolled: 0, completed: 0, avgScore: null, totalCourses: 0, activeCourses: 0, totalStudents: 0 })
const loadingStats = ref(true)

async function loadStats() {
  try {
    if (auth.isInstructor) {
      const r = await api.get('/instructor/dashboard')
      myStats.totalCourses  = r.data.totalCourses  ?? 0
      myStats.activeCourses = r.data.activeCourses ?? 0
      myStats.totalStudents = r.data.totalStudents ?? 0
    } else {
      const r = await api.get(`/enrollments/user/${auth.user?.id}`)
      const all = r.data
      myStats.totalEnrolled = all.length
      myStats.completed     = all.filter(e => e.status === 'COMPLETED').length
      const graded = all.filter(e => e.grade?.score != null)
      myStats.avgScore = graded.length
          ? (graded.reduce((s, e) => s + e.grade.score, 0) / graded.length).toFixed(1)
          : null
    }
  } catch {} finally { loadingStats.value = false }
}

// Info form
const infoForm = reactive({
  fullName: '', phone: '', bio: '', headline: '', language: 'vi',
  links: { website: '', facebook: '', instagram: '', linkedin: '', tiktok: '', x: '', youtube: '' }
})
const infoErrors  = reactive({ fullName: '' })
const infoTouched = reactive({ fullName: false })
const savingInfo  = ref(false)
const infoMsg     = ref(null)

async function loadProfile() {
  try {
    const r = await api.get(`/users/${auth.user?.id}/profile`)
    infoForm.fullName = r.data.fullName || ''
    infoForm.phone    = r.data.phone    || ''
    infoForm.bio      = r.data.bio      || ''
    infoForm.headline = r.data.headline || ''
    infoForm.language = r.data.language || 'vi'
    avatarUrl.value   = r.data.avatar   || ''
  } catch {}
}

const infoValidators = {
  fullName: v => v.trim().length > 0 && v.trim().length < 2 ? 'Ít nhất 2 ký tự' : ''
}
const touchInfo   = f => { infoTouched[f] = true; infoErrors[f] = infoValidators[f]?.(infoForm[f]) ?? '' }
const onInfoInput = f => { if (infoTouched[f]) infoErrors[f] = infoValidators[f]?.(infoForm[f]) ?? ''; infoMsg.value = null }
const isInfoOk    = f => infoTouched[f] && !infoErrors[f] && infoForm[f]

async function saveInfo() {
  touchInfo('fullName')
  if (infoErrors.fullName) return
  savingInfo.value = true; infoMsg.value = null
  try {
    await api.put(`/users/${auth.user?.id}/profile`, {
      fullName: infoForm.fullName.trim(),
      phone:    infoForm.phone.trim(),
      bio:      infoForm.bio.trim(),
      headline: infoForm.headline.trim(),
      language: infoForm.language,
    })
    auth.setFullName(infoForm.fullName.trim())
    infoMsg.value = { type: 'success', text: 'Cập nhật thông tin thành công!' }
  } catch (e) {
    infoMsg.value = { type: 'error', text: e.response?.data?.error || 'Cập nhật thất bại!' }
  } finally { savingInfo.value = false }
}

// Password form
const pwdForm     = reactive({ current: '', newpwd: '', confirmpwd: '' })
const pwdErrors   = reactive({ current: '', newpwd: '', confirmpwd: '' })
const pwdTouched  = reactive({ current: false, newpwd: false, confirmpwd: false })
const showCurrent = ref(false); const showNew = ref(false); const showConfirm = ref(false)
const savingPwd   = ref(false)
const pwdMsg      = ref(null)

const strength = computed(() => {
  const p = pwdForm.newpwd; if (!p) return { score: 0, label: '' }
  let s = 0
  if (p.length >= 8) s++
  if (/[A-Z]/.test(p)) s++
  if (/[0-9]/.test(p)) s++
  if (/[^A-Za-z0-9]/.test(p)) s++
  return { score: s, label: ['', 'Yếu', 'Trung bình', 'Khá', 'Mạnh'][s] }
})

const pwdValidators = {
  current:    v => v ? '' : 'Vui lòng nhập mật khẩu hiện tại',
  newpwd:     v => !v ? 'Vui lòng nhập mật khẩu mới' : v.length < 8 ? 'Ít nhất 8 ký tự' : v === pwdForm.current ? 'Phải khác mật khẩu cũ' : '',
  confirmpwd: v => !v ? 'Vui lòng xác nhận' : v !== pwdForm.newpwd ? 'Không khớp' : ''
}
const touchPwd   = f => { pwdTouched[f] = true; pwdErrors[f] = pwdValidators[f](pwdForm[f]) }
const onPwdInput = f => { if (pwdTouched[f]) pwdErrors[f] = pwdValidators[f](pwdForm[f]); pwdMsg.value = null }
const isPwdValid = computed(() => pwdForm.current && pwdForm.newpwd.length >= 8 && pwdForm.confirmpwd === pwdForm.newpwd)

async function savePassword() {
  let ok = true
  for (const f of ['current', 'newpwd', 'confirmpwd']) { touchPwd(f); if (pwdErrors[f]) ok = false }
  if (!ok) return
  savingPwd.value = true; pwdMsg.value = null
  try {
    await api.put(`/users/${auth.user?.id}/password`, { currentPassword: pwdForm.current, newPassword: pwdForm.newpwd })
    pwdMsg.value = { type: 'success', text: 'Đổi mật khẩu thành công!' }
    pwdForm.current = ''; pwdForm.newpwd = ''; pwdForm.confirmpwd = ''
    Object.keys(pwdTouched).forEach(k => pwdTouched[k] = false)
  } catch (e) {
    pwdMsg.value = { type: 'error', text: e.response?.data?.error || 'Mật khẩu hiện tại không đúng!' }
  } finally { savingPwd.value = false }
}

onMounted(() => { loadStats(); loadProfile() })
</script>

<style scoped>
/* ═══════════════════════════════════════════
   UDEMY-STYLE PROFILE PAGE
   ═══════════════════════════════════════════ */

/* Page wrapper */
.ud-profile-page {
  max-width: 1080px;
  margin: 0 auto;
  padding: 2rem 2rem 4rem;
  font-family: 'Plus Jakarta Sans', sans-serif;
}

/* Page header */
.ud-page-header {
  padding-bottom: 1.25rem;
  border-bottom: 1px solid var(--border);
  margin-bottom: 2rem;
}
.ud-page-header h1 {
  font-size: 1.75rem;
  font-weight: 800;
  color: var(--text);
  margin-bottom: .25rem;
}
.ud-page-header p {
  font-size: .9rem;
  color: var(--muted);
}

/* Layout: sidebar + main */
.ud-profile-layout {
  display: grid;
  grid-template-columns: 260px 1fr;
  gap: 2rem;
  align-items: start;
}
@media (max-width: 768px) {
  .ud-profile-layout { grid-template-columns: 1fr; }
}

/* ── SIDEBAR ── */
.ud-sidebar {
  display: flex;
  flex-direction: column;
  gap: 1rem;
  position: sticky;
  top: 1.5rem;
}

/* Avatar card */
.ud-avatar-card {
  border: 1px solid var(--border);
  border-radius: 4px;
  padding: 1.5rem 1.25rem;
  text-align: center;
  background: var(--surface);
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: .75rem;
}
.ud-avatar-wrap {
  position: relative;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: .6rem;
}
.ud-avatar-img,
.ud-avatar-initials {
  width: 80px;
  height: 80px;
  border-radius: 50%;
  object-fit: cover;
}
.ud-avatar-initials {
  background: linear-gradient(135deg, #7c3aed, #2563eb);
  color: #fff;
  font-size: 1.7rem;
  font-weight: 800;
  display: flex;
  align-items: center;
  justify-content: center;
}
.ud-avatar-img { cursor: zoom-in; border: 2px solid var(--border); }

.ud-avatar-btn {
  display: inline-flex;
  align-items: center;
  gap: .4rem;
  font-size: .78rem;
  font-weight: 600;
  color: #5624d0;
  cursor: pointer;
  border: 1.5px solid #5624d0;
  border-radius: 4px;
  padding: .35rem .75rem;
  background: transparent;
  transition: background .15s, color .15s;
  white-space: nowrap;
}
.ud-avatar-btn:hover { background: #5624d0; color: #fff; }

.ud-avatar-overlay {
  position: absolute;
  inset: 0;
  border-radius: 50%;
  background: rgba(0,0,0,.45);
  display: flex;
  align-items: center;
  justify-content: center;
}
.ud-spinner-ring {
  width: 24px; height: 24px;
  border: 2.5px solid rgba(255,255,255,.3);
  border-top-color: #fff;
  border-radius: 50%;
  animation: ud-spin .7s linear infinite;
}

.ud-av-msg {
  font-size: .73rem;
  font-weight: 600;
  padding: .2rem .6rem;
  border-radius: 4px;
}
.ud-av-msg.success { color: #1bad4e; background: rgba(27,173,78,.1); }
.ud-av-msg.error   { color: #dc2626; background: rgba(220,38,38,.1); }

.ud-user-info { display: flex; flex-direction: column; align-items: center; gap: .35rem; }
.ud-user-name { font-size: 1rem; font-weight: 800; color: var(--text); }
.ud-role-pill {
  font-size: .7rem;
  font-weight: 700;
  padding: .2rem .65rem;
  border-radius: 100px;
}
.ud-role-pill.admin      { background: rgba(124,58,237,.1); color: #7c3aed; border: 1px solid #ddd6fe; }
.ud-role-pill.student    { background: rgba(37,99,235,.1);  color: #2563eb; border: 1px solid rgba(37,99,235,.3); }
.ud-role-pill.instructor { background: rgba(5,150,105,.1);  color: #059669; border: 1px solid rgba(5,150,105,.3); }
.ud-user-email { font-size: .76rem; color: var(--muted); word-break: break-all; }

/* Stats card */
.ud-stats-card {
  border: 1px solid var(--border);
  border-radius: 4px;
  padding: 1.1rem 1.25rem;
  background: var(--surface);
}
.ud-stats-title {
  font-size: .73rem;
  font-weight: 700;
  text-transform: uppercase;
  letter-spacing: .06em;
  color: var(--muted);
  margin-bottom: .8rem;
}
.ud-stat-row {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: .4rem 0;
  border-bottom: 1px solid var(--border);
}
.ud-stat-row:last-child { border-bottom: none; }
.ud-stat-label { font-size: .83rem; color: var(--text2); }
.ud-stat-val { font-size: 1rem; font-weight: 800; }
.ud-stat-val.accent { color: #2563eb; }
.ud-stat-val.green  { color: #059669; }
.ud-stat-val.purple { color: #7c3aed; }

.ud-sk-row {
  height: 32px;
  background: var(--border);
  border-radius: 4px;
  margin-bottom: .5rem;
  animation: ud-shimmer 1.4s ease-in-out infinite;
}
@keyframes ud-shimmer { 0%,100%{opacity:1} 50%{opacity:.35} }

/* Side nav */
.ud-side-nav {
  border: 1px solid var(--border);
  border-radius: 4px;
  overflow: hidden;
  background: var(--surface);
}
.ud-nav-item {
  width: 100%;
  display: flex;
  align-items: center;
  gap: .6rem;
  padding: .85rem 1.1rem;
  border: none;
  background: transparent;
  color: var(--text2);
  font-size: .87rem;
  font-weight: 600;
  cursor: pointer;
  border-left: 3px solid transparent;
  text-align: left;
  transition: background .15s, color .15s, border-color .15s;
  font-family: 'Plus Jakarta Sans', sans-serif;
}
.ud-nav-item:hover { background: var(--surface2); color: var(--text); }
.ud-nav-item.active { border-left-color: #5624d0; color: #5624d0; background: rgba(86,36,208,.06); }

/* ── MAIN PANEL ── */
.ud-main {
  min-width: 0;
}
.ud-section {
  background: var(--surface);
  border: 1px solid var(--border);
  border-radius: 4px;
  padding: 2rem 2.25rem;
}
.ud-section-header {
  margin-bottom: 1.5rem;
}
.ud-section-header h2 {
  font-size: 1.3rem;
  font-weight: 800;
  color: var(--text);
  margin-bottom: .3rem;
}
.ud-section-header p {
  font-size: .86rem;
  color: var(--muted);
}

/* Field label group title */
.ud-field-label {
  font-size: .73rem;
  font-weight: 700;
  text-transform: uppercase;
  letter-spacing: .06em;
  color: var(--muted);
  margin-bottom: 1rem;
  margin-top: .5rem;
}

/* Field */
.ud-field {
  margin-bottom: 1.25rem;
}
.ud-field label {
  display: flex;
  align-items: center;
  gap: .5rem;
  font-size: .83rem;
  font-weight: 700;
  color: var(--text);
  margin-bottom: .4rem;
}

/* Two column grid */
.ud-two-col {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 0 1.5rem;
}
@media (max-width: 600px) { .ud-two-col { grid-template-columns: 1fr; } }

/* Input wrap */
.ud-input-wrap {
  position: relative;
  display: flex;
  align-items: center;
}
.ud-check-icon {
  position: absolute;
  right: .85rem;
  pointer-events: none;
}
.ud-eye {
  position: absolute;
  right: .75rem;
  background: none;
  border: none;
  cursor: pointer;
  color: var(--muted);
  display: flex;
  padding: 0;
  transition: color .15s;
}
.ud-eye:hover { color: var(--text); }

/* Inputs */
.ud-input {
  width: 100%;
  padding: .7rem 1rem;
  border: 1px solid #6b7280;
  border-radius: 4px;
  background: var(--surface);
  color: var(--text);
  font-size: .87rem;
  outline: none;
  font-family: 'Plus Jakarta Sans', sans-serif;
  transition: border-color .15s, box-shadow .15s;
  box-sizing: border-box;
}
.ud-input:focus {
  border-color: #5624d0;
  box-shadow: 0 0 0 3px rgba(86,36,208,.12);
}
.ud-field.error .ud-input { border-color: #dc2626; box-shadow: 0 0 0 3px rgba(220,38,38,.1); }
.ud-field.ok    .ud-input { border-color: #059669; }
.ud-input--pwd { padding-right: 2.8rem; }
.ud-input--disabled { opacity: .5; cursor: not-allowed; background: var(--surface2); }
.ud-input--readonly {
  padding: .7rem 1rem;
  border: 1px solid var(--border);
  border-radius: 4px;
  background: var(--surface2);
  color: var(--muted);
  font-size: .87rem;
}

/* Link inputs */
.ud-link-list { display: flex; flex-direction: column; gap: .6rem; margin-bottom: 1.25rem; }
.ud-link-row { display: flex; border: 1px solid #6b7280; border-radius: 4px; overflow: hidden; }
.ud-link-prefix {
  padding: .7rem .85rem;
  background: var(--surface2);
  border-right: 1px solid #6b7280;
  font-size: .8rem;
  color: var(--muted);
  white-space: nowrap;
  flex-shrink: 0;
  display: flex;
  align-items: center;
  font-weight: 500;
}
.ud-input--link {
  border: none;
  border-radius: 0;
  flex: 1;
  min-width: 0;
}
.ud-input--link:focus { box-shadow: none; border-color: transparent; }
.ud-link-row:focus-within { border-color: #5624d0; box-shadow: 0 0 0 3px rgba(86,36,208,.12); }

/* Readonly input */
.ud-hint { font-size: .75rem; color: var(--muted); margin-top: .3rem; display: block; }
.ud-lock-badge {
  font-size: .68rem;
  font-weight: 600;
  color: var(--muted);
  background: var(--surface2);
  border: 1px solid var(--border);
  border-radius: 100px;
  padding: .1rem .5rem;
}

/* Bio */
.ud-bio-wrap {
  border: 1px solid #6b7280;
  border-radius: 4px;
  overflow: hidden;
  transition: border-color .15s, box-shadow .15s;
}
.ud-bio-wrap:focus-within { border-color: #5624d0; box-shadow: 0 0 0 3px rgba(86,36,208,.12); }
.ud-bio-toolbar {
  display: flex;
  gap: .25rem;
  padding: .4rem .6rem;
  border-bottom: 1px solid var(--border);
  background: var(--surface2);
}
.ud-bio-tool {
  width: 28px; height: 28px;
  border: 1px solid var(--border);
  border-radius: 3px;
  background: var(--surface);
  color: var(--text);
  font-size: .85rem;
  font-weight: 800;
  cursor: pointer;
  display: flex; align-items: center; justify-content: center;
  transition: background .15s;
}
.ud-bio-tool:hover { background: var(--border); }
.ud-italic { font-style: italic; }
.ud-textarea {
  width: 100%;
  display: block;
  padding: .75rem 1rem;
  border: none;
  background: var(--surface);
  color: var(--text);
  font-size: .87rem;
  outline: none;
  font-family: 'Plus Jakarta Sans', sans-serif;
  resize: vertical;
  min-height: 100px;
  box-sizing: border-box;
}

/* Select */
.ud-select-wrap { position: relative; }
.ud-select {
  width: 100%;
  padding: .7rem 2.5rem .7rem 1rem;
  border: 1px solid #6b7280;
  border-radius: 4px;
  background: var(--surface);
  color: var(--text);
  font-size: .87rem;
  outline: none;
  appearance: none;
  cursor: pointer;
  font-family: 'Plus Jakarta Sans', sans-serif;
  transition: border-color .15s, box-shadow .15s;
}
.ud-select:focus { border-color: #5624d0; box-shadow: 0 0 0 3px rgba(86,36,208,.12); }
.ud-select-arrow {
  position: absolute;
  right: .85rem;
  top: 50%;
  transform: translateY(-50%);
  pointer-events: none;
  color: var(--muted);
}

/* Divider */
.ud-divider { height: 1px; background: var(--border); margin: 1.5rem 0; }

/* Error */
.ud-err { display: block; font-size: .74rem; color: #dc2626; margin-top: .3rem; font-weight: 500; }

/* Message */
.ud-msg {
  display: flex;
  align-items: center;
  gap: .5rem;
  border-radius: 4px;
  padding: .75rem 1rem;
  font-size: .83rem;
  font-weight: 500;
  margin-bottom: 1rem;
  border: 1px solid;
}
.ud-msg.success { background: rgba(5,150,105,.08); color: #059669; border-color: rgba(5,150,105,.3); }
.ud-msg.error   { background: rgba(220,38,38,.08); color: #dc2626; border-color: rgba(220,38,38,.3); }

/* Password strength */
.ud-strength { display: flex; align-items: center; gap: .6rem; margin-top: .5rem; }
.ud-str-bars { display: flex; gap: .3rem; flex: 1; }
.ud-str-bar  { height: 4px; flex: 1; border-radius: 100px; background: var(--border); transition: background .3s; }
.ud-str-bar.on.s1 { background: #ef4444; }
.ud-str-bar.on.s2 { background: #f59e0b; }
.ud-str-bar.on.s3 { background: #3b82f6; }
.ud-str-bar.on.s4 { background: #10b981; }
.ud-str-label { font-size: .72rem; font-weight: 700; white-space: nowrap; }
.ud-str-label.s1 { color: #ef4444; }
.ud-str-label.s2 { color: #f59e0b; }
.ud-str-label.s3 { color: #3b82f6; }
.ud-str-label.s4 { color: #10b981; }

/* Password form max width */
.ud-pwd-form { max-width: 480px; }

/* Actions */
.ud-actions { display: flex; margin-top: 1.5rem; }
.ud-btn {
  display: inline-flex;
  align-items: center;
  gap: .45rem;
  padding: .7rem 1.5rem;
  border-radius: 4px;
  font-size: .87rem;
  font-weight: 700;
  cursor: pointer;
  border: none;
  font-family: 'Plus Jakarta Sans', sans-serif;
  transition: background .2s, transform .15s, box-shadow .2s;
  white-space: nowrap;
}
.ud-btn--primary {
  background: #5624d0;
  color: #fff;
  box-shadow: 0 2px 8px rgba(86,36,208,.25);
}
.ud-btn--primary:hover:not(:disabled) {
  background: #4516b5;
  box-shadow: 0 4px 16px rgba(86,36,208,.35);
  transform: translateY(-1px);
}
.ud-btn--primary:disabled { opacity: .5; cursor: not-allowed; transform: none; box-shadow: none; }

.ud-btn-spin {
  width: 16px; height: 16px;
  border: 2px solid rgba(255,255,255,.4);
  border-top-color: #fff;
  border-radius: 50%;
  animation: ud-spin .7s linear infinite;
  flex-shrink: 0;
}
@keyframes ud-spin { to { transform: rotate(360deg); } }

/* Lightbox */
.ud-lightbox {
  position: fixed; inset: 0; z-index: 9999;
  background: rgba(0,0,0,.85);
  display: flex; align-items: center; justify-content: center;
  animation: ud-lb-fade .15s ease;
}
@keyframes ud-lb-fade { from { opacity: 0; } to { opacity: 1; } }
.ud-lb-img {
  max-width: 90vw; max-height: 90vh;
  border-radius: 6px;
  box-shadow: 0 24px 80px rgba(0,0,0,.6);
  object-fit: contain;
}
.ud-lb-close {
  position: absolute; top: 20px; right: 24px;
  background: rgba(255,255,255,.15); border: none;
  color: #fff; font-size: 1.2rem; width: 38px; height: 38px;
  border-radius: 50%; cursor: pointer;
  display: flex; align-items: center; justify-content: center;
  transition: background .15s;
}
.ud-lb-close:hover { background: rgba(255,255,255,.3); }

/* Responsive */
@media (max-width: 768px) {
  .ud-profile-page { padding: 1rem .9rem 3rem; }
  .ud-section { padding: 1.25rem 1rem; }
  .ud-sidebar { position: static; }
  .ud-page-header h1 { font-size: 1.4rem; }
}
@media (max-width: 480px) {
  .ud-link-prefix { font-size: .72rem; padding: .65rem .6rem; }
}
</style>