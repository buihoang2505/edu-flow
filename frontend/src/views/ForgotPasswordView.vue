<template>
  <div class="auth-page">
    <div class="bg-canvas">
      <div class="orb orb1"></div>
      <div class="orb orb2"></div>
    </div>

    <div class="center-card">
      <div class="card">
        <div class="card-brand">
          <span>🎓</span><span class="brand-name">EduFlow</span>
        </div>

        <!-- Bước 1: Nhập email -->
        <template v-if="step === 'email'">
          <h2 class="card-title">Quên mật khẩu</h2>
          <p class="card-sub">Nhập email đã đăng ký để nhận link đặt lại mật khẩu.</p>

          <form @submit.prevent="sendReset" novalidate>
            <div class="fg" :class="{ fe: err }">
              <label>Email</label>
              <div class="iw">
                <svg class="i-ico" width="15" height="15" fill="none" stroke="currentColor" stroke-width="2" viewBox="0 0 24 24"><path d="M4 4h16c1.1 0 2 .9 2 2v12c0 1.1-.9 2-2 2H4c-1.1 0-2-.9-2-2V6c0-1.1.9-2 2-2z"/><polyline points="22,6 12,13 2,6"/></svg>
                <input v-model="email" type="email" placeholder="email@gmail.com" @input="err=''" autofocus/>
              </div>
              <span v-if="err" class="ferr">{{ err }}</span>
            </div>

            <button class="btn-submit" :disabled="loading">
              {{ loading ? 'Đang gửi...' : '📧 Gửi link đặt lại' }}
            </button>
          </form>
        </template>

        <!-- Bước 2: Đã gửi email -->
        <template v-else-if="step === 'sent'">
          <div class="success-icon">📬</div>
          <h2 class="card-title">Kiểm tra email!</h2>
          <p class="card-sub">Chúng tôi đã gửi link đặt lại mật khẩu đến <strong>{{ email }}</strong>.<br/>Link có hiệu lực trong 1 giờ.</p>
          <button class="btn-ghost" @click="step = 'email'">← Thử lại</button>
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
import api from '../services/api'

const step    = ref('email')
const email   = ref('')
const err     = ref('')
const loading = ref(false)

async function sendReset() {
  err.value = ''
  if (!email.value.trim()) { err.value = 'Vui lòng nhập email!'; return }
  if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email.value.trim())) {
    err.value = 'Email không hợp lệ!'
    return
  }
  loading.value = true
  try {
    await api.post('/auth/forgot-password', { email: email.value.trim() })
    step.value = 'sent'
  } catch (e) {
    err.value = e.response?.data?.error || 'Có lỗi xảy ra, vui lòng thử lại!'
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.auth-page { position:fixed; inset:0; display:flex; align-items:center; justify-content:center; background:#0a0f1e; overflow:hidden; }
.bg-canvas  { position:absolute; inset:0; pointer-events:none; }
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
.success-icon { font-size:3rem; margin-bottom:1rem; text-align:center; }

.fg { display:flex; flex-direction:column; gap:.3rem; margin-bottom:1rem; }
.fg label { font-size:.8rem; font-weight:600; color:rgba(255,255,255,.6); }
.iw { position:relative; }
.i-ico { position:absolute; left:.85rem; top:50%; transform:translateY(-50%); color:rgba(255,255,255,.3); pointer-events:none; }
input { width:100%; padding:.65rem .9rem .65rem 2.6rem; background:rgba(255,255,255,.07); border:1.5px solid rgba(255,255,255,.12); border-radius:10px; color:#fff; font-size:.9rem; outline:none; font-family:inherit; box-sizing:border-box; transition:border-color .15s; }
input:focus { border-color:rgba(99,102,241,.6); background:rgba(255,255,255,.09); }
.fg.fe input { border-color:rgba(239,68,68,.6); }
.ferr { font-size:.77rem; color:#f87171; font-weight:600; }

.btn-submit { width:100%; padding:.75rem; background:linear-gradient(135deg,#6366f1,#8b5cf6); color:#fff; border:none; border-radius:10px; font-size:.9rem; font-weight:700; cursor:pointer; font-family:inherit; transition:opacity .15s; margin-top:.4rem; }
.btn-submit:hover:not(:disabled) { opacity:.88; }
.btn-submit:disabled { opacity:.5; cursor:not-allowed; }
.btn-ghost { width:100%; padding:.65rem; background:rgba(255,255,255,.07); color:rgba(255,255,255,.7); border:1.5px solid rgba(255,255,255,.12); border-radius:10px; font-size:.87rem; font-weight:600; cursor:pointer; font-family:inherit; transition:all .15s; margin-top:.5rem; }
.btn-ghost:hover { background:rgba(255,255,255,.12); }

.card-footer { margin-top:1.2rem; text-align:center; }
.back-link { font-size:.83rem; color:rgba(255,255,255,.45); text-decoration:none; }
.back-link:hover { color:rgba(255,255,255,.75); }
</style>