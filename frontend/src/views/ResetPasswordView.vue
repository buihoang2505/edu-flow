<template>
  <div class="auth-page">
    <div class="bg-canvas">
      <div class="orb orb1"></div>
      <div class="orb orb2"></div>
    </div>

    <div class="center-card">
      <div class="card">
        <div class="card-brand"><span>🎓</span><span class="brand-name">EduFlow</span></div>

        <!-- Không có token -->
        <template v-if="!token">
          <div class="err-state">⚠️</div>
          <h2 class="card-title">Link không hợp lệ</h2>
          <p class="card-sub">Link đặt lại mật khẩu không hợp lệ hoặc đã hết hạn.</p>
          <router-link to="/forgot-password" class="btn-submit" style="text-decoration:none;text-align:center;display:block">Gửi lại email</router-link>
        </template>

        <!-- Form đặt lại mật khẩu -->
        <template v-else-if="step === 'form'">
          <h2 class="card-title">Đặt lại mật khẩu</h2>
          <p class="card-sub">Nhập mật khẩu mới cho tài khoản của bạn.</p>

          <form @submit.prevent="doReset" novalidate>
            <div class="fg" :class="{ fe: errors.pwd }">
              <label>Mật khẩu mới</label>
              <div class="iw">
                <svg class="i-ico" width="14" height="14" fill="none" stroke="currentColor" stroke-width="2" viewBox="0 0 24 24"><rect x="3" y="11" width="18" height="11" rx="2"/><path d="M7 11V7a5 5 0 0 1 10 0v4"/></svg>
                <input v-model="pwd" :type="showPwd ? 'text' : 'password'" placeholder="Ít nhất 8 ký tự" @input="errors.pwd=''"/>
                <button type="button" class="eye-btn" @click="showPwd=!showPwd">{{ showPwd ? '🙈' : '👁' }}</button>
              </div>
              <span v-if="errors.pwd" class="ferr">{{ errors.pwd }}</span>
            </div>

            <div class="fg" :class="{ fe: errors.confirm }">
              <label>Xác nhận mật khẩu</label>
              <div class="iw">
                <svg class="i-ico" width="14" height="14" fill="none" stroke="currentColor" stroke-width="2" viewBox="0 0 24 24"><rect x="3" y="11" width="18" height="11" rx="2"/><path d="M7 11V7a5 5 0 0 1 10 0v4"/></svg>
                <input v-model="confirm" :type="showPwd ? 'text' : 'password'" placeholder="Nhập lại mật khẩu" @input="errors.confirm=''"/>
              </div>
              <span v-if="errors.confirm" class="ferr">{{ errors.confirm }}</span>
            </div>

            <div v-if="serverErr" class="server-err">{{ serverErr }}</div>

            <button class="btn-submit" :disabled="loading">
              {{ loading ? 'Đang lưu...' : '🔐 Đặt lại mật khẩu' }}
            </button>
          </form>
        </template>

        <!-- Thành công -->
        <template v-else>
          <div class="success-icon">✅</div>
          <h2 class="card-title">Thành công!</h2>
          <p class="card-sub">Mật khẩu đã được đặt lại. Hãy đăng nhập với mật khẩu mới.</p>
          <router-link to="/login" class="btn-submit" style="text-decoration:none;text-align:center;display:block">Đăng nhập ngay →</router-link>
        </template>

        <div class="card-footer">
          <router-link to="/login" class="back-link">← Quay lại đăng nhập</router-link>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import { useRoute } from 'vue-router'
import api from '../services/api'

const route  = useRoute()
const token  = route.query.token || ''
const step   = ref('form')
const pwd    = ref('')
const confirm = ref('')
const showPwd = ref(false)
const loading = ref(false)
const serverErr = ref('')
const errors  = ref({ pwd: '', confirm: '' })

async function doReset() {
  serverErr.value = ''
  errors.value = { pwd: '', confirm: '' }
  let ok = true
  if (!pwd.value || pwd.value.length < 8) { errors.value.pwd = 'Ít nhất 8 ký tự!'; ok = false }
  if (pwd.value !== confirm.value) { errors.value.confirm = 'Mật khẩu không khớp!'; ok = false }
  if (!ok) return

  loading.value = true
  try {
    await api.post('/auth/reset-password', { token, newPassword: pwd.value })
    step.value = 'done'
  } catch (e) {
    serverErr.value = e.response?.data?.error || 'Đặt lại thất bại. Link có thể đã hết hạn.'
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.auth-page { position:fixed; inset:0; display:flex; align-items:center; justify-content:center; background:#0a0f1e; overflow:hidden; }
.bg-canvas { position:absolute; inset:0; pointer-events:none; }
.orb { position:absolute; border-radius:50%; filter:blur(110px); animation:float 9s ease-in-out infinite; }
.orb1 { width:500px; height:500px; background:radial-gradient(circle,rgba(16,185,129,.25),transparent 70%); top:-150px; left:-100px; }
.orb2 { width:450px; height:450px; background:radial-gradient(circle,rgba(99,102,241,.28),transparent 70%); bottom:-150px; right:-80px; animation-delay:-4s; }
@keyframes float { 0%,100%{transform:translateY(0)} 50%{transform:translateY(-20px)} }
.center-card { position:relative; z-index:1; width:100%; max-width:400px; padding:1rem; }
.card { background:rgba(255,255,255,.04); backdrop-filter:blur(20px); border:1px solid rgba(255,255,255,.1); border-radius:20px; padding:2.2rem; }
.card-brand { display:flex; align-items:center; gap:.4rem; font-weight:800; font-size:1rem; color:#fff; margin-bottom:1.5rem; }
.brand-name { font-size:1.1rem; }
.card-title { font-size:1.4rem; font-weight:800; color:#fff; margin-bottom:.4rem; }
.card-sub   { color:rgba(255,255,255,.55); font-size:.88rem; line-height:1.6; margin-bottom:1.4rem; }
.success-icon, .err-state { font-size:3rem; margin-bottom:1rem; text-align:center; }
.fg { display:flex; flex-direction:column; gap:.3rem; margin-bottom:1rem; }
.fg label { font-size:.8rem; font-weight:600; color:rgba(255,255,255,.6); }
.iw { position:relative; }
.i-ico { position:absolute; left:.85rem; top:50%; transform:translateY(-50%); color:rgba(255,255,255,.3); pointer-events:none; }
.eye-btn { position:absolute; right:.7rem; top:50%; transform:translateY(-50%); background:none; border:none; cursor:pointer; font-size:.85rem; padding:0; }
input { width:100%; padding:.65rem 2.6rem; background:rgba(255,255,255,.07); border:1.5px solid rgba(255,255,255,.12); border-radius:10px; color:#fff; font-size:.9rem; outline:none; font-family:inherit; box-sizing:border-box; transition:border-color .15s; }
input:focus { border-color:rgba(99,102,241,.6); }
.fg.fe input { border-color:rgba(239,68,68,.6); }
.ferr { font-size:.77rem; color:#f87171; font-weight:600; }
.server-err { background:rgba(239,68,68,.15); border:1px solid rgba(239,68,68,.3); border-radius:8px; padding:.55rem .85rem; font-size:.83rem; color:#f87171; margin-bottom:.8rem; }
.btn-submit { width:100%; padding:.75rem; background:linear-gradient(135deg,#6366f1,#8b5cf6); color:#fff; border:none; border-radius:10px; font-size:.9rem; font-weight:700; cursor:pointer; font-family:inherit; transition:opacity .15s; margin-top:.4rem; }
.btn-submit:hover:not(:disabled) { opacity:.88; }
.btn-submit:disabled { opacity:.5; cursor:not-allowed; }
.card-footer { margin-top:1.2rem; text-align:center; }
.back-link { font-size:.83rem; color:rgba(255,255,255,.45); text-decoration:none; }
.back-link:hover { color:rgba(255,255,255,.75); }
</style>