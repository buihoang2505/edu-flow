<template>
  <div class="auth-page">
    <div class="bg-canvas">
      <div class="orb orb1"></div>
      <div class="orb orb2"></div>
    </div>

    <div class="center-card">
      <div class="card">
        <div class="card-brand"><span>🎓</span><span class="brand-name">EduFlow</span></div>

        <!-- Đang xác minh -->
        <template v-if="state === 'loading'">
          <div class="state-icon spin">⏳</div>
          <h2 class="card-title">Đang xác minh...</h2>
          <p class="card-sub">Vui lòng đợi trong giây lát.</p>
        </template>

        <!-- Thành công -->
        <template v-else-if="state === 'success'">
          <div class="state-icon">✅</div>
          <h2 class="card-title">Xác minh thành công!</h2>
          <p class="card-sub">Email của bạn đã được xác minh. Hãy đăng nhập để bắt đầu học.</p>
          <router-link to="/login" class="btn-primary">Đăng nhập ngay →</router-link>
        </template>

        <!-- Lỗi -->
        <template v-else-if="state === 'error'">
          <div class="state-icon">❌</div>
          <h2 class="card-title">Xác minh thất bại</h2>
          <p class="card-sub err-msg">{{ errMsg }}</p>

          <div class="resend-section">
            <p class="resend-hint">Gửi lại email xác minh:</p>
            <div class="fg" :class="{ fe: resendErr }">
              <div class="iw">
                <svg class="i-ico" width="14" height="14" fill="none" stroke="currentColor" stroke-width="2" viewBox="0 0 24 24"><path d="M4 4h16c1.1 0 2 .9 2 2v12c0 1.1-.9 2-2 2H4c-1.1 0-2-.9-2-2V6c0-1.1.9-2 2-2z"/><polyline points="22,6 12,13 2,6"/></svg>
                <input v-model="resendEmail" type="email" placeholder="Email của bạn" @input="resendErr=''"/>
              </div>
              <span v-if="resendErr" class="ferr">{{ resendErr }}</span>
            </div>
            <button class="btn-primary" @click="resend" :disabled="resending">
              {{ resending ? 'Đang gửi...' : '📧 Gửi lại' }}
            </button>
            <div v-if="resendSuccess" class="resend-ok">✅ {{ resendSuccess }}</div>
          </div>
        </template>

        <!-- Không có token trong URL -->
        <template v-else-if="state === 'no-token'">
          <div class="state-icon">📬</div>
          <h2 class="card-title">Kiểm tra email!</h2>
          <p class="card-sub">Chúng tôi đã gửi link xác minh đến email của bạn. Vui lòng kiểm tra hộp thư (kể cả thư rác).</p>
          <p class="resend-hint" style="margin-top:1rem">Chưa nhận được?</p>
          <div class="fg" :class="{ fe: resendErr }">
            <div class="iw">
              <svg class="i-ico" width="14" height="14" fill="none" stroke="currentColor" stroke-width="2" viewBox="0 0 24 24"><path d="M4 4h16c1.1 0 2 .9 2 2v12c0 1.1-.9 2-2 2H4c-1.1 0-2-.9-2-2V6c0-1.1.9-2 2-2z"/><polyline points="22,6 12,13 2,6"/></svg>
              <input v-model="resendEmail" type="email" placeholder="Email của bạn" @input="resendErr=''"/>
            </div>
            <span v-if="resendErr" class="ferr">{{ resendErr }}</span>
          </div>
          <button class="btn-primary" @click="resend" :disabled="resending">
            {{ resending ? 'Đang gửi...' : '📧 Gửi lại email xác minh' }}
          </button>
          <div v-if="resendSuccess" class="resend-ok">✅ {{ resendSuccess }}</div>
        </template>

        <div class="card-footer">
          <router-link to="/login" class="back-link">← Quay lại đăng nhập</router-link>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import api from '../services/api'

const route        = useRoute()
const token        = route.query.token || ''
const state        = ref(token ? 'loading' : 'no-token')
const errMsg       = ref('')
// Tự động điền email nếu được truyền từ RegisterView qua query param
const resendEmail  = ref(route.query.email || '')
const resendErr    = ref('')
const resending    = ref(false)
const resendSuccess = ref('')

onMounted(async () => {
  if (!token) return
  try {
    await api.post('/auth/verify-email', { token })
    state.value = 'success'
  } catch (e) {
    state.value = 'error'
    errMsg.value = e.response?.data?.error || 'Link không hợp lệ hoặc đã hết hạn!'
  }
})

async function resend() {
  resendErr.value = ''
  resendSuccess.value = ''
  if (!resendEmail.value.trim()) { resendErr.value = 'Vui lòng nhập email!'; return }
  resending.value = true
  try {
    await api.post('/auth/resend-verification', { email: resendEmail.value.trim() })
    resendSuccess.value = 'Email xác minh đã được gửi lại!'
    resendEmail.value = ''
  } catch (e) {
    resendErr.value = e.response?.data?.error || 'Gửi thất bại, vui lòng thử lại!'
  } finally {
    resending.value = false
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
.center-card { position:relative; z-index:1; width:100%; max-width:420px; padding:1rem; }
.card { background:rgba(255,255,255,.04); backdrop-filter:blur(20px); border:1px solid rgba(255,255,255,.1); border-radius:20px; padding:2.2rem; }
.card-brand { display:flex; align-items:center; gap:.4rem; font-weight:800; font-size:1rem; color:#fff; margin-bottom:1.5rem; }
.brand-name { font-size:1.1rem; }
.card-title { font-size:1.4rem; font-weight:800; color:#fff; margin-bottom:.5rem; }
.card-sub   { color:rgba(255,255,255,.55); font-size:.88rem; line-height:1.6; margin-bottom:1.2rem; }
.err-msg    { color:#f87171 !important; }
.state-icon { font-size:3rem; text-align:center; margin-bottom:1rem; display:block; }
.state-icon.spin { animation:spinAnim 1s linear infinite; }
@keyframes spinAnim { to { transform:rotate(360deg); } }
.fg { display:flex; flex-direction:column; gap:.3rem; margin-bottom:.75rem; }
.iw { position:relative; }
.i-ico { position:absolute; left:.85rem; top:50%; transform:translateY(-50%); color:rgba(255,255,255,.3); pointer-events:none; }
input { width:100%; padding:.62rem .9rem .62rem 2.6rem; background:rgba(255,255,255,.07); border:1.5px solid rgba(255,255,255,.12); border-radius:10px; color:#fff; font-size:.88rem; outline:none; font-family:inherit; box-sizing:border-box; transition:border-color .15s; }
input:focus { border-color:rgba(99,102,241,.6); }
.fg.fe input { border-color:rgba(239,68,68,.5); }
.ferr { font-size:.76rem; color:#f87171; font-weight:600; }
.btn-primary { width:100%; padding:.75rem; background:linear-gradient(135deg,#6366f1,#8b5cf6); color:#fff; border:none; border-radius:10px; font-size:.9rem; font-weight:700; cursor:pointer; font-family:inherit; transition:opacity .15s; text-align:center; text-decoration:none; display:block; margin-top:.25rem; }
.btn-primary:hover:not(:disabled) { opacity:.88; }
.btn-primary:disabled { opacity:.5; cursor:not-allowed; }
.resend-section { margin-top:1.2rem; padding-top:1rem; border-top:1px solid rgba(255,255,255,.08); }
.resend-hint { font-size:.82rem; color:rgba(255,255,255,.4); margin-bottom:.6rem; }
.resend-ok { margin-top:.6rem; font-size:.82rem; color:#34d399; font-weight:600; text-align:center; }
.card-footer { margin-top:1.3rem; text-align:center; }
.back-link { font-size:.82rem; color:rgba(255,255,255,.4); text-decoration:none; }
.back-link:hover { color:rgba(255,255,255,.75); }
</style>