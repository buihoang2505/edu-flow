<template>
  <div class="vp-wrap">

    <!-- ── Video Player ─────────────────────────────────────────────── -->
    <div
        class="vp-player"
        ref="playerWrap"
        @mousemove="onMouseMove"
        @mouseleave="onMouseLeave"
        @click.self="togglePlay"
        @dblclick.self="toggleFullscreen"
        @keydown="onKeyDown"
        tabindex="0"
    >
      <!-- YouTube -->
      <iframe
          v-if="isYoutube"
          :src="youtubeEmbedUrl"
          class="vp-iframe"
          allow="accelerometer; autoplay; clipboard-write; encrypted-media; gyroscope; picture-in-picture"
          allowfullscreen
          loading="lazy"
      ></iframe>

      <!-- HTML5 video -->
      <video
          v-else-if="isVideoFile"
          ref="videoEl"
          :src="url"
          class="vp-video"
          preload="metadata"
          @timeupdate="onTimeUpdate"
          @loadedmetadata="onLoaded"
          @ended="onEnded"
          @waiting="buffering = true"
          @canplay="buffering = false"
          @play="isPlaying = true"
          @pause="isPlaying = false"
      >
        <track
            v-if="subtitleUrl"
            kind="subtitles"
            :src="subtitleUrl"
            srclang="vi"
            label="Tiếng Việt"
            default
        />
        Trình duyệt không hỗ trợ video.
      </video>

      <!-- Fallback -->
      <a v-else :href="url" target="_blank" class="vp-link">
        <svg width="15" height="15" fill="none" stroke="currentColor" stroke-width="2" viewBox="0 0 24 24">
          <polygon points="23 7 16 12 23 17 23 7"/>
          <rect x="1" y="5" width="15" height="14" rx="2" ry="2"/>
        </svg>
        Xem video bài giảng
      </a>

      <!-- ── Custom controls (chỉ cho HTML5) ── -->
      <template v-if="isVideoFile">

        <!-- Buffering spinner -->
        <div v-if="buffering" class="vp-spinner">
          <div class="spinner-ring"></div>
        </div>

        <!-- Seek flash (J/L key) -->
        <transition name="seek-flash">
          <div v-if="seekFlash" :class="['vp-seek-flash', seekFlash]">
            <svg width="24" height="24" fill="currentColor" viewBox="0 0 24 24">
              <path v-if="seekFlash==='left'" d="M11 18V6l-8.5 6 8.5 6zm.5-6l8.5 6V6l-8.5 6z"/>
              <path v-else d="M4 18l8.5-6L4 6v12zm9-12v12l8.5-6L13 6z"/>
            </svg>
            {{ seekFlash === 'left' ? '- 10s' : '+ 10s' }}
          </div>
        </transition>

        <!-- Speed flash -->
        <transition name="fade-top">
          <div v-if="speedFlash" class="vp-speed-flash">{{ playbackRate }}×</div>
        </transition>

        <!-- Controls overlay -->
        <transition name="ctrl-fade">
          <div v-show="showControls || !isPlaying" class="vp-controls" @click.stop>

            <!-- Progress bar -->
            <div
                class="progress-wrap"
                ref="progressWrap"
                @mousedown="startScrub"
                @mousemove="onProgressHover"
                @mouseleave="hoverTime = null"
            >
              <!-- Buffered -->
              <div class="progress-buffered" :style="{ width: bufferedPercent + '%' }"></div>
              <!-- Played -->
              <div class="progress-played" :style="{ width: progressPercent + '%' }">
                <div class="progress-thumb"></div>
              </div>
              <!-- Hover preview -->
              <div v-if="hoverTime !== null" class="progress-tooltip" :style="{ left: hoverPercent + '%' }">
                {{ formatTs(hoverTime) }}
              </div>
            </div>

            <!-- Bottom bar -->
            <div class="ctrl-bar">
              <!-- Left controls -->
              <div class="ctrl-left">

                <!-- Play/Pause -->
                <button class="ctrl-btn" @click="togglePlay" :title="isPlaying ? 'Dừng (Space)' : 'Phát (Space)'">
                  <svg v-if="isPlaying" width="16" height="16" fill="currentColor" viewBox="0 0 24 24">
                    <rect x="6" y="4" width="4" height="16"/><rect x="14" y="4" width="4" height="16"/>
                  </svg>
                  <svg v-else width="16" height="16" fill="currentColor" viewBox="0 0 24 24">
                    <polygon points="5 3 19 12 5 21 5 3"/>
                  </svg>
                </button>

                <!-- Skip back 10s -->
                <button class="ctrl-btn" @click="skip(-10)" title="Tua lùi 10s (J)">
                  <svg width="16" height="16" fill="currentColor" viewBox="0 0 24 24">
                    <path d="M11.99 5V1l-5 5 5 5V7c3.31 0 6 2.69 6 6s-2.69 6-6 6-6-2.69-6-6h-2c0 4.42 3.58 8 8 8s8-3.58 8-8-3.58-8-8-8z"/>
                    <text x="8" y="14" font-size="6" font-weight="bold" fill="currentColor">10</text>
                  </svg>
                </button>

                <!-- Skip forward 10s -->
                <button class="ctrl-btn" @click="skip(10)" title="Tua nhanh 10s (L)">
                  <svg width="16" height="16" fill="currentColor" viewBox="0 0 24 24">
                    <path d="M12.01 5V1l5 5-5 5V7c-3.31 0-6 2.69-6 6s2.69 6 6 6 6-2.69 6-6h2c0 4.42-3.58 8-8 8s-8-3.58-8-8 3.58-8 8-8z"/>
                    <text x="8" y="14" font-size="6" font-weight="bold" fill="currentColor">10</text>
                  </svg>
                </button>

                <!-- Volume -->
                <div class="vol-wrap">
                  <button class="ctrl-btn" @click="toggleMute" :title="isMuted ? 'Bật tiếng (M)' : 'Tắt tiếng (M)'">
                    <svg v-if="isMuted || volume === 0" width="16" height="16" fill="currentColor" viewBox="0 0 24 24">
                      <path d="M16.5 12c0-1.77-1.02-3.29-2.5-4.03v2.21l2.45 2.45c.03-.2.05-.41.05-.63zm2.5 0c0 .94-.2 1.82-.54 2.64l1.51 1.51C20.63 14.91 21 13.5 21 12c0-4.28-2.99-7.86-7-8.77v2.06c2.89.86 5 3.54 5 6.71zM4.27 3L3 4.27 7.73 9H3v6h4l5 5v-6.73l4.25 4.25c-.67.52-1.42.93-2.25 1.18v2.06c1.38-.31 2.63-.95 3.69-1.81L19.73 21 21 19.73l-9-9L4.27 3zM12 4L9.91 6.09 12 8.18V4z"/>
                    </svg>
                    <svg v-else-if="volume < 0.5" width="16" height="16" fill="currentColor" viewBox="0 0 24 24">
                      <path d="M18.5 12c0-1.77-1.02-3.29-2.5-4.03v8.05c1.48-.73 2.5-2.25 2.5-4.02zM5 9v6h4l5 5V4L9 9H5z"/>
                    </svg>
                    <svg v-else width="16" height="16" fill="currentColor" viewBox="0 0 24 24">
                      <path d="M3 9v6h4l5 5V4L7 9H3zm13.5 3c0-1.77-1.02-3.29-2.5-4.03v8.05c1.48-.73 2.5-2.25 2.5-4.02zM14 3.23v2.06c2.89.86 5 3.54 5 6.71s-2.11 5.85-5 6.71v2.06c4.01-.91 7-4.49 7-8.77s-2.99-7.86-7-8.77z"/>
                    </svg>
                  </button>
                  <input
                      type="range" min="0" max="1" step="0.05"
                      :value="isMuted ? 0 : volume"
                      class="vol-slider"
                      @input="onVolumeChange"
                      title="Âm lượng"
                  />
                </div>

                <!-- Time display -->
                <span class="ctrl-time">{{ currentFormatted }} / {{ durationFormatted }}</span>
              </div>

              <!-- Right controls -->
              <div class="ctrl-right">

                <!-- Subtitle toggle -->
                <button
                    v-if="subtitleUrl || hasNativeSubtitle"
                    :class="['ctrl-btn', { active: subtitleOn }]"
                    @click="toggleSubtitle"
                    title="Phụ đề (C)"
                >
                  <svg width="16" height="16" fill="currentColor" viewBox="0 0 24 24">
                    <path d="M20 4H4c-1.1 0-2 .9-2 2v12c0 1.1.9 2 2 2h16c1.1 0 2-.9 2-2V6c0-1.1-.9-2-2-2zm-8 11H5v-2h7v2zm7 0h-5v-2h5v2zm0-4H5V9h14v2z"/>
                  </svg>
                </button>

                <!-- Playback speed -->
                <div class="speed-wrap" ref="speedMenu">
                  <button class="ctrl-btn speed-btn" @click="toggleSpeedMenu" title="Tốc độ phát">
                    {{ playbackRate }}×
                  </button>
                  <div v-if="showSpeedMenu" class="speed-menu">
                    <div class="speed-menu-title">Tốc độ phát</div>
                    <button
                        v-for="s in speedOptions"
                        :key="s"
                        :class="['speed-opt', { active: playbackRate === s }]"
                        @click="setSpeed(s)"
                    >
                      {{ s === 1 ? 'Bình thường' : s + '×' }}
                      <svg v-if="playbackRate === s" width="12" height="12" fill="currentColor" viewBox="0 0 24 24">
                        <polyline points="20 6 9 17 4 12"/>
                      </svg>
                    </button>
                  </div>
                </div>

                <!-- Fullscreen -->
                <button class="ctrl-btn" @click="toggleFullscreen" title="Toàn màn hình (F)">
                  <svg v-if="!isFullscreen" width="16" height="16" fill="currentColor" viewBox="0 0 24 24">
                    <path d="M7 14H5v5h5v-2H7v-3zm-2-4h2V7h3V5H5v5zm12 7h-3v2h5v-5h-2v3zM14 5v2h3v3h2V5h-5z"/>
                  </svg>
                  <svg v-else width="16" height="16" fill="currentColor" viewBox="0 0 24 24">
                    <path d="M5 16h3v3h2v-5H5v2zm3-8H5v2h5V5H8v3zm6 11h2v-3h3v-2h-5v5zm2-11V5h-2v5h5V8h-3z"/>
                  </svg>
                </button>

              </div>
            </div>
          </div>
        </transition>

        <!-- Subtitle upload button (khi không có subtitle URL) -->
        <div v-if="!subtitleUrl && !hasNativeSubtitle && showControls" class="vp-subtitle-hint" @click.stop>
          <label class="subtitle-upload-btn" title="Tải phụ đề (.vtt, .srt)">
            <svg width="13" height="13" fill="none" stroke="currentColor" stroke-width="2" viewBox="0 0 24 24">
              <path d="M21 15v4a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-4"/>
              <polyline points="17 8 12 3 7 8"/>
              <line x1="12" y1="3" x2="12" y2="15"/>
            </svg>
            Tải phụ đề
            <input type="file" accept=".vtt,.srt" @change="onSubtitleUpload" style="display:none" />
          </label>
        </div>

      </template>
    </div>

    <!-- ── Keyboard shortcuts hint ──────────────────────────────────── -->
    <div v-if="isVideoFile" class="vp-shortcuts">
      <span class="shortcut-item"><kbd>Space</kbd> Phát/Dừng</span>
      <span class="shortcut-item"><kbd>J</kbd> -10s</span>
      <span class="shortcut-item"><kbd>L</kbd> +10s</span>
      <span class="shortcut-item"><kbd>↑↓</kbd> Âm lượng</span>
      <span class="shortcut-item"><kbd>F</kbd> Toàn màn hình</span>
      <span class="shortcut-item"><kbd>M</kbd> Tắt tiếng</span>
      <span class="shortcut-item"><kbd>&lt; &gt;</kbd> Tốc độ</span>
    </div>

    <!-- ── Note system ──────────────────────────────────────────────── -->
    <div v-if="lessonId && canNote" class="note-section">

      <div class="note-header">
        <div class="note-title">
          <svg width="14" height="14" fill="none" stroke="currentColor" stroke-width="2" viewBox="0 0 24 24">
            <path d="M11 4H4a2 2 0 0 0-2 2v14a2 2 0 0 0 2 2h14a2 2 0 0 0 2-2v-7"/>
            <path d="M18.5 2.5a2.121 2.121 0 0 1 3 3L12 15l-4 1 1-4 9.5-9.5z"/>
          </svg>
          Ghi chú
          <span class="note-count" v-if="notes.length">{{ notes.length }}</span>
        </div>
        <button
            v-if="!isYoutube"
            class="btn-add-note"
            @click="openAddNote"
            :title="`Ghi chú tại ${currentFormatted}`"
        >
          <svg width="13" height="13" fill="none" stroke="currentColor" stroke-width="2.5" viewBox="0 0 24 24">
            <line x1="12" y1="5" x2="12" y2="19"/><line x1="5" y1="12" x2="19" y2="12"/>
          </svg>
          + Ghi chú<template v-if="isVideoFile"> · {{ currentFormatted }}</template>
        </button>
        <span v-else class="note-yt-hint">YouTube không hỗ trợ ghi chú theo timestamp</span>
      </div>

      <div v-if="showForm" class="note-form">
        <div class="note-form-ts">
          <svg width="12" height="12" fill="none" stroke="currentColor" stroke-width="2" viewBox="0 0 24 24">
            <circle cx="12" cy="12" r="10"/><polyline points="12 6 12 12 16 14"/>
          </svg>
          {{ editingNote ? formatTs(editingNote.timestampSeconds) : currentFormatted }}
        </div>
        <textarea
            ref="noteInput"
            v-model="noteContent"
            class="note-textarea"
            placeholder="Ghi chú của bạn..."
            rows="3"
            @keydown.ctrl.enter="saveNote"
            @keydown.meta.enter="saveNote"
        ></textarea>
        <div class="note-form-actions">
          <span class="note-form-hint">Ctrl+Enter để lưu</span>
          <button class="btn-cancel" @click="cancelForm">Hủy</button>
          <button class="btn-save" @click="saveNote" :disabled="!noteContent.trim() || saving">
            {{ saving ? '...' : (editingNote ? 'Cập nhật' : 'Lưu ghi chú') }}
          </button>
        </div>
      </div>

      <div v-if="notes.length" class="note-list">
        <div v-for="note in notes" :key="note.id" class="note-item">
          <button class="note-ts-btn" @click="seekTo(note.timestampSeconds)" :title="`Nhảy đến ${note.timestampFormatted}`">
            {{ note.timestampFormatted }}
          </button>
          <div class="note-body">
            <p class="note-content">{{ note.content }}</p>
            <span class="note-date">{{ formatDate(note.updatedAt || note.createdAt) }}</span>
          </div>
          <div class="note-actions">
            <button class="note-act-btn" @click="startEdit(note)" title="Sửa">
              <svg width="12" height="12" fill="none" stroke="currentColor" stroke-width="2" viewBox="0 0 24 24">
                <path d="M11 4H4a2 2 0 0 0-2 2v14a2 2 0 0 0 2 2h14a2 2 0 0 0 2-2v-7"/>
                <path d="M18.5 2.5a2.121 2.121 0 0 1 3 3L12 15l-4 1 1-4 9.5-9.5z"/>
              </svg>
            </button>
            <button class="note-act-btn delete" @click="deleteNote(note.id)" title="Xóa">
              <svg width="12" height="12" fill="none" stroke="currentColor" stroke-width="2" viewBox="0 0 24 24">
                <polyline points="3 6 5 6 21 6"/><path d="M19 6l-1 14H6L5 6"/>
                <path d="M10 11v6M14 11v6"/><path d="M9 6V4h6v2"/>
              </svg>
            </button>
          </div>
        </div>
      </div>

      <div v-else-if="!showForm" class="note-empty">
        <span>Chưa có ghi chú nào.</span>
        <span v-if="!isYoutube"> Nhấn nút <strong>+ Ghi chú</strong> phía trên để thêm.</span>
      </div>

    </div>
  </div>
</template>

<script setup>
import { ref, computed, watch, nextTick, onMounted, onUnmounted } from 'vue'
import api from '../services/api'

const props = defineProps({
  url:      { type: String, required: true },
  lessonId: { type: [Number, String], default: null },
  canNote:  { type: Boolean, default: false },
})

const emit = defineEmits(['ended'])

// ── Refs ────────────────────────────────────────────────────────────────────
const videoEl      = ref(null)
const playerWrap   = ref(null)
const progressWrap = ref(null)
const speedMenu    = ref(null)
const noteInput    = ref(null)

// ── Video state ─────────────────────────────────────────────────────────────
const isPlaying    = ref(false)
const currentSeconds = ref(0)
const duration     = ref(0)
const buffering    = ref(false)
const isMuted      = ref(false)
const volume       = ref(1)
const isFullscreen = ref(false)
const playbackRate = ref(1)
const showSpeedMenu = ref(false)
const showControls = ref(true)
const seekFlash    = ref(null)   // 'left' | 'right' | null
const speedFlash   = ref(false)
const hoverTime    = ref(null)
const hoverPercent = ref(0)
const scrubbing    = ref(false)
const bufferedPercent = ref(0)

// Subtitle
const subtitleUrl      = ref(null)   // URL file .vtt ngoài
const hasNativeSubtitle = ref(false) // Track element đã có trong video tag
const subtitleOn       = ref(true)

let hideTimer = null
let seekFlashTimer = null
let speedFlashTimer = null

const speedOptions = [0.5, 0.75, 1, 1.25, 1.5, 1.75, 2]

// ── Computed ────────────────────────────────────────────────────────────────
const isYoutube   = computed(() => /youtube\.com|youtu\.be/.test(props.url))
const isVideoFile = computed(() =>
    /cloudinary\.com/.test(props.url) ||
    /\.(mp4|webm|mov|avi|mkv)(\?.*)?$/i.test(props.url)
)

const youtubeEmbedUrl = computed(() => {
  if (!isYoutube.value) return ''
  let videoId = ''
  const url = props.url
  if (url.includes('youtu.be/'))              videoId = url.split('youtu.be/')[1]?.split('?')[0]
  else if (url.includes('youtube.com/shorts/')) videoId = url.split('shorts/')[1]?.split('?')[0]
  else videoId = new URLSearchParams(new URL(url).search).get('v') || ''
  return videoId ? `https://www.youtube.com/embed/${videoId}?rel=0&modestbranding=1` : ''
})

const progressPercent = computed(() =>
    duration.value ? (currentSeconds.value / duration.value) * 100 : 0
)

const currentFormatted = computed(() => formatTs(currentSeconds.value))
const durationFormatted = computed(() => formatTs(Math.floor(duration.value)))

// ── Helpers ─────────────────────────────────────────────────────────────────
function formatTs(seconds) {
  const s = Math.max(0, Math.floor(seconds))
  const m = Math.floor(s / 60)
  const sec = s % 60
  return `${String(m).padStart(2, '0')}:${String(sec).padStart(2, '0')}`
}

// ── Video event handlers ─────────────────────────────────────────────────────
function onTimeUpdate() {
  if (!videoEl.value) return
  currentSeconds.value = Math.floor(videoEl.value.currentTime)
  // Update buffered
  const buf = videoEl.value.buffered
  if (buf.length && duration.value) {
    bufferedPercent.value = (buf.end(buf.length - 1) / duration.value) * 100
  }
}

function onLoaded() {
  if (videoEl.value) duration.value = videoEl.value.duration || 0
  // Check if video has native text tracks
  hasNativeSubtitle.value = videoEl.value?.textTracks?.length > 0
}

function onEnded() {
  isPlaying.value = false
  showControls.value = true
  emit('ended')
}

// ── Playback controls ────────────────────────────────────────────────────────
function togglePlay() {
  if (!videoEl.value) return
  videoEl.value.paused ? videoEl.value.play() : videoEl.value.pause()
}

function skip(seconds) {
  if (!videoEl.value) return
  videoEl.value.currentTime = Math.max(0, Math.min(duration.value, videoEl.value.currentTime + seconds))
  // Flash indicator
  seekFlash.value = seconds < 0 ? 'left' : 'right'
  clearTimeout(seekFlashTimer)
  seekFlashTimer = setTimeout(() => seekFlash.value = null, 700)
}

function seekTo(seconds) {
  if (videoEl.value) {
    videoEl.value.currentTime = seconds
    videoEl.value.play()
  }
}

function toggleMute() {
  if (!videoEl.value) return
  videoEl.value.muted = !videoEl.value.muted
  isMuted.value = videoEl.value.muted
}

function onVolumeChange(e) {
  if (!videoEl.value) return
  const v = parseFloat(e.target.value)
  volume.value = v
  videoEl.value.volume = v
  isMuted.value = v === 0
  videoEl.value.muted = v === 0
}

// ── Speed ────────────────────────────────────────────────────────────────────
function toggleSpeedMenu() { showSpeedMenu.value = !showSpeedMenu.value }

function setSpeed(rate) {
  playbackRate.value = rate
  if (videoEl.value) videoEl.value.playbackRate = rate
  showSpeedMenu.value = false
  // Flash
  speedFlash.value = true
  clearTimeout(speedFlashTimer)
  speedFlashTimer = setTimeout(() => speedFlash.value = false, 1000)
}

function changeSpeedBy(delta) {
  const idx = speedOptions.indexOf(playbackRate.value)
  const next = speedOptions[Math.max(0, Math.min(speedOptions.length - 1, idx + delta))]
  if (next !== playbackRate.value) setSpeed(next)
}

// ── Fullscreen ───────────────────────────────────────────────────────────────
function toggleFullscreen() {
  if (!playerWrap.value) return
  if (!document.fullscreenElement) {
    playerWrap.value.requestFullscreen?.()
  } else {
    document.exitFullscreen?.()
  }
}

// ── Subtitle ─────────────────────────────────────────────────────────────────
function toggleSubtitle() {
  subtitleOn.value = !subtitleOn.value
  if (videoEl.value) {
    const tracks = videoEl.value.textTracks
    for (let i = 0; i < tracks.length; i++) {
      tracks[i].mode = subtitleOn.value ? 'showing' : 'hidden'
    }
  }
}

function onSubtitleUpload(e) {
  const file = e.target.files[0]
  if (!file) return
  // Nếu là .srt thì convert sang .vtt đơn giản
  const reader = new FileReader()
  reader.onload = (ev) => {
    let text = ev.target.result
    if (file.name.endsWith('.srt')) text = srtToVtt(text)
    const blob = new Blob([text], { type: 'text/vtt' })
    subtitleUrl.value = URL.createObjectURL(blob)
    hasNativeSubtitle.value = true
    subtitleOn.value = true
  }
  reader.readAsText(file, 'UTF-8')
}

function srtToVtt(srt) {
  return 'WEBVTT\n\n' + srt
      .replace(/\r\n/g, '\n').replace(/\r/g, '\n')
      .replace(/(\d{2}:\d{2}:\d{2}),(\d{3})/g, '$1.$2')
      .trim()
}

// ── Progress bar scrubbing ───────────────────────────────────────────────────
function startScrub(e) {
  scrubbing.value = true
  doScrub(e)
  window.addEventListener('mousemove', doScrub)
  window.addEventListener('mouseup', stopScrub)
}

function doScrub(e) {
  if (!scrubbing.value || !progressWrap.value || !videoEl.value) return
  const rect = progressWrap.value.getBoundingClientRect()
  const pct = Math.max(0, Math.min(1, (e.clientX - rect.left) / rect.width))
  videoEl.value.currentTime = pct * duration.value
}

function stopScrub() {
  scrubbing.value = false
  window.removeEventListener('mousemove', doScrub)
  window.removeEventListener('mouseup', stopScrub)
}

function onProgressHover(e) {
  if (!progressWrap.value || !duration.value) return
  const rect = progressWrap.value.getBoundingClientRect()
  const pct = Math.max(0, Math.min(1, (e.clientX - rect.left) / rect.width))
  hoverPercent.value = pct * 100
  hoverTime.value = pct * duration.value
}

// ── Mouse show/hide controls ─────────────────────────────────────────────────
function onMouseMove() {
  showControls.value = true
  clearTimeout(hideTimer)
  if (isPlaying.value) {
    hideTimer = setTimeout(() => { showControls.value = false }, 2500)
  }
}

function onMouseLeave() {
  if (isPlaying.value) {
    clearTimeout(hideTimer)
    hideTimer = setTimeout(() => { showControls.value = false }, 800)
  }
}

// ── Keyboard shortcuts ───────────────────────────────────────────────────────
function onKeyDown(e) {
  if (!isVideoFile.value) return
  // Ignore khi đang gõ trong textarea/input
  if (['INPUT', 'TEXTAREA'].includes(e.target.tagName)) return

  switch (e.key) {
    case ' ':
    case 'k':
    case 'K':
      e.preventDefault()
      togglePlay()
      break
    case 'j':
    case 'J':
      e.preventDefault()
      skip(-10)
      break
    case 'l':
    case 'L':
      e.preventDefault()
      skip(10)
      break
    case 'ArrowLeft':
      e.preventDefault()
      skip(-5)
      break
    case 'ArrowRight':
      e.preventDefault()
      skip(5)
      break
    case 'ArrowUp':
      e.preventDefault()
      if (videoEl.value) {
        const v = Math.min(1, videoEl.value.volume + 0.1)
        videoEl.value.volume = v
        volume.value = v
      }
      break
    case 'ArrowDown':
      e.preventDefault()
      if (videoEl.value) {
        const v = Math.max(0, videoEl.value.volume - 0.1)
        videoEl.value.volume = v
        volume.value = v
      }
      break
    case 'f':
    case 'F':
      e.preventDefault()
      toggleFullscreen()
      break
    case 'm':
    case 'M':
      e.preventDefault()
      toggleMute()
      break
    case 'c':
    case 'C':
      e.preventDefault()
      if (subtitleUrl.value || hasNativeSubtitle.value) toggleSubtitle()
      break
    case '>':
      e.preventDefault()
      changeSpeedBy(1)
      break
    case '<':
      e.preventDefault()
      changeSpeedBy(-1)
      break
  }
}

// ── Fullscreen listener ───────────────────────────────────────────────────────
function onFullscreenChange() {
  isFullscreen.value = !!document.fullscreenElement
}

// ── Click outside speed menu ─────────────────────────────────────────────────
function onDocClick(e) {
  if (speedMenu.value && !speedMenu.value.contains(e.target)) {
    showSpeedMenu.value = false
  }
}

// ── Lifecycle ────────────────────────────────────────────────────────────────
onMounted(() => {
  document.addEventListener('fullscreenchange', onFullscreenChange)
  document.addEventListener('click', onDocClick)
  loadNotes()
})

onUnmounted(() => {
  document.removeEventListener('fullscreenchange', onFullscreenChange)
  document.removeEventListener('click', onDocClick)
  clearTimeout(hideTimer)
  clearTimeout(seekFlashTimer)
  clearTimeout(speedFlashTimer)
  window.removeEventListener('mousemove', doScrub)
  window.removeEventListener('mouseup', stopScrub)
})

watch(() => props.lessonId, () => {
  notes.value = []
  cancelForm()
  loadNotes()
})

// ── Note state (unchanged logic) ─────────────────────────────────────────────
const notes       = ref([])
const showForm    = ref(false)
const noteContent = ref('')
const editingNote = ref(null)
const saving      = ref(false)

async function loadNotes() {
  if (!props.lessonId || !props.canNote) return
  try {
    const r = await api.get(`/video-notes?lessonId=${props.lessonId}`)
    notes.value = r.data
  } catch (e) {
    console.warn('[VideoNote] Load failed:', e.message)
  }
}

function openAddNote() {
  editingNote.value = null
  noteContent.value = ''
  showForm.value    = true
  nextTick(() => noteInput.value?.focus())
}

function startEdit(note) {
  editingNote.value = note
  noteContent.value = note.content
  showForm.value    = true
  nextTick(() => noteInput.value?.focus())
}

function cancelForm() {
  showForm.value    = false
  editingNote.value = null
  noteContent.value = ''
}

async function saveNote() {
  if (!noteContent.value.trim() || saving.value) return
  saving.value = true
  try {
    if (editingNote.value) {
      const r = await api.put(`/video-notes/${editingNote.value.id}`, {
        lessonId:         props.lessonId,
        timestampSeconds: editingNote.value.timestampSeconds,
        content:          noteContent.value.trim(),
      })
      const idx = notes.value.findIndex(n => n.id === editingNote.value.id)
      if (idx !== -1) notes.value[idx] = r.data
    } else {
      const r = await api.post('/video-notes', {
        lessonId:         props.lessonId,
        timestampSeconds: currentSeconds.value,
        content:          noteContent.value.trim(),
      })
      notes.value = [...notes.value, r.data].sort((a, b) => a.timestampSeconds - b.timestampSeconds)
    }
    cancelForm()
  } catch (e) {
    console.error('[VideoNote] Save failed:', e.message)
  } finally {
    saving.value = false
  }
}

async function deleteNote(noteId) {
  if (!confirm('Xóa ghi chú này?')) return
  try {
    await api.delete(`/video-notes/${noteId}`)
    notes.value = notes.value.filter(n => n.id !== noteId)
  } catch (e) {
    console.error('[VideoNote] Delete failed:', e.message)
  }
}

function formatDate(dateStr) {
  if (!dateStr) return ''
  return new Date(dateStr).toLocaleDateString('vi-VN', {
    day: '2-digit', month: '2-digit', hour: '2-digit', minute: '2-digit'
  })
}
</script>

<style scoped>
/* ── Wrap ──────────────────────────────────────────────────────────────── */
.vp-wrap {
  width: 100%;
  background: transparent;
}

/* ── Player container ──────────────────────────────────────────────────── */
.vp-player {
  aspect-ratio: 16 / 9;
  position: relative;
  background: #000;
  border-radius: 10px;
  overflow: hidden;
  outline: none;
}

.vp-player:focus { outline: none; }

.vp-iframe,
.vp-video {
  width: 100%;
  height: 100%;
  border: none;
  display: block;
}

.vp-link {
  display: inline-flex; align-items: center; gap: .45rem;
  font-size: .83rem; font-weight: 700; color: var(--accent);
  background: var(--accent-light); border: 1px solid #bfdbfe;
  border-radius: 8px; padding: .45rem 1rem;
  text-decoration: none; transition: background .15s;
  position: absolute; top: 50%; left: 50%; transform: translate(-50%, -50%);
}
.vp-link:hover { background: #bfdbfe; }

/* ── Buffering spinner ─────────────────────────────────────────────────── */
.vp-spinner {
  position: absolute; inset: 0; display: flex;
  align-items: center; justify-content: center;
  pointer-events: none; z-index: 5;
}
.spinner-ring {
  width: 40px; height: 40px; border-radius: 50%;
  border: 3px solid rgba(255,255,255,.2);
  border-top-color: #fff;
  animation: spin .8s linear infinite;
}
@keyframes spin { to { transform: rotate(360deg); } }

/* ── Seek flash ────────────────────────────────────────────────────────── */
.vp-seek-flash {
  position: absolute; top: 50%; transform: translateY(-50%);
  background: rgba(0,0,0,.6); color: #fff; border-radius: 8px;
  padding: .5rem .9rem; display: flex; align-items: center; gap: .4rem;
  font-size: .82rem; font-weight: 700; pointer-events: none; z-index: 10;
  backdrop-filter: blur(4px);
}
.vp-seek-flash.left { left: 10%; }
.vp-seek-flash.right { right: 10%; }

.seek-flash-enter-active, .seek-flash-leave-active { transition: opacity .2s; }
.seek-flash-enter-from, .seek-flash-leave-to { opacity: 0; }

/* ── Speed flash ───────────────────────────────────────────────────────── */
.vp-speed-flash {
  position: absolute; top: 1rem; left: 50%; transform: translateX(-50%);
  background: rgba(0,0,0,.7); color: #fff; border-radius: 6px;
  padding: .35rem .8rem; font-size: .85rem; font-weight: 800;
  pointer-events: none; z-index: 10; letter-spacing: .04em;
}
.fade-top-enter-active, .fade-top-leave-active { transition: opacity .3s, transform .3s; }
.fade-top-enter-from, .fade-top-leave-to { opacity: 0; transform: translateX(-50%) translateY(-8px); }

/* ── Controls overlay ──────────────────────────────────────────────────── */
.vp-controls {
  position: absolute; bottom: 0; left: 0; right: 0; z-index: 10;
  background: linear-gradient(transparent, rgba(0,0,0,.7) 40%);
  padding: 2rem .75rem .65rem;
}

.ctrl-fade-enter-active, .ctrl-fade-leave-active { transition: opacity .25s; }
.ctrl-fade-enter-from, .ctrl-fade-leave-to { opacity: 0; }

/* ── Progress bar ──────────────────────────────────────────────────────── */
.progress-wrap {
  position: relative; height: 4px; background: rgba(255,255,255,.3);
  border-radius: 2px; cursor: pointer; margin-bottom: .5rem;
  transition: height .15s;
}
.progress-wrap:hover { height: 6px; }

.progress-buffered {
  position: absolute; left: 0; top: 0; height: 100%;
  background: rgba(255,255,255,.35); border-radius: 2px;
  transition: width .5s linear; pointer-events: none;
}

.progress-played {
  position: absolute; left: 0; top: 0; height: 100%;
  background: var(--accent, #2563eb); border-radius: 2px;
  pointer-events: none;
}

.progress-thumb {
  position: absolute; right: -6px; top: 50%; transform: translateY(-50%);
  width: 12px; height: 12px; border-radius: 50%; background: #fff;
  opacity: 0; transition: opacity .15s;
}
.progress-wrap:hover .progress-thumb { opacity: 1; }

.progress-tooltip {
  position: absolute; bottom: 10px; transform: translateX(-50%);
  background: rgba(0,0,0,.8); color: #fff;
  border-radius: 4px; padding: .15rem .45rem;
  font-size: .7rem; font-weight: 700; font-family: monospace;
  pointer-events: none; white-space: nowrap;
}

/* ── Control bar ───────────────────────────────────────────────────────── */
.ctrl-bar {
  display: flex; align-items: center;
  justify-content: space-between; gap: .25rem;
}

.ctrl-left, .ctrl-right {
  display: flex; align-items: center; gap: .15rem;
}

.ctrl-btn {
  background: none; border: none; color: #fff;
  padding: .4rem; border-radius: 5px; cursor: pointer;
  display: flex; align-items: center; justify-content: center;
  transition: background .15s; font-size: .78rem; font-weight: 700;
}
.ctrl-btn:hover { background: rgba(255,255,255,.15); }
.ctrl-btn.active { color: var(--accent, #2563eb); }

/* ── Volume ──────────────────────────────────────────────────────────────── */
.vol-wrap {
  display: flex; align-items: center; gap: .1rem;
}

.vol-slider {
  width: 0; opacity: 0; overflow: hidden;
  transition: width .2s, opacity .2s;
  accent-color: var(--accent, #2563eb);
}
.vol-wrap:hover .vol-slider { width: 60px; opacity: 1; }

/* ── Time ───────────────────────────────────────────────────────────────── */
.ctrl-time {
  font-size: .72rem; color: rgba(255,255,255,.85);
  font-family: monospace; white-space: nowrap; padding: 0 .35rem;
}

/* ── Speed ──────────────────────────────────────────────────────────────── */
.speed-wrap { position: relative; }

.speed-btn { min-width: 36px; letter-spacing: .02em; }

.speed-menu {
  position: absolute; bottom: calc(100% + 6px); right: 0;
  background: rgba(20,20,20,.96); backdrop-filter: blur(8px);
  border: 1px solid rgba(255,255,255,.12); border-radius: 10px;
  padding: .4rem 0; min-width: 130px; z-index: 20;
}

.speed-menu-title {
  font-size: .66rem; font-weight: 700; color: rgba(255,255,255,.45);
  text-transform: uppercase; letter-spacing: .07em;
  padding: .25rem .75rem .35rem;
}

.speed-opt {
  display: flex; align-items: center; justify-content: space-between;
  width: 100%; background: none; border: none; color: rgba(255,255,255,.85);
  font-size: .82rem; padding: .42rem .75rem; cursor: pointer;
  font-family: inherit; transition: background .12s; text-align: left;
}
.speed-opt:hover { background: rgba(255,255,255,.1); }
.speed-opt.active { color: var(--accent, #3b82f6); font-weight: 700; }

/* ── Subtitle hint ──────────────────────────────────────────────────────── */
.vp-subtitle-hint {
  position: absolute; top: .65rem; right: .75rem; z-index: 10;
}

.subtitle-upload-btn {
  display: inline-flex; align-items: center; gap: .35rem;
  background: rgba(0,0,0,.55); color: rgba(255,255,255,.8);
  backdrop-filter: blur(4px); border: 1px solid rgba(255,255,255,.18);
  border-radius: 6px; padding: .32rem .65rem;
  font-size: .72rem; font-weight: 600; cursor: pointer;
  transition: all .15s;
}
.subtitle-upload-btn:hover {
  background: rgba(0,0,0,.75); color: #fff;
}

/* ── Keyboard shortcuts bar ─────────────────────────────────────────────── */
.vp-shortcuts {
  display: flex; flex-wrap: wrap; gap: .3rem .9rem;
  padding: .5rem .25rem .25rem;
}

.shortcut-item {
  display: inline-flex; align-items: center; gap: .3rem;
  font-size: .68rem; color: var(--muted, #6b7280);
}

kbd {
  display: inline-flex; align-items: center; justify-content: center;
  background: var(--surface2, #f1f5f9);
  border: 1px solid var(--border, #e2e8f0);
  border-bottom-width: 2px;
  border-radius: 4px; padding: .08rem .32rem;
  font-size: .65rem; font-family: monospace; font-weight: 700;
  color: var(--text2, #374151); min-width: 18px;
}

/* ── Note section (unchanged) ───────────────────────────────────────────── */
.note-section {
  background: var(--surface, #fff);
  border: 1.5px solid var(--border, #e2e8f0);
  border-top: none; border-radius: 0 0 10px 10px;
  padding: .9rem 1rem;
}
.note-header {
  display: flex; align-items: center; justify-content: space-between;
  margin-bottom: .75rem;
}
.note-title {
  display: flex; align-items: center; gap: .4rem;
  font-size: .8rem; font-weight: 700; color: var(--text2, #374151);
}
.note-count {
  background: var(--accent-light, #eff6ff); color: var(--accent, #2563eb);
  border-radius: 100px; font-size: .68rem; font-weight: 700; padding: .1rem .45rem;
}
.btn-add-note {
  display: flex; align-items: center; gap: .35rem;
  background: var(--accent, #2563eb); color: #fff;
  border: none; border-radius: 7px; padding: .32rem .75rem;
  font-size: .75rem; font-weight: 700; cursor: pointer;
  transition: background .15s; font-family: inherit;
}
.btn-add-note:hover { background: #1d4ed8; }
.note-yt-hint { font-size: .72rem; color: var(--muted, #6b7280); font-style: italic; }
.note-form {
  background: var(--surface2, #f8faff);
  border: 1.5px solid var(--border, #e2e8f0);
  border-radius: 10px; padding: .75rem; margin-bottom: .75rem;
}
.note-form-ts {
  display: flex; align-items: center; gap: .35rem;
  font-size: .72rem; font-weight: 700; color: var(--accent, #2563eb);
  margin-bottom: .5rem; font-family: monospace;
}
.note-textarea {
  width: 100%; background: var(--surface, #fff);
  border: 1.5px solid var(--border, #e2e8f0); border-radius: 8px;
  padding: .55rem .75rem; font-size: .83rem; color: var(--text, #111827);
  font-family: inherit; resize: vertical; outline: none;
  transition: border-color .15s; box-sizing: border-box;
}
.note-textarea:focus { border-color: var(--accent, #2563eb); }
.note-form-actions { display: flex; align-items: center; gap: .5rem; margin-top: .5rem; }
.note-form-hint { flex: 1; font-size: .69rem; color: var(--muted, #6b7280); }
.btn-cancel {
  background: var(--surface, #fff); border: 1.5px solid var(--border, #e2e8f0);
  border-radius: 7px; padding: .3rem .7rem; font-size: .77rem; font-weight: 600;
  cursor: pointer; font-family: inherit; color: var(--muted, #6b7280); transition: all .15s;
}
.btn-cancel:hover { border-color: #94a3b8; color: #374151; }
.btn-save {
  background: var(--accent, #2563eb); color: #fff; border: none;
  border-radius: 7px; padding: .3rem .85rem; font-size: .77rem; font-weight: 700;
  cursor: pointer; font-family: inherit; transition: background .15s;
}
.btn-save:hover:not(:disabled) { background: #1d4ed8; }
.btn-save:disabled { opacity: .5; cursor: not-allowed; }
.note-list { display: flex; flex-direction: column; gap: .45rem; }
.note-item {
  display: flex; align-items: flex-start; gap: .65rem;
  padding: .6rem .5rem; border-radius: 8px; transition: background .15s;
}
.note-item:hover { background: var(--surface2, #f8faff); }
.note-ts-btn {
  flex-shrink: 0; background: var(--accent-light, #eff6ff);
  color: var(--accent, #2563eb); border: 1px solid #bfdbfe;
  border-radius: 6px; padding: .2rem .5rem;
  font-size: .7rem; font-weight: 700; cursor: pointer;
  font-family: monospace; transition: all .15s; white-space: nowrap;
}
.note-ts-btn:hover { background: var(--accent, #2563eb); color: #fff; border-color: var(--accent, #2563eb); }
.note-body { flex: 1; min-width: 0; }
.note-content { font-size: .82rem; color: var(--text2, #374151); line-height: 1.55; margin: 0 0 .2rem; word-break: break-word; }
.note-date { font-size: .68rem; color: var(--muted, #6b7280); }
.note-actions { display: flex; gap: .25rem; flex-shrink: 0; opacity: 0; transition: opacity .15s; }
.note-item:hover .note-actions { opacity: 1; }
.note-act-btn {
  background: none; border: 1px solid transparent;
  border-radius: 5px; padding: .2rem .3rem; cursor: pointer;
  color: var(--muted, #6b7280); transition: all .15s;
  display: flex; align-items: center;
}
.note-act-btn:hover { background: var(--surface2, #f1f5f9); border-color: var(--border, #e2e8f0); color: #374151; }
.note-act-btn.delete:hover { background: #fef2f2; color: #dc2626; border-color: #fca5a5; }
.note-empty { font-size: .78rem; color: var(--muted, #6b7280); padding: .5rem 0; text-align: center; }
</style>