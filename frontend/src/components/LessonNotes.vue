<template>
  <div class="ln-root">

    <!-- Header -->
    <div class="ln-header">
      <div class="ln-header-left">
        <svg width="15" height="15" fill="none" stroke="currentColor" stroke-width="2" viewBox="0 0 24 24">
          <path d="M11 4H4a2 2 0 0 0-2 2v14a2 2 0 0 0 2 2h14a2 2 0 0 0 2-2v-7"/>
          <path d="M18.5 2.5a2.121 2.121 0 0 1 3 3L12 15l-4 1 1-4 9.5-9.5z"/>
        </svg>
        <span>Ghi chú của tôi</span>
        <span v-if="!loading" class="ln-count">{{ notes.length }}</span>
      </div>
      <div class="ln-header-right">
        <!-- Filter by lesson -->
        <select v-if="lessons.length > 1" v-model="filterLessonId" class="ln-filter">
          <option :value="null">Tất cả bài học</option>
          <option v-for="l in lessons" :key="l.id" :value="l.id">
            {{ l.title }}
          </option>
        </select>
        <button @click="load" class="ln-refresh" :disabled="loading" title="Làm mới">
          <svg :class="['ln-refresh-icon', {spin: loading}]" width="13" height="13" fill="none" stroke="currentColor" stroke-width="2.5" viewBox="0 0 24 24">
            <polyline points="23 4 23 10 17 10"/>
            <path d="M20.49 15a9 9 0 1 1-2.12-9.36L23 10"/>
          </svg>
        </button>
      </div>
    </div>

    <!-- How-to hint (only when no notes yet) -->
    <div v-if="!loading && !notes.length" class="ln-empty">
      <svg width="36" height="36" fill="none" stroke="currentColor" stroke-width="1.2" viewBox="0 0 24 24">
        <path d="M11 4H4a2 2 0 0 0-2 2v14a2 2 0 0 0 2 2h14a2 2 0 0 0 2-2v-7"/>
        <path d="M18.5 2.5a2.121 2.121 0 0 1 3 3L12 15l-4 1 1-4 9.5-9.5z"/>
      </svg>
      <p class="ln-empty-title">Chưa có ghi chú nào</p>
      <p class="ln-empty-sub">
        Khi đang xem video bài học, nhấn nút
        <strong>+ Ghi chú</strong> ở dưới player để thêm ghi chú tại thời điểm đang xem.
      </p>
    </div>

    <!-- Skeleton -->
    <div v-else-if="loading" class="ln-list">
      <div v-for="i in 4" :key="i" class="ln-sk-item">
        <div class="ln-sk ln-sk-ts"></div>
        <div class="ln-sk ln-sk-body"></div>
      </div>
    </div>

    <!-- Note list -->
    <div v-else class="ln-list">
      <template v-for="group in groupedNotes" :key="'g'+group.lessonId">

        <!-- Lesson group header -->
        <div class="ln-lesson-group">
          <svg width="12" height="12" fill="none" stroke="currentColor" stroke-width="2.5" viewBox="0 0 24 24">
            <rect x="3" y="4" width="18" height="18" rx="2"/>
            <line x1="16" y1="2" x2="16" y2="6"/>
            <line x1="8" y1="2" x2="8" y2="6"/>
            <line x1="3" y1="10" x2="21" y2="10"/>
          </svg>
          <span>{{ group.lessonTitle }}</span>
          <span class="ln-group-count">{{ group.items.length }}</span>
        </div>

        <!-- Notes in this lesson -->
        <div v-for="note in group.items" :key="note.id" class="ln-item" :class="{editing: editingId===note.id}">

          <!-- Timestamp chip -->
          <div class="ln-ts-row">
            <button class="ln-ts-chip" @click="$emit('seek', note.lessonId, note.timestampSeconds)"
                    :title="`Nhảy đến ${note.timestampFormatted}`">
              <svg width="10" height="10" fill="none" stroke="currentColor" stroke-width="2.5" viewBox="0 0 24 24">
                <circle cx="12" cy="12" r="10"/><polyline points="12 6 12 12 16 14"/>
              </svg>
              {{ note.timestampFormatted }}
            </button>
            <span class="ln-created">{{ ago(note.createdAt) }}</span>
            <div class="ln-item-actions">
              <button v-if="editingId !== note.id" @click="startEdit(note)" class="ln-act-btn" title="Sửa">
                <svg width="12" height="12" fill="none" stroke="currentColor" stroke-width="2" viewBox="0 0 24 24">
                  <path d="M11 4H4a2 2 0 0 0-2 2v14a2 2 0 0 0 2 2h14a2 2 0 0 0 2-2v-7"/>
                  <path d="M18.5 2.5a2.121 2.121 0 0 1 3 3L12 15l-4 1 1-4 9.5-9.5z"/>
                </svg>
              </button>
              <button @click="deleteNote(note.id)" class="ln-act-btn ln-act-del" title="Xóa" :disabled="deleting===note.id">
                <svg width="12" height="12" fill="none" stroke="currentColor" stroke-width="2" viewBox="0 0 24 24">
                  <polyline points="3 6 5 6 21 6"/>
                  <path d="M19 6v14a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2V6m3 0V4a1 1 0 0 1 1-1h4a1 1 0 0 1 1 1v2"/>
                </svg>
              </button>
            </div>
          </div>

          <!-- Content — view mode -->
          <p v-if="editingId !== note.id" class="ln-content">{{ note.content }}</p>

          <!-- Content — edit mode -->
          <div v-else class="ln-edit-wrap">
            <textarea
                v-model="editText"
                class="ln-edit-input"
                rows="3"
                maxlength="2000"
                @keydown.ctrl.enter="saveEdit(note)"
                @keydown.esc="cancelEdit"
            ></textarea>
            <div class="ln-edit-actions">
              <span class="ln-char">{{ editText.length }}/2000</span>
              <button class="ln-btn-ghost" @click="cancelEdit">Hủy</button>
              <button class="ln-btn-save" @click="saveEdit(note)"
                      :disabled="!editText.trim() || saving">
                {{ saving ? '...' : 'Lưu' }}
              </button>
            </div>
          </div>

        </div>
      </template>
    </div>

  </div>
</template>

<script setup>
import { ref, computed, onMounted, watch } from 'vue'
import api from '../services/api'

const props = defineProps({
  /** Nếu truyền vào → chỉ hiện notes của 1 lesson cụ thể */
  lessonId: { type: Number, default: null },
  /** Luôn bắt buộc — dùng để lấy danh sách tất cả lesson của khóa */
  courseId: { type: Number, required: true },
  /** Danh sách lessons từ parent (để render filter và group header) */
  lessons: { type: Array, default: () => [] },
})

const emit = defineEmits(['seek'])

// ── State ──────────────────────────────────────────────────────────────────
const notes       = ref([])
const loading     = ref(false)
const saving      = ref(false)
const deleting    = ref(null)
const editingId   = ref(null)
const editText    = ref('')
const filterLessonId = ref(props.lessonId ?? null)

// ── Computed: group notes by lesson ───────────────────────────────────────
const filteredNotes = computed(() => {
  if (!filterLessonId.value) return notes.value
  return notes.value.filter(n => n.lessonId === filterLessonId.value)
})

const groupedNotes = computed(() => {
  const map = new Map()
  filteredNotes.value.forEach(note => {
    if (!map.has(note.lessonId)) {
      map.set(note.lessonId, {
        lessonId:    note.lessonId,
        lessonTitle: note.lessonTitle || `Bài học #${note.lessonId}`,
        items:       []
      })
    }
    map.get(note.lessonId).items.push(note)
  })
  return [...map.values()]
})

// ── Data fetching ──────────────────────────────────────────────────────────
// Backend VideoNoteController: GET /api/video-notes?lessonId=X
// → Chỉ lấy theo lessonId. Ta fetch tất cả lessons song song.
async function load() {
  loading.value = true
  notes.value   = []
  try {
    if (filterLessonId.value) {
      // Single lesson fetch
      const r = await api.get(`/video-notes?lessonId=${filterLessonId.value}`)
      notes.value = Array.isArray(r.data) ? r.data : []
    } else {
      // Fetch tất cả lessons của course song song
      const lessonIds = props.lessons.map(l => l.id)
      if (!lessonIds.length) return
      const results = await Promise.allSettled(
          lessonIds.map(id => api.get(`/video-notes?lessonId=${id}`))
      )
      notes.value = results
          .filter(r => r.status === 'fulfilled')
          .flatMap(r => Array.isArray(r.value.data) ? r.value.data : [])
          // sort: by lesson orderNum then by timestampSeconds
          .sort((a, b) => {
            const la = props.lessons.findIndex(l => l.id === a.lessonId)
            const lb = props.lessons.findIndex(l => l.id === b.lessonId)
            if (la !== lb) return la - lb
            return (a.timestampSeconds ?? 0) - (b.timestampSeconds ?? 0)
          })
    }
  } catch {
    notes.value = []
  } finally {
    loading.value = false
  }
}

// ── Edit ───────────────────────────────────────────────────────────────────
function startEdit(note) {
  editingId.value = note.id
  editText.value  = note.content
}

function cancelEdit() {
  editingId.value = null
  editText.value  = ''
}

async function saveEdit(note) {
  const content = editText.value.trim()
  if (!content) return
  saving.value = true
  try {
    // PUT /api/video-notes/{id}  body: { lessonId, timestampSeconds, content }
    await api.put(`/video-notes/${note.id}`, {
      lessonId:         note.lessonId,
      timestampSeconds: note.timestampSeconds,
      content
    })
    cancelEdit()
    await load()
  } catch {
    // silent – user still sees the form
  } finally {
    saving.value = false
  }
}

// ── Delete ─────────────────────────────────────────────────────────────────
async function deleteNote(id) {
  deleting.value = id
  try {
    await api.delete(`/video-notes/${id}`)
    notes.value = notes.value.filter(n => n.id !== id)
  } catch {
    // silent
  } finally {
    deleting.value = null
  }
}

// ── Time helper ────────────────────────────────────────────────────────────
function ago(iso) {
  if (!iso) return ''
  const diff = Date.now() - new Date(iso).getTime()
  const m = Math.floor(diff / 60000)
  if (m < 1)  return 'Vừa xong'
  if (m < 60) return `${m} phút trước`
  const h = Math.floor(m / 60)
  if (h < 24) return `${h} giờ trước`
  const d = Math.floor(h / 24)
  if (d < 30) return `${d} ngày trước`
  return new Date(iso).toLocaleDateString('vi-VN')
}

// ── Lifecycle ──────────────────────────────────────────────────────────────
onMounted(load)

// Re-fetch khi chuyển lesson hoặc filter
watch(() => props.lessonId, v => { filterLessonId.value = v ?? null; load() })
watch(filterLessonId, load)
</script>

<style scoped>
/* ─── Root ─────────────────────────────────────────────────────────── */
.ln-root { padding: 1.25rem 1.5rem; }

/* ─── Header ───────────────────────────────────────────────────────── */
.ln-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 1.1rem;
  gap: .75rem;
  flex-wrap: wrap;
}
.ln-header-left {
  display: flex;
  align-items: center;
  gap: .45rem;
  font-size: .88rem;
  font-weight: 800;
  color: var(--text);
}
.ln-count {
  font-size: .72rem;
  font-weight: 700;
  background: var(--accent-light);
  color: var(--accent);
  border: 1px solid #bfdbfe;
  padding: .04rem .38rem;
  border-radius: 100px;
}
.ln-header-right { display: flex; align-items: center; gap: .5rem; }
.ln-filter {
  font-size: .76rem;
  padding: .3rem .55rem;
  border: 1.5px solid var(--border);
  border-radius: 7px;
  background: var(--surface);
  color: var(--text);
  cursor: pointer;
  max-width: 180px;
  font-family: inherit;
}
.ln-refresh {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 28px; height: 28px;
  border: 1.5px solid var(--border);
  border-radius: 7px;
  background: var(--surface);
  cursor: pointer;
  color: var(--muted);
  transition: all .15s;
}
.ln-refresh:hover:not(:disabled) { border-color: var(--accent); color: var(--accent); }
.ln-refresh-icon { transition: transform .5s; }
.ln-refresh-icon.spin { animation: spin .7s linear infinite; }
@keyframes spin { to { transform: rotate(360deg); } }

/* ─── Empty ────────────────────────────────────────────────────────── */
.ln-empty {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: .65rem;
  padding: 2.5rem 1rem;
  color: var(--muted);
  text-align: center;
}
.ln-empty svg { opacity: .4; }
.ln-empty-title { font-size: .92rem; font-weight: 700; color: var(--text2); }
.ln-empty-sub { font-size: .82rem; line-height: 1.65; max-width: 340px; }

/* ─── Skeleton ─────────────────────────────────────────────────────── */
.ln-sk-item { padding: .9rem 0; border-bottom: 1px solid var(--border); }
.ln-sk { background: var(--border); border-radius: 6px; animation: shimmer 1.4s ease-in-out infinite; }
.ln-sk-ts   { width: 60px; height: 20px; margin-bottom: .5rem; }
.ln-sk-body { width: 100%; height: 38px; }
@keyframes shimmer { 0%,100%{opacity:1} 50%{opacity:.35} }

/* ─── List ─────────────────────────────────────────────────────────── */
.ln-list { display: flex; flex-direction: column; }

/* ─── Lesson group header ──────────────────────────────────────────── */
.ln-lesson-group {
  display: flex;
  align-items: center;
  gap: .4rem;
  padding: .55rem 0 .35rem;
  margin-top: .6rem;
  font-size: .75rem;
  font-weight: 700;
  color: var(--text2);
  border-bottom: 1.5px solid var(--border);
}
.ln-group-count {
  font-size: .67rem;
  background: var(--surface2);
  border: 1px solid var(--border);
  padding: .02rem .32rem;
  border-radius: 100px;
  color: var(--muted);
}

/* ─── Note item ────────────────────────────────────────────────────── */
.ln-item {
  padding: .7rem 0;
  border-bottom: 1px solid var(--border);
  transition: background .1s;
}
.ln-item:last-child { border-bottom: none; }
.ln-item.editing { background: var(--accent-light); border-radius: 8px; padding: .7rem .6rem; margin: 0 -.6rem; }

/* timestamp row */
.ln-ts-row {
  display: flex;
  align-items: center;
  gap: .45rem;
  margin-bottom: .38rem;
}
.ln-ts-chip {
  display: inline-flex;
  align-items: center;
  gap: .25rem;
  padding: .18rem .55rem;
  font-size: .7rem;
  font-weight: 700;
  background: var(--accent-light);
  color: var(--accent);
  border: 1px solid #bfdbfe;
  border-radius: 100px;
  cursor: pointer;
  transition: all .15s;
  font-family: inherit;
}
.ln-ts-chip:hover { background: var(--accent); color: #fff; border-color: var(--accent); }
.ln-created { font-size: .68rem; color: var(--muted); flex: 1; }

.ln-item-actions {
  display: flex;
  gap: .25rem;
  opacity: 0;
  transition: opacity .15s;
}
.ln-item:hover .ln-item-actions { opacity: 1; }

.ln-act-btn {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 24px; height: 24px;
  border: 1.5px solid var(--border);
  border-radius: 6px;
  background: var(--surface);
  cursor: pointer;
  color: var(--muted);
  transition: all .15s;
}
.ln-act-btn:hover { border-color: var(--accent); color: var(--accent); background: var(--accent-light); }
.ln-act-del:hover { border-color: var(--red); color: var(--red); background: var(--red-light); }
.ln-act-btn:disabled { opacity: .4; cursor: not-allowed; }

/* note content */
.ln-content {
  font-size: .84rem;
  color: var(--text2);
  line-height: 1.7;
  white-space: pre-wrap;
  word-break: break-word;
}

/* edit mode */
.ln-edit-wrap { display: flex; flex-direction: column; gap: .4rem; }
.ln-edit-input {
  width: 100%;
  padding: .55rem .65rem;
  font-size: .84rem;
  color: var(--text);
  background: var(--surface);
  border: 1.5px solid var(--accent);
  border-radius: 8px;
  resize: vertical;
  font-family: inherit;
  line-height: 1.65;
  outline: none;
  box-sizing: border-box;
}
.ln-edit-actions {
  display: flex;
  align-items: center;
  gap: .4rem;
  justify-content: flex-end;
}
.ln-char { font-size: .68rem; color: var(--muted); flex: 1; }
.ln-btn-ghost {
  padding: .28rem .65rem;
  font-size: .74rem;
  font-weight: 600;
  background: var(--surface);
  border: 1.5px solid var(--border);
  border-radius: 7px;
  cursor: pointer;
  color: var(--muted);
  font-family: inherit;
  transition: all .15s;
}
.ln-btn-ghost:hover { border-color: var(--text2); color: var(--text); }
.ln-btn-save {
  padding: .28rem .75rem;
  font-size: .74rem;
  font-weight: 700;
  background: var(--accent);
  color: #fff;
  border: none;
  border-radius: 7px;
  cursor: pointer;
  font-family: inherit;
  transition: all .15s;
}
.ln-btn-save:hover:not(:disabled) { background: var(--accent-dark); }
.ln-btn-save:disabled { opacity: .5; cursor: not-allowed; }
</style>