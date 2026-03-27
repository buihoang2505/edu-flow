<template>
  <div class="ap-wrap">

    <!-- ── 4-step stepper ── -->
    <div class="ap-stepper">
      <button v-for="(step, i) in steps" :key="step.key"
              :class="['ap-step', { active: currentStep === step.key, done: isStepDone(step.key) }]"
              @click="goStep(step.key)">
        <span :class="['ap-step-dot', { active: currentStep === step.key, done: isStepDone(step.key) }]">
          <svg v-if="isStepDone(step.key)" width="10" height="10" fill="none" stroke="currentColor" stroke-width="3" viewBox="0 0 24 24"><polyline points="20 6 9 17 4 12"/></svg>
          <span v-else>{{ i + 1 }}</span>
        </span>
        <span class="ap-step-label">{{ step.label }}</span>
        <span v-if="i < steps.length - 1" class="ap-step-line"></span>
      </button>
    </div>

    <!-- ── Step content ── -->
    <div class="ap-content">

      <!-- INSTRUCTIONS -->
      <div v-if="currentStep === 'instructions'" class="ap-pane">
        <div class="ap-pane-header">
          <h2 class="ap-title">{{ lesson.title }}</h2>
          <div class="ap-meta-row">
            <span v-if="lesson.timeLimitMinutes" class="ap-meta-chip">
              <svg width="13" height="13" fill="none" stroke="currentColor" stroke-width="2" viewBox="0 0 24 24"><circle cx="12" cy="12" r="10"/><polyline points="12 6 12 12 16 14"/></svg>
              {{ lesson.timeLimitMinutes }} phút để hoàn thành
            </span>
          </div>
          <p class="ap-short-desc">{{ lesson.content }}</p>
        </div>

        <!-- Assignment instructions box -->
        <div v-if="lesson.assignmentContent" class="ap-instructions-box">
          <div class="ap-ib-content" v-html="renderedInstructions"></div>
        </div>
        <div v-else class="ap-empty-hint">
          <p>Chưa có đề bài cho assignment này.</p>
        </div>

        <!-- Navigation -->
        <div class="ap-footer">
          <div class="ap-footer-right">
            <button class="ap-btn-primary" @click="goStep('submission')">
              Bắt đầu làm bài
              <svg width="14" height="14" fill="none" stroke="currentColor" stroke-width="2.5" viewBox="0 0 24 24"><polyline points="9 18 15 12 9 6"/></svg>
            </button>
          </div>
        </div>
      </div>

      <!-- SUBMISSION -->
      <div v-if="currentStep === 'submission'" class="ap-pane">
        <div class="ap-pane-header">
          <h2 class="ap-title">Bài làm của bạn</h2>
          <p class="ap-short-desc">Viết câu trả lời hoặc nộp bài làm của bạn cho từng câu hỏi.</p>
        </div>

        <!-- Questions list -->
        <div class="ap-questions">
          <div v-for="(q, qi) in parsedQuestions" :key="qi" class="ap-question-block">
            <div class="ap-q-header">
              <span class="ap-q-num">{{ qi + 1 }}.</span>
              <p class="ap-q-text" v-html="q.text"></p>
            </div>
            <!-- Rich text editor (simple textarea with toolbar) -->
            <div class="ap-editor">
              <div class="ap-editor-toolbar">
                <button type="button" class="ap-tb-btn" @click="formatText(qi, 'bold')" title="Bold"><b>B</b></button>
                <button type="button" class="ap-tb-btn ap-tb-italic" @click="formatText(qi, 'italic')" title="Italic">I</button>
                <button type="button" class="ap-tb-btn" @click="formatText(qi, 'ul')" title="List">≡</button>
                <button type="button" class="ap-tb-btn ap-tb-code" @click="formatText(qi, 'code')" title="Code">&lt;/&gt;</button>
              </div>
              <textarea :ref="el => editorRefs[qi] = el"
                        v-model="answers[qi]"
                        class="ap-editor-area"
                        :placeholder="`Thêm bài làm cho câu ${qi + 1}...`"
                        rows="6"></textarea>
              <div class="ap-editor-footer">
                <span class="ap-char-count">{{ (answers[qi] || '').length }}/10000</span>
              </div>
            </div>
          </div>

          <!-- If no questions parsed, show single textarea -->
          <div v-if="parsedQuestions.length === 0" class="ap-question-block">
            <div class="ap-editor">
              <div class="ap-editor-toolbar">
                <button type="button" class="ap-tb-btn"><b>B</b></button>
                <button type="button" class="ap-tb-btn ap-tb-italic">I</button>
                <button type="button" class="ap-tb-btn">≡</button>
              </div>
              <textarea v-model="answers[0]" class="ap-editor-area"
                        placeholder="Thêm bài làm của bạn..." rows="8"></textarea>
            </div>
          </div>
        </div>

        <!-- Navigation -->
        <div class="ap-footer">
          <button class="ap-btn-ghost" @click="goStep('instructions')">
            <svg width="14" height="14" fill="none" stroke="currentColor" stroke-width="2.5" viewBox="0 0 24 24"><polyline points="15 18 9 12 15 6"/></svg>
            Quay lại
          </button>
          <div class="ap-footer-right">
            <button class="ap-btn-ghost" @click="skipSubmission">Bỏ qua</button>
            <button class="ap-btn-primary" @click="goStep('example')">
              Tiếp theo
              <svg width="14" height="14" fill="none" stroke="currentColor" stroke-width="2.5" viewBox="0 0 24 24"><polyline points="9 18 15 12 9 6"/></svg>
            </button>
          </div>
        </div>
      </div>

      <!-- INSTRUCTOR EXAMPLE -->
      <div v-if="currentStep === 'example'" class="ap-pane">
        <div class="ap-pane-header">
          <h2 class="ap-title">Xem ví dụ của giảng viên</h2>
          <p class="ap-short-desc">So sánh bài làm của bạn với đáp án mẫu từ giảng viên.</p>
        </div>

        <div v-if="lesson.assignmentContent" class="ap-example-box">
          <div class="ap-example-note">
            <svg width="16" height="16" fill="none" stroke="currentColor" stroke-width="2" viewBox="0 0 24 24"><circle cx="12" cy="12" r="10"/><line x1="12" y1="8" x2="12" y2="12"/><line x1="12" y1="16" x2="12.01" y2="16"/></svg>
            Đây là đề bài và hướng dẫn từ giảng viên. Đáp án chi tiết sẽ do giảng viên cung cấp.
          </div>
          <div class="ap-ib-content" v-html="renderedInstructions"></div>
        </div>

        <div class="ap-comparison" v-if="hasAnswers">
          <div class="ap-comp-title">Bài làm của bạn</div>
          <div v-for="(ans, i) in answers" :key="i" class="ap-comp-block">
            <div v-if="ans" class="ap-comp-text">{{ ans }}</div>
            <div v-else class="ap-comp-empty">Chưa trả lời câu {{ i + 1 }}</div>
          </div>
        </div>

        <!-- Navigation -->
        <div class="ap-footer">
          <button class="ap-btn-ghost" @click="goStep('submission')">
            <svg width="14" height="14" fill="none" stroke="currentColor" stroke-width="2.5" viewBox="0 0 24 24"><polyline points="15 18 9 12 15 6"/></svg>
            Quay lại
          </button>
          <div class="ap-footer-right">
            <button class="ap-btn-primary" @click="goStep('feedback')">
              Tiếp theo
              <svg width="14" height="14" fill="none" stroke="currentColor" stroke-width="2.5" viewBox="0 0 24 24"><polyline points="9 18 15 12 9 6"/></svg>
            </button>
          </div>
        </div>
      </div>

      <!-- GIVE FEEDBACK -->
      <div v-if="currentStep === 'feedback'" class="ap-pane">
        <div class="ap-pane-header">
          <h2 class="ap-title">Phản hồi về bài tập</h2>
          <p class="ap-short-desc">Chia sẻ cảm nhận của bạn về bài tập này để giúp cải thiện nội dung.</p>
        </div>

        <div class="ap-feedback-form">
          <div class="ap-fb-section">
            <label class="ap-fb-label">Bạn thấy bài tập này như thế nào?</label>
            <div class="ap-rating-row">
              <button v-for="r in 5" :key="r"
                      :class="['ap-star-btn', { active: feedbackRating >= r }]"
                      @click="feedbackRating = r">
                <svg width="24" height="24" :fill="feedbackRating >= r ? '#f59e0b' : 'none'" stroke="#f59e0b" stroke-width="1.5" viewBox="0 0 24 24"><polygon points="12 2 15.09 8.26 22 9.27 17 14.14 18.18 21.02 12 17.77 5.82 21.02 7 14.14 2 9.27 8.91 8.26 12 2"/></svg>
              </button>
              <span class="ap-rating-label">{{ ratingLabels[feedbackRating] }}</span>
            </div>
          </div>

          <div class="ap-fb-section">
            <label class="ap-fb-label">Nhận xét (tùy chọn)</label>
            <textarea v-model="feedbackText" class="ap-fb-textarea" rows="4"
                      placeholder="Chia sẻ suy nghĩ của bạn về bài tập này..."></textarea>
          </div>
        </div>

        <!-- Complete button -->
        <div class="ap-footer">
          <button class="ap-btn-ghost" @click="goStep('example')">
            <svg width="14" height="14" fill="none" stroke="currentColor" stroke-width="2.5" viewBox="0 0 24 24"><polyline points="15 18 9 12 15 6"/></svg>
            Quay lại
          </button>
          <div class="ap-footer-right">
            <button class="ap-btn-success" @click="complete" :disabled="completing">
              <svg v-if="!completing" width="14" height="14" fill="none" stroke="currentColor" stroke-width="3" viewBox="0 0 24 24"><polyline points="20 6 9 17 4 12"/></svg>
              <div v-else class="ap-spin"></div>
              {{ completing ? 'Đang lưu...' : 'Hoàn thành bài tập' }}
            </button>
          </div>
        </div>
      </div>

    </div>
  </div>
</template>

<script setup>
import { ref, computed, reactive } from 'vue'
import api from '../services/api'

const props = defineProps({
  lesson:      { type: Object, required: true },
  isDone:      { type: Boolean, default: false },
  canComplete: { type: Boolean, default: true },
})
const emit = defineEmits(['complete', 'mark-done'])

const steps = [
  { key: 'instructions', label: 'Hướng dẫn' },
  { key: 'submission',   label: 'Bài làm' },
  { key: 'example',      label: 'Ví dụ giảng viên' },
  { key: 'feedback',     label: 'Phản hồi' },
]

const currentStep   = ref('instructions')
const answers       = reactive({})
const feedbackRating = ref(0)
const feedbackText  = ref('')
const completing    = ref(false)
const editorRefs    = reactive({})
const doneSteps     = ref(new Set())

const ratingLabels = { 0: '', 1: 'Rất khó', 2: 'Khó', 3: 'Bình thường', 4: 'Dễ', 5: 'Rất dễ' }

function isStepDone(key) { return doneSteps.value.has(key) || props.isDone }
function goStep(key) {
  if (currentStep.value !== key) {
    doneSteps.value.add(currentStep.value)
    currentStep.value = key
  }
}
function skipSubmission() { goStep('example') }

const hasAnswers = computed(() => Object.values(answers).some(v => v && v.trim()))

// Parse questions from assignmentContent
const parsedQuestions = computed(() => {
  const content = props.lesson.assignmentContent || ''
  if (!content) return []
  // Try to detect numbered questions: "1.", "1)", "Q1:"
  const lines = content.split('\n').filter(l => l.trim())
  const questions = []
  const numRe = /^(\d+[\.\)]|Q\d+[:.])\s+/i

  let currentQ = null
  for (const line of lines) {
    if (numRe.test(line.trim())) {
      if (currentQ) questions.push(currentQ)
      currentQ = { text: line.trim().replace(numRe, '') }
    } else if (currentQ) {
      currentQ.text += ' ' + line.trim()
    }
  }
  if (currentQ) questions.push(currentQ)

  // If no numbered questions found, create one with full content
  return questions.length > 0 ? questions : []
})

// Render assignmentContent as HTML (simple markdown)
const renderedInstructions = computed(() => {
  const text = props.lesson.assignmentContent || ''
  return text
      .replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;')
      .replace(/\*\*(.+?)\*\*/g, '<strong>$1</strong>')
      .replace(/\*(.+?)\*/g, '<em>$1</em>')
      .replace(/`(.+?)`/g, '<code class="ap-inline-code">$1</code>')
      .replace(/^#+\s+(.+)$/gm, '<h4 class="ap-md-h4">$1</h4>')
      .replace(/^\d+\.\s+(.+)$/gm, '<li>$1</li>')
      .replace(/^[-*]\s+(.+)$/gm, '<li>$1</li>')
      .replace(/(<li>.*<\/li>\n?)+/g, m => `<ol>${m}</ol>`)
      .replace(/\n/g, '<br/>')
})

function formatText(qi, type) {
  const el = editorRefs[qi]
  if (!el) return
  const start = el.selectionStart
  const end   = el.selectionEnd
  const sel   = answers[qi]?.slice(start, end) || ''
  const wrappers = { bold: ['**','**'], italic: ['*','*'], code: ['`','`'], ul: ['\n- ',''] }
  const [pre, post] = wrappers[type] || ['','']
  const newText = (answers[qi] || '').slice(0, start) + pre + sel + post + (answers[qi] || '').slice(end)
  answers[qi] = newText
}

async function complete() {
  completing.value = true
  doneSteps.value.add('feedback')
  try {
    emit('mark-done', props.lesson.id)
    emit('complete')
  } finally {
    completing.value = false
  }
}
</script>

<style scoped>
.ap-wrap {
  background: var(--surface);
  min-height: 100%;
  display: flex;
  flex-direction: column;
}

/* ── Stepper ── */
.ap-stepper {
  display: flex;
  align-items: center;
  padding: 1.25rem 2rem;
  border-bottom: 1px solid var(--border);
  background: var(--surface);
  flex-wrap: wrap;
  gap: .5rem;
}

.ap-step {
  display: flex;
  align-items: center;
  gap: .5rem;
  background: none;
  border: none;
  cursor: pointer;
  font-family: inherit;
  padding: .35rem .5rem;
  border-radius: 4px;
  transition: background .15s;
}
.ap-step:hover { background: var(--surface2); }
.ap-step.active .ap-step-label { color: var(--text); font-weight: 700; }

.ap-step-dot {
  width: 24px; height: 24px;
  border-radius: 50%;
  border: 2px solid var(--border2);
  display: flex; align-items: center; justify-content: center;
  font-size: .72rem; font-weight: 700;
  color: var(--muted); background: var(--surface);
  flex-shrink: 0; transition: all .2s;
}
.ap-step-dot.active { border-color: var(--accent); background: var(--accent); color: #fff; }
.ap-step-dot.done   { border-color: var(--accent); background: var(--accent); color: #fff; }

.ap-step-label {
  font-size: .83rem; color: var(--muted);
  white-space: nowrap;
  transition: color .15s;
}

.ap-step-line {
  width: 40px; height: 2px;
  background: var(--border);
  flex-shrink: 0;
  margin: 0 .25rem;
}

/* ── Content ── */
.ap-content { flex: 1; }
.ap-pane { max-width: 760px; margin: 0 auto; padding: 2rem 2rem 1.5rem; }
@media (max-width: 600px) { .ap-pane { padding: 1rem; } }

.ap-pane-header { margin-bottom: 1.5rem; }
.ap-title { font-size: 1.35rem; font-weight: 800; color: var(--text); margin-bottom: .5rem; }
.ap-meta-row { display: flex; gap: .6rem; margin-bottom: .6rem; flex-wrap: wrap; }
.ap-meta-chip {
  display: inline-flex; align-items: center; gap: .35rem;
  font-size: .78rem; color: var(--muted);
}
.ap-short-desc { font-size: .87rem; color: var(--muted); line-height: 1.65; }

/* Instructions box */
.ap-instructions-box {
  background: var(--surface2);
  border: 1px solid var(--border);
  border-radius: 4px;
  padding: 1.5rem;
  margin-bottom: 1.5rem;
}
.ap-ib-content {
  font-size: .87rem;
  line-height: 1.75;
  color: var(--text2);
}
:deep(.ap-ib-content h4.ap-md-h4) {
  font-size: .95rem; font-weight: 700; margin: .75rem 0 .4rem;
}
:deep(.ap-ib-content ol) { padding-left: 1.5rem; margin: .5rem 0; }
:deep(.ap-ib-content li) { margin: .35rem 0; }
:deep(.ap-ib-content .ap-inline-code) {
  background: rgba(86,36,208,.1); color: var(--accent);
  padding: .1rem .35rem; border-radius: 3px;
  font-family: monospace; font-size: .85em;
}

/* Questions */
.ap-questions { display: flex; flex-direction: column; gap: 1.5rem; margin-bottom: 1.5rem; }
.ap-question-block { border: 1px solid var(--border); border-radius: 4px; overflow: hidden; }
.ap-q-header {
  display: flex; gap: .5rem; align-items: flex-start;
  padding: 1rem 1.25rem .75rem;
  border-bottom: 1px solid var(--border);
  background: var(--surface2);
}
.ap-q-num { font-size: .87rem; font-weight: 800; color: var(--text); flex-shrink: 0; margin-top: .05rem; }
.ap-q-text { font-size: .87rem; line-height: 1.65; color: var(--text2); margin: 0; }

/* Editor */
.ap-editor { display: flex; flex-direction: column; }
.ap-editor-toolbar {
  display: flex; gap: .25rem;
  padding: .5rem .75rem;
  border-bottom: 1px solid var(--border);
  background: var(--surface2);
}
.ap-tb-btn {
  width: 28px; height: 28px;
  display: flex; align-items: center; justify-content: center;
  border: 1px solid var(--border); border-radius: 3px;
  background: var(--surface); color: var(--text2);
  font-size: .8rem; font-weight: 700;
  cursor: pointer; transition: all .15s;
}
.ap-tb-btn:hover { background: var(--accent-light); color: var(--accent); border-color: var(--accent); }
.ap-tb-italic { font-style: italic; }
.ap-tb-code { font-family: monospace; font-size: .75rem; }

.ap-editor-area {
  width: 100%; display: block;
  padding: .85rem 1rem;
  border: none;
  background: var(--surface);
  color: var(--text);
  font-size: .87rem;
  line-height: 1.65;
  resize: vertical;
  min-height: 120px;
  outline: none;
  font-family: inherit;
  box-sizing: border-box;
}
.ap-editor-footer {
  display: flex; justify-content: flex-end;
  padding: .35rem .75rem;
  background: var(--surface2);
  border-top: 1px solid var(--border);
}
.ap-char-count { font-size: .72rem; color: var(--muted); }

/* Example */
.ap-example-box {
  background: var(--surface2);
  border: 1px solid var(--border);
  border-radius: 4px;
  padding: 1.25rem;
  margin-bottom: 1.5rem;
}
.ap-example-note {
  display: flex; align-items: center; gap: .5rem;
  font-size: .8rem; color: var(--muted);
  margin-bottom: 1rem;
  padding-bottom: .75rem;
  border-bottom: 1px solid var(--border);
}

.ap-comparison { margin-bottom: 1.5rem; }
.ap-comp-title { font-size: .8rem; font-weight: 700; color: var(--muted); text-transform: uppercase; letter-spacing: .05em; margin-bottom: .75rem; }
.ap-comp-block { background: var(--surface2); border: 1px solid var(--border); border-radius: 4px; padding: .85rem 1rem; margin-bottom: .6rem; }
.ap-comp-text { font-size: .86rem; color: var(--text2); line-height: 1.6; white-space: pre-wrap; }
.ap-comp-empty { font-size: .82rem; color: var(--muted); font-style: italic; }

/* Feedback */
.ap-feedback-form { margin-bottom: 1.5rem; }
.ap-fb-section { margin-bottom: 1.25rem; }
.ap-fb-label { display: block; font-size: .85rem; font-weight: 700; color: var(--text); margin-bottom: .6rem; }
.ap-rating-row { display: flex; align-items: center; gap: .35rem; }
.ap-star-btn { background: none; border: none; cursor: pointer; padding: .2rem; display: flex; align-items: center; transition: transform .15s; }
.ap-star-btn:hover { transform: scale(1.15); }
.ap-rating-label { font-size: .8rem; color: var(--muted); margin-left: .5rem; font-weight: 600; }
.ap-fb-textarea {
  width: 100%; padding: .75rem 1rem;
  border: 1px solid var(--border); border-radius: 4px;
  background: var(--surface); color: var(--text);
  font-size: .87rem; line-height: 1.6;
  resize: vertical; outline: none; font-family: inherit;
  transition: border-color .15s;
  box-sizing: border-box;
}
.ap-fb-textarea:focus { border-color: var(--accent); box-shadow: 0 0 0 3px var(--accent-light); }

/* Footer */
.ap-footer {
  display: flex; align-items: center; justify-content: space-between;
  padding: 1rem 0;
  border-top: 1px solid var(--border);
  margin-top: 1rem;
}
.ap-footer-right { display: flex; gap: .5rem; align-items: center; margin-left: auto; }

.ap-btn-primary {
  display: inline-flex; align-items: center; gap: .4rem;
  padding: .55rem 1.2rem; border-radius: 4px;
  background: var(--accent); color: #fff; border: none;
  font-size: .87rem; font-weight: 700; cursor: pointer; font-family: inherit;
  transition: all .15s;
}
.ap-btn-primary:hover { background: var(--accent-dark); transform: translateY(-1px); box-shadow: 0 4px 12px rgba(86,36,208,.3); }

.ap-btn-ghost {
  display: inline-flex; align-items: center; gap: .4rem;
  padding: .52rem 1rem; border-radius: 4px;
  background: transparent; color: var(--text2);
  border: 1px solid var(--border);
  font-size: .85rem; font-weight: 600; cursor: pointer; font-family: inherit;
  transition: all .15s;
}
.ap-btn-ghost:hover { border-color: var(--accent); color: var(--accent); background: var(--accent-light); }

.ap-btn-success {
  display: inline-flex; align-items: center; gap: .4rem;
  padding: .55rem 1.2rem; border-radius: 4px;
  background: var(--green); color: #fff; border: none;
  font-size: .87rem; font-weight: 700; cursor: pointer; font-family: inherit;
  transition: all .15s;
}
.ap-btn-success:hover:not(:disabled) { background: #17954c; transform: translateY(-1px); box-shadow: 0 4px 12px rgba(27,173,78,.3); }
.ap-btn-success:disabled { opacity: .6; cursor: not-allowed; }

.ap-spin {
  width: 14px; height: 14px;
  border: 2px solid rgba(255,255,255,.4);
  border-top-color: #fff;
  border-radius: 50%;
  animation: ap-spin .7s linear infinite;
}
@keyframes ap-spin { to { transform: rotate(360deg); } }

.ap-empty-hint { padding: 2rem; text-align: center; color: var(--muted); font-size: .85rem; }
</style>