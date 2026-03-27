<template>
  <div class="cd-root">

    <!-- ═══ SKELETON ═══ -->
    <template v-if="loading">
      <div class="cd-topbar">
        <div class="sk sk-back"></div>
        <div class="sk sk-title-bar"></div>
      </div>
      <div class="cd-body">
        <div class="cd-main"><div class="sk sk-video"></div></div>
        <div class="cd-sidebar">
          <div class="sidebar-hd"><div class="sk" style="width:120px;height:16px"></div></div>
          <div v-for="i in 7" :key="i" class="sk-lesson-row">
            <div class="sk sk-num"></div><div class="sk sk-lname"></div>
          </div>
        </div>
      </div>
    </template>

    <!-- ═══ NOT FOUND ═══ -->
    <div v-else-if="!course" class="nf-wrap">
      <div class="nf-box">
        <div style="font-size:3rem;margin-bottom:1rem">😕</div>
        <h2>Không tìm thấy khóa học</h2>
        <p>Khóa học không tồn tại hoặc đã bị xóa.</p>
        <router-link to="/courses" class="btn-accent-pill">← Quay lại danh sách</router-link>
      </div>
    </div>

    <!-- ═══ MAIN ═══ -->
    <template v-else>

      <!-- ── Top bar ── -->
      <div class="cd-topbar">
        <button @click="$router.back()" class="btn-back">
          <svg width="15" height="15" fill="none" stroke="currentColor" stroke-width="2.5" viewBox="0 0 24 24"><polyline points="15 18 9 12 15 6"/></svg>
          Quay lại
        </button>
        <div class="topbar-mid">
          <span class="topbar-title">{{ course.title }}</span>
        </div>
        <div class="topbar-right">
          <span v-if="courseAvgRating" class="topbar-chip">⭐ {{ courseAvgRating }}</span>
          <span class="topbar-chip">👥 {{ course.enrollCount || 0 }}</span>
        </div>
      </div>

      <!-- ── 2-col body ── -->
      <div class="cd-body">

        <!-- ─── LEFT: Main content ─── -->
        <div class="cd-main">

          <!-- Video / Hero area -->
          <div :class="['cd-video-area', expandedLesson ? 'is-' + (expandedLesson.lessonType || 'video').toLowerCase() : 'is-video']">
            <template v-if="expandedId">
              <template v-for="l in lessons" :key="'v'+l.id">
                <template v-if="l.id === expandedId">

                  <!-- VIDEO -->
                  <VideoPlayer
                      v-if="l.lessonType === 'VIDEO' || (!l.lessonType && l.videoUrl)"
                      :url="l.videoUrl"
                      :lesson-id="l.id"
                      :can-note="canViewContent"
                      @ended="startAutoNext"
                  />

                  <!-- ARTICLE -->
                  <div v-else-if="l.lessonType === 'ARTICLE'" class="article-view">
                    <div class="av-header">
                      <span class="av-type-badge">
                        <svg width="13" height="13" fill="none" stroke="currentColor" stroke-width="2" viewBox="0 0 24 24"><path d="M4 19.5A2.5 2.5 0 0 1 6.5 17H20"/><path d="M6.5 2H20v20H6.5A2.5 2.5 0 0 1 4 19.5v-15A2.5 2.5 0 0 1 6.5 2z"/></svg>
                        Bài viết
                      </span>
                      <h1 class="av-title">{{ l.title }}</h1>
                    </div>
                    <div class="av-body">
                      <div class="av-content" v-html="renderMarkdown(l.content)"></div>
                      <!-- PDF Attachments hiển thị trực tiếp -->
                      <template v-if="l.attachments && l.attachments.length">
                        <div v-for="(att, i) in l.attachments.filter(a => a.type === 'pdf')" :key="'pdf-'+i" class="av-pdf-block">
                          <div class="av-pdf-label">
                            <svg width="14" height="14" fill="none" stroke="currentColor" stroke-width="2" viewBox="0 0 24 24"><path d="M14 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V8z"/><polyline points="14 2 14 8 20 8"/></svg>
                            {{ att.name || 'Tài liệu PDF' }}
                          </div>
                          <div class="av-pdf-preview">
                            <svg width="48" height="48" fill="none" stroke="currentColor" stroke-width="1.2" viewBox="0 0 24 24" style="color:var(--muted)"><path d="M14 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V8z"/><polyline points="14 2 14 8 20 8"/><line x1="16" y1="13" x2="8" y2="13"/><line x1="16" y1="17" x2="8" y2="17"/><polyline points="10 9 9 9 8 9"/></svg>
                            <p class="av-pdf-name">{{ att.name || 'Tài liệu PDF' }}</p>
                            <a :href="att.url" target="_blank" rel="noopener" class="av-pdf-open-btn">
                              <svg width="13" height="13" fill="none" stroke="currentColor" stroke-width="2.5" viewBox="0 0 24 24"><path d="M18 13v6a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V8a2 2 0 0 1 2-2h6"/><polyline points="15 3 21 3 21 9"/><line x1="10" y1="14" x2="21" y2="3"/></svg>
                              Mở PDF
                            </a>
                          </div>
                        </div>
                        <!-- Non-PDF attachments as links -->
                        <div v-if="l.attachments.some(a => a.type !== 'pdf')" class="av-files-block">
                          <div class="av-files-label">📎 Tài liệu đính kèm</div>
                          <div class="av-files-list">
                            <a v-for="(att, i) in l.attachments.filter(a => a.type !== 'pdf')" :key="'att-'+i"
                               :href="att.url" target="_blank" class="av-file-link">
                              {{ att.type === 'video' ? '🎬' : '📎' }} {{ att.name || att.url }}
                            </a>
                          </div>
                        </div>
                      </template>
                    </div>
                  </div>

                  <!-- ASSIGNMENT -->
                  <div v-else-if="l.lessonType === 'ASSIGNMENT'" class="assignment-view">
                    <AssignmentPlayer
                        :lesson="l"
                        :is-done="isDone(l.id)"
                        @mark-done="markComplete"
                    />
                  </div>

                  <!-- QUIZ (no video, only quiz block) -->
                  <div v-else-if="l.lessonType === 'QUIZ'" class="quiz-only-view">
                    <div class="qov-icon">🧩</div>
                    <h2 class="qov-title">{{ l.title }}</h2>
                    <p v-if="l.content" class="qov-desc">{{ l.content }}</p>
                    <div v-if="quizMap[l.id]" class="qov-quiz-card">
                      <div class="qov-qc-info">
                        <div class="qov-qc-title">{{ quizMap[l.id].title }}</div>
                        <div class="qov-qc-meta">
                          {{ quizMap[l.id].questionCount }} câu ·
                          Đạt {{ quizMap[l.id].passingScore }}%
                          <template v-if="quizMap[l.id].timeLimitMinutes"> · ⏱ {{ quizMap[l.id].timeLimitMinutes }} phút</template>
                        </div>
                        <div v-if="bestScoreMap[l.id] !== undefined"
                             :class="['qov-best', bestScoreMap[l.id] >= (quizMap[l.id].passingScore||60) ? 'pass' : 'fail']">
                          Điểm cao nhất: {{ bestScoreMap[l.id] }}/100
                        </div>
                      </div>
                      <button class="qov-start-btn" @click="startQuiz(l.id)" :disabled="quizLoading === l.id">
                        <svg width="14" height="14" fill="currentColor" viewBox="0 0 24 24"><polygon points="5 3 19 12 5 21 5 3"/></svg>
                        {{ quizLoading === l.id ? 'Đang tải...' : bestScoreMap[l.id] !== undefined ? 'Làm lại quiz' : 'Bắt đầu quiz' }}
                      </button>
                    </div>
                    <div v-else class="qov-no-quiz">Chưa có câu hỏi. Giảng viên đang cập nhật.</div>
                  </div>

                  <!-- CODING_EXERCISE -->
                  <div v-else-if="l.lessonType === 'CODING_EXERCISE'" class="coding-view">
                    <div class="cv-header">
                      <span class="cv-type-badge">
                        <svg width="13" height="13" fill="none" stroke="currentColor" stroke-width="2" viewBox="0 0 24 24"><polyline points="16 18 22 12 16 6"/><polyline points="8 6 2 12 8 18"/></svg>
                        {{ l.codingLanguage ? l.codingLanguage.toUpperCase() : 'Coding Exercise' }}
                      </span>
                      <h2 class="cv-title">{{ l.title }}</h2>
                      <p v-if="l.content" class="cv-desc">{{ l.content }}</p>
                    </div>
                    <div v-if="l.assignmentContent" class="cv-problem">
                      <div class="cv-problem-label">Đề bài</div>
                      <div class="cv-problem-text" v-html="renderMarkdown(l.assignmentContent)"></div>
                    </div>
                    <div v-if="l.starterCode" class="cv-starter">
                      <div class="cv-starter-label">Starter code</div>
                      <pre class="cv-code"><code>{{ l.starterCode }}</code></pre>
                    </div>
                  </div>

                  <!-- Fallback: no video -->
                  <div v-else class="no-video">
                    <span class="no-video-icon">📄</span>
                    <span class="no-video-title">{{ l.title }}</span>
                  </div>

                </template>
              </template>
            </template>
            <div v-else class="hero-banner" :style="course.thumbnail?'':heroBgStyle">
              <img v-if="course.thumbnail" :src="course.thumbnail" class="hero-img" alt=""/>
              <div v-else class="hero-overlay">
                <span class="hero-icon">{{ courseIcon }}</span>
                <span class="hero-course-name">{{ course.title }}</span>
              </div>
              <button v-if="isEnrolled && lessons.length" @click="toggle(lessons[0].id)" class="btn-play-big">
                <svg width="18" height="18" fill="currentColor" viewBox="0 0 24 24"><polygon points="5 3 19 12 5 21 5 3"/></svg>
                Bắt đầu học
              </button>
            </div>
          </div>


          <!-- Tabs -->
          <div class="cd-tabs">
            <button v-for="t in TABS" :key="t.key"
                    :class="['cd-tab', {active: activeTab===t.key}]"
                    @click="activeTab=t.key">{{ t.label }}</button>
          </div>

          <!-- ── Tab: Overview ── -->
          <div v-show="activeTab==='overview'" class="cd-panel">

            <div v-if="!isEnrolled && !auth.isAdmin && !isOwnCourse.value && course.status==='ACTIVE'"
                 class="enroll-strip">
              <div class="es-price">
                <template v-if="!course.isFree && course.price>0">
                  <span class="es-amount">{{ formatPrice(discountedPrice ?? course.price) }}</span>
                  <span v-if="discountedPrice && discountedPrice < course.price" class="es-original">{{ formatPrice(course.price) }}</span>
                </template>
                <span v-else class="es-free">🎁 Miễn phí</span>
              </div>

              <!-- Coupon input -->
              <div v-if="!course.isFree && course.price>0" class="es-coupon">
                <div class="coupon-row">
                  <input
                      v-model="couponCode"
                      class="coupon-input"
                      placeholder="Mã giảm giá"
                      @keydown.enter="applyCoupon"
                      :disabled="couponApplied"
                  />
                  <button
                      class="coupon-btn"
                      @click="couponApplied ? removeCoupon() : applyCoupon()"
                      :disabled="couponLoading"
                  >
                    {{ couponApplied ? '✕ Xóa' : 'Áp dụng' }}
                  </button>
                </div>
                <div v-if="couponMsg" :class="['coupon-msg', couponMsgType]">{{ couponMsg }}</div>
              </div>

              <!-- Money-back badge -->
              <div class="es-guarantee">
                <svg width="13" height="13" fill="none" stroke="currentColor" viewBox="0 0 24 24">
                  <path d="M12 22s8-4 8-10V5l-8-3-8 3v7c0 6 8 10 8 10z"/>
                </svg>
                Đảm bảo hoàn tiền trong 30 ngày
              </div>

              <div class="es-actions">
                <button v-if="!course.isFree && course.price>0" @click="enroll" class="btn-buy" :disabled="enrolling||paying">
                  {{ paying?'⏳ Đang tạo...':'💳 Mua khóa học' }}
                </button>
                <button v-else @click="enroll" class="btn-buy" :disabled="enrolling">
                  {{ enrolling?'...':'🚀 Đăng ký miễn phí' }}
                </button>
                <button v-if="!course.isFree && course.price>0" @click="toggleCart" :class="['btn-cart',{active:inCart}]">
                  {{ inCart?'🛒 Đã trong giỏ':'🛒 Thêm vào giỏ' }}
                </button>
                <button @click="toggleWish" :class="['btn-wish',{active:inWish}]">
                  {{ inWish?'❤️':'🤍' }}
                </button>
              </div>
            </div>

            <div class="ov-section">
              <h3 class="ov-h3">Về khóa học này</h3>
              <p class="ov-desc">{{ course.description || 'Chưa có mô tả.' }}</p>
            </div>

            <div class="ov-stats-row">
              <div class="ov-stat">
                <svg width="14" height="14" fill="none" stroke="currentColor" stroke-width="2" viewBox="0 0 24 24"><path d="M17 21v-2a4 4 0 0 0-4-4H5a4 4 0 0 0-4 4v2"/><circle cx="9" cy="7" r="4"/></svg>
                <span><strong>{{ course.enrollCount||0 }}</strong> học viên</span>
              </div>
              <div class="ov-stat">
                <svg width="14" height="14" fill="none" stroke="currentColor" stroke-width="2" viewBox="0 0 24 24"><rect x="3" y="4" width="18" height="18" rx="2"/><line x1="16" y1="2" x2="16" y2="6"/><line x1="8" y1="2" x2="8" y2="6"/><line x1="3" y1="10" x2="21" y2="10"/></svg>
                <span><strong>{{ lessons.length }}</strong> bài học</span>
              </div>
              <div v-if="sections.length" class="ov-stat">
                <svg width="14" height="14" fill="none" stroke="currentColor" stroke-width="2" viewBox="0 0 24 24"><path d="M4 6h16M4 12h16M4 18h7"/></svg>
                <span><strong>{{ sections.length }}</strong> chương</span>
              </div>
              <div v-if="course.totalHours" class="ov-stat">
                <svg width="14" height="14" fill="none" stroke="currentColor" stroke-width="2" viewBox="0 0 24 24"><circle cx="12" cy="12" r="10"/><polyline points="12 6 12 12 16 14"/></svg>
                <span><strong>{{ course.totalHours }}h</strong> nội dung</span>
              </div>
              <div v-if="courseAvgRating" class="ov-stat">
                <svg width="14" height="14" fill="#f59e0b" stroke="#f59e0b" stroke-width="1" viewBox="0 0 24 24"><polygon points="12 2 15.09 8.26 22 9.27 17 14.14 18.18 21.02 12 17.77 5.82 21.02 7 14.14 2 9.27 8.91 8.26 12 2"/></svg>
                <span><strong>{{ courseAvgRating }}</strong> đánh giá</span>
              </div>
              <div v-if="course.level" class="ov-stat">
                <svg width="14" height="14" fill="none" stroke="currentColor" stroke-width="2" viewBox="0 0 24 24"><polyline points="22 12 18 12 15 21 9 3 6 12 2 12"/></svg>
                <span>{{ course.level }}</span>
              </div>
              <div v-if="course.credits" class="ov-stat">
                <svg width="14" height="14" fill="none" stroke="currentColor" stroke-width="2" viewBox="0 0 24 24"><path d="M22 10v6M2 10l10-5 10 5-10 5z"/></svg>
                <span><strong>{{ course.credits }}</strong> tín chỉ</span>
              </div>
            </div>

            <div class="ov-section" style="margin-top:.75rem">
              <h3 class="ov-h3">Giảng viên</h3>
              <InstructorCard
                  :instructor-name="course.instructor"
                  :course-id="course.id"
              />
            </div>

            <div v-if="isEnrolled && eligibility" class="ov-cert-box">
              <div class="ocb-title">🏆 Điều kiện nhận chứng chỉ</div>
              <div class="ocb-row">
                <span :class="['ocb-dot', eligibility.allLessonsDone?'ok':'ng']"></span>
                <span>Hoàn thành tất cả bài học ({{ eligibility.completedLessons }}/{{ eligibility.totalLessons }})</span>
              </div>
              <div v-if="eligibility.totalQuizzes>0" class="ocb-row">
                <span :class="['ocb-dot', eligibility.allQuizPassed?'ok':'ng']"></span>
                <span>Vượt qua tất cả quiz ({{ eligibility.passedQuizzes }}/{{ eligibility.totalQuizzes }})</span>
              </div>
            </div>

          </div><!-- end overview -->

          <!-- ── Tab: Notes ── -->
          <div v-show="activeTab==='notes'" class="cd-panel cd-panel-notes">
            <div v-if="!canViewContent" class="hint-box">
              <svg width="28" height="28" fill="none" stroke="var(--muted)" stroke-width="1.5" viewBox="0 0 24 24"><path d="M11 4H4a2 2 0 0 0-2 2v14a2 2 0 0 0 2 2h14a2 2 0 0 0 2-2v-7"/><path d="M18.5 2.5a2.121 2.121 0 0 1 3 3L12 15l-4 1 1-4 9.5-9.5z"/></svg>
              <p>Đăng ký khóa học để sử dụng ghi chú.</p>
            </div>
            <LessonNotes
                v-else
                :lesson-id="expandedId"
                :course-id="course.id"
                :lessons="lessons"
                :key="'notes-'+course.id"
                @seek="onSeekNote"
            />
          </div>

          <!-- ── Tab: Reviews ── -->
          <div v-show="activeTab==='reviews'" class="cd-panel">
            <CourseReview :course-id="course.id" :is-enrolled="isEnrolled"
                          @stats-updated="s => courseAvgRating = s.avgRating"/>
          </div>

          <!-- ── Tab: Q&A ── -->
          <div v-show="activeTab==='qa'" class="cd-panel">
            <div v-if="expandedId">
              <LessonQA v-if="canViewContent" :lesson-id="expandedId" :key="'qa'+expandedId"/>
            </div>
            <div v-else class="hint-box">
              <svg width="28" height="28" fill="none" stroke="var(--muted)" stroke-width="1.5" viewBox="0 0 24 24"><path d="M21 15a2 2 0 0 1-2 2H7l-4 4V5a2 2 0 0 1 2-2h14a2 2 0 0 1 2 2z"/></svg>
              <p>Chọn một bài học để xem hỏi đáp.</p>
            </div>
          </div>

        </div><!-- end cd-main -->

        <!-- ─── RIGHT SIDEBAR ─── -->
        <div class="cd-sidebar">

          <!-- Header -->
          <div class="sidebar-hd">
            <span class="sb-title">Nội dung khóa học</span>
            <div class="sb-hd-right">
              <span class="sb-count">{{ lessons.length }} bài</span>
              <!-- Auto-next toggle -->
              <button
                  :class="['sb-autonext-btn', { active: autoNext }]"
                  @click="autoNext = !autoNext"
                  :title="autoNext ? 'Tắt tự động chuyển bài' : 'Bật tự động chuyển bài'"
              >
                <svg width="12" height="12" fill="currentColor" viewBox="0 0 24 24">
                  <polygon points="5 3 19 12 5 21 5 3"/><line x1="19" y1="3" x2="19" y2="21" stroke="currentColor" stroke-width="2.5" fill="none"/>
                </svg>
                Tự động
              </button>
            </div>
          </div>

          <!-- Search box -->
          <div class="sb-search-wrap">
            <svg width="13" height="13" fill="none" stroke="currentColor" stroke-width="2" viewBox="0 0 24 24" class="sb-search-icon">
              <circle cx="11" cy="11" r="8"/><line x1="21" y1="21" x2="16.65" y2="16.65"/>
            </svg>
            <input
                v-model="lessonSearch"
                class="sb-search-input"
                type="text"
                placeholder="Tìm bài học..."
                @keydown.escape="lessonSearch = ''"
            />
            <button v-if="lessonSearch" class="sb-search-clear" @click="lessonSearch = ''">
              <svg width="11" height="11" fill="none" stroke="currentColor" stroke-width="2.5" viewBox="0 0 24 24">
                <line x1="18" y1="6" x2="6" y2="18"/><line x1="6" y1="6" x2="18" y2="18"/>
              </svg>
            </button>
          </div>

          <!-- Progress -->
          <div v-if="isEnrolled" class="sb-progress">
            <div class="sbp-bar-wrap">
              <div class="sbp-bar-fill" :style="`width:${progress.percentage}%`"
                   :class="{done:progress.courseCompleted}"></div>
            </div>
            <div class="sbp-label">
              <span>{{ progress.percentage }}% hoàn thành</span>
              <span v-if="progress.courseCompleted" class="sbp-done">🎉 Hoàn thành!</span>
              <span v-else>{{ progress.completedLessons }}/{{ progress.totalLessons }}</span>
            </div>
          </div>

          <!-- Enroll strip -->
          <div v-if="!isEnrolled && !auth.isAdmin && !isOwnCourse.value && course.status==='ACTIVE'"
               class="sb-enroll-strip">
            <span class="sbe-price">
              <template v-if="!course.isFree && course.price>0">{{ formatPrice(course.price) }}</template>
              <template v-else>Miễn phí</template>
            </span>
            <button @click="enroll" class="btn-enroll-sm" :disabled="enrolling||paying">
              {{ course.isFree||!course.price?(enrolling?'...':'Đăng ký'):(paying?'...':'Mua') }}
            </button>
          </div>

          <!-- Empty -->
          <div v-if="!lessons.length" class="sb-empty">Chưa có bài học nào.</div>

          <!-- ── Auto-next countdown banner ── -->
          <transition name="slide-down">
            <div v-if="autoNextCountdown !== null" class="sb-autonext-banner">
              <svg width="12" height="12" fill="currentColor" viewBox="0 0 24 24">
                <polygon points="5 3 19 12 5 21 5 3"/><line x1="19" y1="3" x2="19" y2="21" stroke="currentColor" stroke-width="2.5" fill="none"/>
              </svg>
              Chuyển bài sau <strong>{{ autoNextCountdown }}s</strong>
              <button class="anb-cancel" @click="cancelAutoNext">Hủy</button>
            </div>
          </transition>

          <!-- ── Search results ── -->
          <div v-if="lessonSearch.trim()" class="sb-search-results">
            <div v-if="!filteredLessons.length" class="sb-search-empty">
              Không tìm thấy "{{ lessonSearch }}"
            </div>
            <div
                v-for="l in filteredLessons" :key="'sr'+l.id"
                :class="['sl-row', { active: expandedId===l.id, done: isDone(l.id), locked: !canViewContent }]"
                @click="canViewContent && toggle(l.id)"
            >
              <div :class="['sl-icon', isDone(l.id)?'icon-done': expandedId===l.id?'icon-play':'icon-num']">
                <template v-if="isDone(l.id)">
                  <svg width="10" height="10" fill="none" stroke="currentColor" stroke-width="3" viewBox="0 0 24 24"><polyline points="20 6 9 17 4 12"/></svg>
                </template>
                <template v-else-if="expandedId===l.id">
                  <svg width="9" height="9" fill="currentColor" viewBox="0 0 24 24"><polygon points="5 3 19 12 5 21 5 3"/></svg>
                </template>
                <template v-else>{{ getLessonGlobalIdx(l.id) }}</template>
              </div>
              <div class="sl-body">
                <div class="sl-title" v-html="highlightSearch(l.title)"></div>
                <div class="sl-meta">
                  <span :class="['sl-tag', lessonTypeTag(l).cls]">{{ lessonTypeTag(l).label }}</span>
                  <span v-if="l.durationSeconds" class="sl-dur">{{ fmtDuration(l.durationSeconds) }}</span>
                </div>
              </div>
              <div class="sl-right">
                <span v-if="!canViewContent" class="sl-lock">🔒</span>
                <div v-else-if="isDone(l.id)" class="sl-done-badge">
                  <svg width="9" height="9" fill="none" stroke="currentColor" stroke-width="3" viewBox="0 0 24 24"><polyline points="20 6 9 17 4 12"/></svg>
                </div>
              </div>
            </div>
          </div>

          <!-- ── Lesson list: with sections ── -->
          <div v-else class="sb-lessons">

            <!-- ── SECTIONED VIEW ── -->
            <template v-if="sections.length">
              <div v-for="(sec, sIdx) in sections" :key="'sec'+sec.id" class="sb-section">

                <!-- Section header -->
                <button class="sec-hd" @click="toggleSection(sec.id)">
                  <svg class="sec-chevron" :class="{collapsed: collapsedSections.has(sec.id)}"
                       width="12" height="12" fill="none" stroke="currentColor" stroke-width="2.5" viewBox="0 0 24 24">
                    <polyline points="6 9 12 15 18 9"/>
                  </svg>
                  <div class="sec-hd-body">
                    <span class="sec-label">Chương {{ sIdx+1 }}</span>
                    <span class="sec-title">{{ sec.title }}</span>
                  </div>
                  <div class="sec-meta-col">
                    <span class="sec-meta">{{ getLessonsForSection(sec.id).length }} bài</span>
                    <span v-if="getSectionDuration(sec.id)" class="sec-dur">{{ getSectionDuration(sec.id) }}</span>
                  </div>
                </button>

                <!-- Section lessons -->
                <div v-show="!collapsedSections.has(sec.id)" class="sec-lessons">
                  <div v-for="l in getLessonsForSection(sec.id)" :key="'sl'+l.id"
                       :class="['sl-row', {
                         active:  expandedId===l.id,
                         done:    isDone(l.id),
                         locked:  !canViewContent
                       }]"
                       @click="canViewContent && toggle(l.id)">

                    <div :class="['sl-icon', isDone(l.id)?'icon-done': expandedId===l.id?'icon-play':'icon-num']">
                      <template v-if="isDone(l.id)">
                        <svg width="10" height="10" fill="none" stroke="currentColor" stroke-width="3" viewBox="0 0 24 24"><polyline points="20 6 9 17 4 12"/></svg>
                      </template>
                      <template v-else-if="expandedId===l.id">
                        <svg width="9" height="9" fill="currentColor" viewBox="0 0 24 24"><polygon points="5 3 19 12 5 21 5 3"/></svg>
                      </template>
                      <template v-else>{{ getLessonGlobalIdx(l.id) }}</template>
                    </div>

                    <div class="sl-body">
                      <div class="sl-title">{{ l.title }}</div>
                      <div class="sl-meta">
                        <span :class="['sl-tag', lessonTypeTag(l).cls]">{{ lessonTypeTag(l).label }}</span>
                        <span v-if="l.durationSeconds" class="sl-dur">{{ fmtDuration(l.durationSeconds) }}</span>
                        <span v-if="quizMap[l.id]" class="sl-tag sl-quiz">
                          🧩
                          <span v-if="bestScoreMap[l.id]!==undefined"
                                :class="['sl-score', bestScoreMap[l.id]>=(quizMap[l.id].passingScore||60)?'pass':'fail']">
                            {{ bestScoreMap[l.id] }}%
                          </span>
                        </span>
                      </div>
                    </div>

                    <div class="sl-right">
                      <span v-if="!canViewContent" class="sl-lock">🔒</span>
                      <div v-else-if="isDone(l.id)" class="sl-done-badge">
                        <svg width="9" height="9" fill="none" stroke="currentColor" stroke-width="3" viewBox="0 0 24 24"><polyline points="20 6 9 17 4 12"/></svg>
                      </div>
                    </div>
                  </div>
                </div>
              </div>

              <!-- Lessons not assigned to any section -->
              <template v-if="unassignedLessons.length">
                <div class="sb-section">
                  <div class="sec-hd sec-hd-other">
                    <span class="sec-title">Bài học khác</span>
                    <span class="sec-meta">{{ unassignedLessons.length }} bài</span>
                  </div>
                  <div class="sec-lessons">
                    <div v-for="l in unassignedLessons" :key="'sl-u'+l.id"
                         :class="['sl-row', {
                           active: expandedId===l.id,
                           done:   isDone(l.id),
                           locked: !canViewContent
                         }]"
                         @click="canViewContent && toggle(l.id)">
                      <div :class="['sl-icon', isDone(l.id)?'icon-done': expandedId===l.id?'icon-play':'icon-num']">
                        <template v-if="isDone(l.id)"><svg width="10" height="10" fill="none" stroke="currentColor" stroke-width="3" viewBox="0 0 24 24"><polyline points="20 6 9 17 4 12"/></svg></template>
                        <template v-else-if="expandedId===l.id"><svg width="9" height="9" fill="currentColor" viewBox="0 0 24 24"><polygon points="5 3 19 12 5 21 5 3"/></svg></template>
                        <template v-else>{{ getLessonGlobalIdx(l.id) }}</template>
                      </div>
                      <div class="sl-body">
                        <div class="sl-title">{{ l.title }}</div>
                        <div class="sl-meta">
                          <span :class="['sl-tag', lessonTypeTag(l).cls]">{{ lessonTypeTag(l).label }}</span>
                          <span v-if="l.durationSeconds" class="sl-dur">{{ fmtDuration(l.durationSeconds) }}</span>
                        </div>
                      </div>
                      <div class="sl-right">
                        <span v-if="!canViewContent" class="sl-lock">🔒</span>
                        <div v-else-if="isDone(l.id)" class="sl-done-badge"><svg width="9" height="9" fill="none" stroke="currentColor" stroke-width="3" viewBox="0 0 24 24"><polyline points="20 6 9 17 4 12"/></svg></div>
                      </div>
                    </div>
                  </div>
                </div>
              </template>
            </template>

            <!-- ── FLAT VIEW (no sections) ── -->
            <template v-else>
              <div v-for="(l, idx) in lessons" :key="'sl'+l.id"
                   :class="['sl-row', {
                     active:  expandedId===l.id,
                     done:    isDone(l.id),
                     locked:  !canViewContent
                   }]"
                   @click="canViewContent && toggle(l.id)">

                <div :class="['sl-icon', isDone(l.id)?'icon-done': expandedId===l.id?'icon-play':'icon-num']">
                  <template v-if="isDone(l.id)"><svg width="10" height="10" fill="none" stroke="currentColor" stroke-width="3" viewBox="0 0 24 24"><polyline points="20 6 9 17 4 12"/></svg></template>
                  <template v-else-if="expandedId===l.id"><svg width="9" height="9" fill="currentColor" viewBox="0 0 24 24"><polygon points="5 3 19 12 5 21 5 3"/></svg></template>
                  <template v-else>{{ idx+1 }}</template>
                </div>

                <div class="sl-body">
                  <div class="sl-title">{{ l.title }}</div>
                  <div class="sl-meta">
                    <span :class="['sl-tag', lessonTypeTag(l).cls]">{{ lessonTypeTag(l).label }}</span>
                    <span v-if="l.durationSeconds" class="sl-dur">{{ fmtDuration(l.durationSeconds) }}</span>
                    <span v-if="quizMap[l.id]" class="sl-tag sl-quiz">🧩 <span v-if="bestScoreMap[l.id]!==undefined" :class="['sl-score', bestScoreMap[l.id]>=(quizMap[l.id].passingScore||60)?'pass':'fail']">{{ bestScoreMap[l.id] }}%</span></span>
                  </div>
                </div>

                <div class="sl-right">
                  <span v-if="!canViewContent" class="sl-lock">🔒</span>
                  <div v-else-if="isDone(l.id)" class="sl-done-badge"><svg width="9" height="9" fill="none" stroke="currentColor" stroke-width="3" viewBox="0 0 24 24"><polyline points="20 6 9 17 4 12"/></svg></div>
                </div>
              </div>
            </template>
          </div><!-- end sb-lessons -->

          <!-- Lesson detail panel (bài đang mở) -->
          <div v-if="expandedId && canViewContent" class="sl-detail">
            <template v-for="l in lessons" :key="'ld'+l.id">
              <template v-if="l.id===expandedId">
                <div v-if="l.content" class="sld-text">{{ l.content }}</div>

                <!-- Attachments -->
                <div v-if="l.attachments && l.attachments.length" class="sld-attachments">
                  <div class="sld-att-label">Tài liệu đính kèm</div>
                  <a v-for="(att, i) in l.attachments" :key="i"
                     :href="att.url" target="_blank" class="sld-att-item">
                    <span class="sld-att-icon">
                      {{ att.type === 'pdf' ? '📄' : att.type === 'video' ? '🎬' : '📎' }}
                    </span>
                    <span class="sld-att-name">{{ att.name }}</span>
                    <svg width="11" height="11" fill="none" stroke="currentColor" stroke-width="2" viewBox="0 0 24 24" class="sld-att-ext"><path d="M18 13v6a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V8a2 2 0 0 1 2-2h6"/><polyline points="15 3 21 3 21 9"/><line x1="10" y1="14" x2="21" y2="3"/></svg>
                  </a>
                </div>

                <div v-if="quizMap[l.id]" class="sld-quiz">
                  <div class="sldq-left">
                    <div class="sldq-title">🧩 {{ quizMap[l.id].title }}</div>
                    <div class="sldq-meta">
                      {{ quizMap[l.id].questionCount }} câu ·
                      Đạt {{ quizMap[l.id].passingScore }}%
                      <template v-if="quizMap[l.id].timeLimitMinutes"> · ⏱ {{ quizMap[l.id].timeLimitMinutes }}p</template>
                    </div>
                    <div v-if="bestScoreMap[l.id]!==undefined"
                         :class="['sldq-best', bestScoreMap[l.id]>=(quizMap[l.id].passingScore||60)?'pass':'fail']">
                      Điểm cao nhất: {{ bestScoreMap[l.id] }}/100
                    </div>
                  </div>
                  <button class="btn-quiz" @click.stop="startQuiz(l.id)" :disabled="quizLoading===l.id">
                    <svg width="12" height="12" fill="none" stroke="currentColor" stroke-width="2.5" viewBox="0 0 24 24"><polygon points="5 3 19 12 5 21 5 3"/></svg>
                    {{ quizLoading===l.id?'...': bestScoreMap[l.id]!==undefined?'Làm lại':'Bắt đầu' }}
                  </button>
                </div>

                <div v-if="isEnrolled && !auth.isAdmin" class="sld-actions">
                  <template v-if="!isDone(l.id)">
                    <div v-if="quizMap[l.id] && !hasPassedQuiz(l.id)" class="gate-notice">
                      <svg width="11" height="11" fill="none" stroke="currentColor" stroke-width="2" viewBox="0 0 24 24"><circle cx="12" cy="12" r="10"/><line x1="12" y1="8" x2="12" y2="12"/><line x1="12" y1="16" x2="12.01" y2="16"/></svg>
                      Vượt qua quiz để hoàn thành
                    </div>
                    <!-- ASSIGNMENT: complete happens inside AssignmentPlayer -->
                    <button v-if="l.lessonType !== 'ASSIGNMENT'"
                            @click.stop="markComplete(l.id)"
                            :disabled="marking===l.id||(quizMap[l.id]&&!hasPassedQuiz(l.id))"
                            class="btn-complete">
                      <svg width="11" height="11" fill="none" stroke="currentColor" stroke-width="3" viewBox="0 0 24 24"><polyline points="20 6 9 17 4 12"/></svg>
                      {{ marking===l.id?'Đang lưu...':'Đánh dấu hoàn thành' }}
                    </button>
                  </template>
                  <button v-else @click.stop="unmarkComplete(l.id)"
                          :disabled="marking===l.id" class="btn-unmark">
                    {{ marking===l.id?'...':'↩ Bỏ đánh dấu' }}
                  </button>
                </div>
              </template>
            </template>
          </div>

        </div><!-- end sidebar -->
      </div><!-- end cd-body -->
    </template>

    <!-- Modals -->
    <QuizPlayer v-if="activeQuiz&&showPlayer" :quiz="activeQuiz" :lessonId="activeQuizLessonId"
                @close="showPlayer=false" @done="onQuizDone"/>
    <QuizResult v-if="quizResult&&showResult" :result="quizResult" :choicesMap="activeChoicesMap"
                :canRetry="canRetryActive" @close="showResult=false" @retry="retryQuiz"/>

    <div v-if="toast" :class="['toast',toast.type]">{{ toast.msg }}</div>
  </div>
</template>

<script setup>
import { ref, computed, reactive, onMounted, onUnmounted, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import api from '../services/api'
import { useAuthStore } from '../stores/auth'
import { useCartStore } from '../stores/cart'
import QuizPlayer        from '../components/QuizPlayer.vue'
import QuizResult        from '../components/QuizResult.vue'
import VideoPlayer       from '../components/VideoPlayer.vue'
import CourseReview      from '../components/CourseReview.vue'
import LessonQA          from '../components/LessonQA.vue'
import LessonNotes       from '../components/LessonNotes.vue'
import AssignmentPlayer  from '../components/AssignmentPlayer.vue'
import InstructorCard    from '../components/InstructorCard.vue'

const route     = useRoute()
const router    = useRouter()
const auth      = useAuthStore()
const cartStore = useCartStore()

// ── Core state ─────────────────────────────────────────────────────────────
const course     = ref(null)
const lessons    = ref([])
const sections   = ref([])      // ← NEW
const loading    = ref(true)
const enrolling  = ref(false)
const isEnrolled = ref(false)
const paying     = ref(false)

// ── Section helpers ────────────────────────────────────────────────────────
// Track which sections are collapsed (by section id)
const collapsedSections = ref(new Set())

function toggleSection(id) {
  const s = new Set(collapsedSections.value)
  s.has(id) ? s.delete(id) : s.add(id)
  collapsedSections.value = s
}

function getLessonsForSection(sectionId) {
  return lessons.value.filter(l => l.sectionId === sectionId)
}

const unassignedLessons = computed(() =>
    lessons.value.filter(l => !l.sectionId)
)

// Global lesson index (1-based) shown in the icon
const lessonIdxMap = computed(() => {
  const m = {}
  lessons.value.forEach((l, i) => { m[l.id] = i + 1 })
  return m
})
function getLessonGlobalIdx(id) { return lessonIdxMap.value[id] ?? '' }

// ── Search ─────────────────────────────────────────────────────────────────
const lessonSearch = ref('')

const filteredLessons = computed(() => {
  const q = lessonSearch.value.trim().toLowerCase()
  if (!q) return []
  return lessons.value.filter(l => l.title.toLowerCase().includes(q))
})

function highlightSearch(title) {
  const q = lessonSearch.value.trim()
  if (!q) return title
  const re = new RegExp(`(${q.replace(/[.*+?^${}()|[\]\\]/g, '\\$&')})`, 'gi')
  return title.replace(re, '<mark class="search-hl">$1</mark>')
}

// ── Section total duration ─────────────────────────────────────────────────
function getSectionDuration(sectionId) {
  const total = getLessonsForSection(sectionId)
      .reduce((sum, l) => sum + (l.durationSeconds || 0), 0)
  if (!total) return ''
  const h = Math.floor(total / 3600)
  const m = Math.floor((total % 3600) / 60)
  if (h > 0) return `${h}g ${m}p`
  return `${m} phút`
}

// ── Auto-next ──────────────────────────────────────────────────────────────
const autoNext          = ref(false)
const autoNextCountdown = ref(null)
let autoNextTimer       = null
let autoNextInterval    = null

function startAutoNext() {
  if (!autoNext.value) return
  const currentIdx = lessons.value.findIndex(l => l.id === expandedId.value)
  if (currentIdx === -1 || currentIdx >= lessons.value.length - 1) return
  autoNextCountdown.value = 5
  autoNextInterval = setInterval(() => {
    autoNextCountdown.value--
    if (autoNextCountdown.value <= 0) {
      clearInterval(autoNextInterval)
      autoNextCountdown.value = null
      const next = lessons.value[currentIdx + 1]
      if (next && canViewContent.value) toggle(next.id)
    }
  }, 1000)
}

function cancelAutoNext() {
  clearInterval(autoNextInterval)
  autoNextCountdown.value = null
}


// ── Price / cart / wishlist helpers (unchanged) ────────────────────────────
function formatPrice(price) {
  if (!price || price === 0) return 'Miễn phí'
  return new Intl.NumberFormat('vi-VN', { style: 'currency', currency: 'VND' }).format(price)
}

const inCart = computed(() => cartStore.has(Number(route.params.id)))
function toggleCart() {
  if (!course.value) return
  if (cartStore.has(Number(route.params.id))) {
    cartStore.remove(Number(route.params.id)); showToast('Đã xóa khỏi giỏ hàng')
  } else {
    const added = cartStore.add(course.value)
    if (added) {
      showToast('✅ Đã thêm vào giỏ hàng!')
    } else {
      showToast('❌ Không thể thêm khóa học này vào giỏ hàng!', 'error')
    }
  }
}

const _wlKey   = auth.user?.id ? `wl_${auth.user.id}` : 'wl_guest'
const wishSet2 = ref(new Set(JSON.parse(localStorage.getItem(_wlKey) || '[]').map(Number)))
const inWish   = computed(() => wishSet2.value.has(Number(route.params.id)))
function toggleWish() {
  const id = Number(route.params.id)
  wishSet2.value.has(id) ? (wishSet2.value.delete(id), showToast('Đã xóa khỏi yêu thích'))
      : (wishSet2.value.add(id),    showToast('❤️ Đã thêm vào yêu thích!'))
  localStorage.setItem(_wlKey, JSON.stringify([...wishSet2.value]))
  window.dispatchEvent(new Event('localStorageUpdated'))
}

// ── Other state ────────────────────────────────────────────────────────────
const courseAvgRating   = ref(null)
const eligibility       = ref(null)
const expandedId        = ref(null)

// Watch lesson completion to trigger auto-next
watch(expandedId, () => { cancelAutoNext() })

const marking           = ref(null)
const toast             = ref(null)
const progress          = reactive({ percentage: 0, completedLessons: 0, totalLessons: 0, courseCompleted: false, completedLessonIds: [] })

// quiz
const quizMap           = ref({})
const bestScoreMap      = ref({})
const attemptHistoryMap = ref({})
const quizLoading       = ref(null)
const activeQuiz        = ref(null)
const activeQuizLessonId = ref(null)
const showPlayer        = ref(false)
const quizResult        = ref(null)
const showResult        = ref(false)
const activeChoicesMap  = ref({})
const canRetryActive    = ref(true)

// ── Computed ───────────────────────────────────────────────────────────────
const icons      = ['🖥️','📐','🔬','📊','🎨','⚙️','🌐','📱','🤖','🧮']
const courseIcon = computed(() => icons[(Number(route.params.id)||0) % icons.length])
const isDone     = id => progress.completedLessonIds.includes(id)
const isOwnCourse    = computed(() => auth.isInstructor && course.value?.instructor === auth.user?.username)
const canViewContent = computed(() => isEnrolled.value || auth.isAdmin || isOwnCourse.value)
const expandedLesson = computed(() => lessons.value.find(l => l.id === expandedId.value) || null)

const GRADS = [
  'linear-gradient(135deg,#6366f1,#8b5cf6)',
  'linear-gradient(135deg,#0ea5e9,#2563eb)',
  'linear-gradient(135deg,#10b981,#059669)',
  'linear-gradient(135deg,#f59e0b,#d97706)',
  'linear-gradient(135deg,#ef4444,#dc2626)',
  'linear-gradient(135deg,#8b5cf6,#ec4899)',
]
const heroBgStyle = computed(() => {
  const idx = (Number(route.params.id)||0) % GRADS.length
  return `background:${GRADS[idx]}`
})

const TABS = [
  { key: 'overview', label: 'Tổng quan' },
  { key: 'notes',    label: 'Ghi chú'   },
  { key: 'reviews',  label: 'Đánh giá'  },
  { key: 'qa',       label: 'Hỏi đáp'   },
]
const activeTab = ref('overview')

// ── Helpers ────────────────────────────────────────────────────────────────
function showToast(m, t='success') { toast.value={msg:m,type:t}; setTimeout(()=>toast.value=null,3500) }
function toggle(id) { expandedId.value = expandedId.value===id ? null : id }
function applyProgress(d) {
  progress.percentage         = d.percentage         ?? 0
  progress.completedLessons   = d.completedLessons   ?? 0
  progress.totalLessons       = d.totalLessons       ?? 0
  progress.courseCompleted    = d.courseCompleted     ?? false
  progress.completedLessonIds = d.completedLessonIds ?? []
}

// Called from LessonNotes @seek — switch to that lesson
function onSeekNote(lessonId, _ts) {
  // Switch to the lesson; VideoPlayer handles timestamp via its own store
  expandedId.value = lessonId
}

// ── Markdown renderer (simple) ────────────────────────────────────────────
function renderMarkdown(text) {
  if (!text) return ''
  return text
      .replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;')
      .replace(/\*\*(.+?)\*\*/g, '<strong>$1</strong>')
      .replace(/\*(.+?)\*/g, '<em>$1</em>')
      .replace(/`(.+?)`/g, '<code class="md-code">$1</code>')
      .replace(/^#{3}\s+(.+)$/gm, '<h3 class="md-h3">$1</h3>')
      .replace(/^#{2}\s+(.+)$/gm, '<h2 class="md-h2">$1</h2>')
      .replace(/^#{1}\s+(.+)$/gm, '<h1 class="md-h1">$1</h1>')
      .replace(/^\d+\.\s+(.+)$/gm, '<li class="md-oli">$1</li>')
      .replace(/^[-*]\s+(.+)$/gm, '<li class="md-uli">$1</li>')
      .replace(/\n\n/g, '</p><p class="md-p">')
      .replace(/\n/g, '<br/>')
}

// ── Lesson type helpers ────────────────────────────────────────────────────
function lessonTypeTag(l) {
  const t = l.lessonType || (l.videoUrl ? 'VIDEO' : 'ARTICLE')
  const map = {
    VIDEO: { cls: 'sl-video', icon: '▶', label: 'Video' },
    ARTICLE: { cls: 'sl-doc', icon: '📄', label: 'Bài viết' },
    QUIZ: { cls: 'sl-quiz', icon: '🧩', label: 'Quiz' },
    ASSIGNMENT: { cls: 'sl-assign', icon: '📝', label: 'Bài tập' },
    CODING_EXERCISE: { cls: 'sl-code', icon: '💻', label: 'Code' },
  }
  return map[t] || map['ARTICLE']
}

// ── Data fetching ──────────────────────────────────────────────────────────
async function fetchCourse() {
  try {
    const [cr, lr, sr] = await Promise.all([
      api.get(`/courses/${route.params.id}`),
      api.get(`/lessons/course/${route.params.id}`),
      // Sections endpoint — graceful fallback if not yet deployed
      api.get(`/sections/course/${route.params.id}`).catch(() => ({ data: [] }))
    ])
    course.value   = cr.data
    lessons.value  = Array.isArray(lr.data) ? lr.data : []
    sections.value = Array.isArray(sr.data) ? sr.data : []
  } catch (e) {
    console.error('[CourseDetail] fetchCourse error:', e)
    course.value = null
  }
}

async function fetchEligibility() {
  if (!isEnrolled.value) return
  try { const r = await api.get(`/certificates/eligibility?courseId=${route.params.id}`); eligibility.value = r.data } catch {}
}

async function checkEnrolled() {
  try {
    const r = await api.get(`/enrollments/user/${auth.user?.id}`)
    isEnrolled.value = r.data.some(e => e.course?.id == route.params.id)
  } catch {}
}

async function fetchProgress() {
  if (!isEnrolled.value) return
  try { const r = await api.get(`/progress?courseId=${route.params.id}`); applyProgress(r.data) } catch {}
}

async function fetchAllQuizMeta() {
  const ls = Array.isArray(lessons.value) ? lessons.value : []
  if ((!isEnrolled.value && !auth.isAdmin && !isOwnCourse.value) || !ls.length) return
  await Promise.allSettled(ls.map(l => fetchQuizMeta(l.id)))
}

async function fetchQuizMeta(lessonId) {
  try {
    const r = await api.get(`/quizzes/lesson/${lessonId}/meta`)
    if (r.data?.id) {
      quizMap.value = { ...quizMap.value, [lessonId]: r.data }
      await fetchAttemptHistory(lessonId, r.data.id)
    }
  } catch {}
}

async function fetchAttemptHistory(lessonId, quizId) {
  try {
    const r = await api.get(`/quizzes/${quizId}/attempts`)
    const attempts = Array.isArray(r.data) ? r.data : []
    attemptHistoryMap.value = { ...attemptHistoryMap.value, [lessonId]: attempts }
    if (attempts.length) {
      bestScoreMap.value = { ...bestScoreMap.value, [lessonId]: Math.max(...attempts.map(a => a.score ?? 0)) }
    }
  } catch {}
}

// ── Coupon ─────────────────────────────────────────────────────────────────
const couponCode    = ref('')
const couponApplied = ref(false)
const couponLoading = ref(false)
const couponMsg     = ref('')
const couponMsgType = ref('success')
const discountedPrice = ref(null)

async function applyCoupon() {
  if (!couponCode.value.trim() || couponLoading.value) return
  couponLoading.value = true
  couponMsg.value = ''
  try {
    const r = await api.post('/coupons/apply', {
      code: couponCode.value.trim(),
      price: course.value?.price || 0
    })
    discountedPrice.value = r.data.finalPrice ?? null
    couponApplied.value = true
    couponMsg.value = `✅ Giảm ${formatPrice(r.data.discountAmount ?? 0)} — còn ${formatPrice(r.data.finalPrice ?? 0)}`
    couponMsgType.value = 'success'
  } catch (e) {
    couponMsg.value = e.response?.data?.error || 'Mã không hợp lệ hoặc đã hết hạn'
    couponMsgType.value = 'error'
  } finally {
    couponLoading.value = false
  }
}

function removeCoupon() {
  couponCode.value = ''
  couponApplied.value = false
  discountedPrice.value = null
  couponMsg.value = ''
}

// ── Enroll ─────────────────────────────────────────────────────────────────
async function enroll() {
  if (course.value && !course.value.isFree && course.value.price > 0) {
    paying.value = true
    try {
      const r = await api.post(`/payment/create?courseId=${route.params.id}`)
      router.push({ path: '/payment/confirm', query: { txnRef: r.data.txnRef, amount: r.data.amount, courseId: String(r.data.courseId), courseTitle: r.data.courseTitle } })
    } catch (pe) {
      showToast('Lỗi tạo thanh toán: ' + (pe.response?.data?.error || pe.message), 'error')
      paying.value = false
    }
    return
  }
  enrolling.value = true
  try {
    await api.post(`/enrollments/enroll?courseId=${route.params.id}`)
    isEnrolled.value = true
    await fetchProgress(); await fetchAllQuizMeta()
    showToast('Đăng ký thành công! Chúc bạn học tốt 🎉')
  } catch (e) {
    showToast(e.response?.data?.error || 'Lỗi đăng ký!', 'error')
  } finally { enrolling.value = false }
}

// ── Progress ───────────────────────────────────────────────────────────────
function hasPassedQuiz(lessonId) {
  return (attemptHistoryMap.value[lessonId] || [])
      .some(a => a.passed === true || a.score >= (quizMap.value[lessonId]?.passingScore ?? 60))
}

async function markComplete(lessonId) {
  marking.value = lessonId
  try {
    const r = await api.post(`/progress/complete?lessonId=${lessonId}`)
    applyProgress(r.data)
    showToast(r.data.courseCompleted ? '🎉 Hoàn thành khóa học!' : `✅ (${r.data.completedLessons}/${r.data.totalLessons} bài)`)
    // Trigger auto-next after marking done
    startAutoNext()
  } catch(e) { showToast(e.response?.data?.error||'Lỗi!','error') }
  finally { marking.value = null }
}

async function unmarkComplete(lessonId) {
  marking.value = lessonId
  try {
    const r = await api.delete(`/progress/complete?lessonId=${lessonId}`)
    applyProgress(r.data); showToast('↩ Đã bỏ đánh dấu')
  } catch(e) { showToast(e.response?.data?.error||'Lỗi!','error') }
  finally { marking.value = null }
}

// ── Quiz ───────────────────────────────────────────────────────────────────
async function startQuiz(lessonId) {
  quizLoading.value = lessonId
  try {
    const r = await api.get(`/quizzes/lesson/${lessonId}/start`)
    activeQuiz.value = r.data; activeQuizLessonId.value = lessonId
    const map = {}
    ;(r.data.questions || []).forEach(q => { map[q.id] = q.choices || [] })
    activeChoicesMap.value = map
    const quiz = quizMap.value[lessonId]
    canRetryActive.value = quiz?.maxAttempts ? (attemptHistoryMap.value[lessonId]||[]).length < quiz.maxAttempts : true
    showPlayer.value = true; quizResult.value = null
  } catch(e) { showToast(e.response?.data?.error||'Không thể tải quiz!','error') }
  finally { quizLoading.value = null }
}

function onQuizDone(result, choicesMap) {
  showPlayer.value = false; quizResult.value = result; showResult.value = true
  if (choicesMap) activeChoicesMap.value = choicesMap
  const lessonId = activeQuizLessonId.value
  if (lessonId) {
    const prev = attemptHistoryMap.value[lessonId] || []
    attemptHistoryMap.value = { ...attemptHistoryMap.value, [lessonId]: [result, ...prev] }
    bestScoreMap.value = { ...bestScoreMap.value, [lessonId]: Math.max(result.score, bestScoreMap.value[lessonId] ?? 0) }
  }
  result.passed ? showToast(`🎉 Xuất sắc! Điểm: ${result.score}/100`)
      : showToast(`Điểm: ${result.score}/100 — Chưa đạt. Hãy thử lại!`, 'error')
}

async function viewAttemptResult(attemptId) {
  try { const r = await api.get(`/quizzes/attempts/${attemptId}/result`); quizResult.value = r.data; showResult.value = true }
  catch { showToast('Không thể tải kết quả!','error') }
}

function retryQuiz() { showResult.value = false; if (activeQuiz.value) showPlayer.value = true }

function fmtDuration(s) {
  if (!s) return ''
  const m = Math.floor(s/60), sec = s%60
  return m > 0 ? `${m}:${String(sec).padStart(2,'0')}` : `${sec}s`
}

// ── Mount ──────────────────────────────────────────────────────────────────
onMounted(async () => {
  loading.value = true
  try {
    await Promise.all([fetchCourse(), checkEnrolled()])
    await fetchEligibility(); await fetchProgress(); await fetchAllQuizMeta()
  } catch (e) { console.error('[CourseDetail] onMounted error:', e) }
  finally { loading.value = false }
})

onUnmounted(() => {
  cancelAutoNext()
})
</script>

<style scoped>
/* VARIABLES */
.cd-root {
  --nb: var(--ud-navbar-h, 56px);
  --tb: 50px;
}

/* ROOT */
.cd-root { min-height:calc(100vh - var(--nb)); background:var(--bg); display:flex; flex-direction:column; overflow:hidden; }

/* TOP BAR */
.cd-topbar { display:flex; align-items:center; gap:.85rem; padding:0 1.4rem; height:var(--tb); flex-shrink:0; background:var(--surface); border-bottom:1.5px solid var(--border); position:sticky; top:0; z-index:10; box-shadow:0 1px 4px rgba(0,0,0,.05); }
.btn-back { display:inline-flex; align-items:center; gap:.3rem; padding:.32rem .75rem; border:1.5px solid var(--border); border-radius:100px; background:var(--surface); color:var(--muted); font-size:.78rem; font-weight:600; cursor:pointer; font-family:inherit; transition:all .15s; flex-shrink:0; white-space:nowrap; }
.btn-back:hover { border-color:var(--accent); color:var(--accent); background:var(--accent-light); }
.topbar-mid { flex:1; overflow:hidden; }
.topbar-title { font-size:.86rem; font-weight:700; color:var(--text); white-space:nowrap; overflow:hidden; text-overflow:ellipsis; display:block; }
.topbar-right { display:flex; gap:.5rem; align-items:center; flex-shrink:0; }
.topbar-chip { font-size:.74rem; color:var(--muted); background:var(--surface2); border:1px solid var(--border); padding:.12rem .5rem; border-radius:100px; white-space:nowrap; }

/* 2-COL BODY */
.cd-body { display:grid; grid-template-columns:1fr 330px; height:calc(100vh - var(--nb) - var(--tb)); overflow:hidden; }

/* LEFT COLUMN */
.cd-main { display:flex; flex-direction:column; overflow-y:auto; min-width:0; }
.cd-main::-webkit-scrollbar { width:4px; }
.cd-main::-webkit-scrollbar-thumb { background:var(--border2); border-radius:2px; }

/* Video area */
.cd-video-area { flex-shrink:0; width:100%; background:var(--surface); position:relative; }
.cd-video-area.is-video { background:#000; }
.cd-video-area.is-video .vp-player { aspect-ratio:16/9; overflow:hidden; }
.cd-video-area.is-article, .cd-video-area.is-quiz, .cd-video-area.is-assignment, .cd-video-area.is-coding { aspect-ratio:unset; overflow:visible; }
.hero-banner { width:100%; height:100%; display:flex; align-items:center; justify-content:center; position:relative; }
.hero-img { width:100%; height:100%; object-fit:cover; display:block; }
.hero-overlay { position:absolute; inset:0; display:flex; flex-direction:column; align-items:center; justify-content:center; gap:.7rem; }
.hero-icon { font-size:3.5rem; line-height:1; filter:drop-shadow(0 2px 8px rgba(0,0,0,.5)); }
.hero-course-name { font-size:.95rem; font-weight:800; color:#fff; text-align:center; padding:0 2rem; text-shadow:0 2px 8px rgba(0,0,0,.5); max-width:420px; }
.btn-play-big { position:absolute; bottom:1.2rem; left:50%; transform:translateX(-50%); display:flex; align-items:center; gap:.45rem; padding:.58rem 1.4rem; background:var(--accent); color:#fff; border:none; border-radius:100px; font-size:.84rem; font-weight:700; cursor:pointer; font-family:inherit; box-shadow:0 4px 16px rgba(37,99,235,.4); transition:all .15s; white-space:nowrap; }
.btn-play-big:hover { background:var(--accent-dark); transform:translateX(-50%) translateY(-1px); }
.no-video { width:100%; height:100%; display:flex; flex-direction:column; align-items:center; justify-content:center; gap:.6rem; background:var(--surface2); }
.no-video-icon { font-size:2.2rem; }
.no-video-title { font-size:.88rem; color:var(--text2); font-weight:600; }

/* TABS */
.cd-tabs { display:flex; padding:0 1.2rem; background:var(--surface); border-bottom:1.5px solid var(--border); flex-shrink:0; }
.cd-tab { padding:.72rem 1rem; font-size:.82rem; font-weight:600; color:var(--muted); background:none; border:none; border-bottom:2.5px solid transparent; cursor:pointer; font-family:inherit; transition:all .15s; white-space:nowrap; margin-bottom:-1.5px; }
.cd-tab:hover { color:var(--text2); }
.cd-tab.active { color:var(--accent); border-bottom-color:var(--accent); }

/* PANELS */
.cd-panel { padding:1.25rem 1.5rem; }
.cd-panel-notes { padding:0; }

/* Enroll strip */
.enroll-strip { display:flex; flex-direction:column; gap:.75rem; background:var(--surface2); border:1.5px solid var(--border); border-radius:12px; padding:.9rem 1.1rem; margin-bottom:1.1rem; }
.es-price { display:flex; align-items:baseline; gap:.55rem; }
.es-amount { font-size:1.35rem; font-weight:800; color:var(--text); }
.es-original { font-size:.88rem; color:var(--muted); text-decoration:line-through; }
.es-free { font-size:1rem; font-weight:700; color:var(--green); }
.es-actions { display:flex; gap:.5rem; align-items:center; flex-wrap:wrap; }

/* Coupon */
.es-coupon { display:flex; flex-direction:column; gap:.35rem; }
.coupon-row { display:flex; gap:.4rem; }
.coupon-input { flex:1; border:1.5px solid var(--border); border-radius:7px; padding:.38rem .7rem; font-size:.8rem; color:var(--text); background:var(--surface); font-family:inherit; outline:none; transition:border-color .15s; }
.coupon-input:focus { border-color:var(--accent); }
.coupon-input:disabled { opacity:.6; cursor:not-allowed; }
.coupon-btn { padding:.38rem .9rem; border-radius:7px; font-size:.78rem; font-weight:700; cursor:pointer; font-family:inherit; border:1.5px solid var(--accent); color:var(--accent); background:transparent; transition:all .15s; white-space:nowrap; }
.coupon-btn:hover:not(:disabled) { background:var(--accent); color:#fff; }
.coupon-btn:disabled { opacity:.5; cursor:not-allowed; }
.coupon-msg { font-size:.74rem; font-weight:600; padding:.2rem 0; }
.coupon-msg.success { color:var(--green); }
.coupon-msg.error { color:var(--red,#dc2626); }

/* Guarantee badge */
.es-guarantee { display:flex; align-items:center; gap:.45rem; font-size:.75rem; color:var(--green); font-weight:600; }
.btn-buy { padding:.58rem 1.2rem; background:var(--accent); color:#fff; border:none; border-radius:8px; font-size:.85rem; font-weight:700; cursor:pointer; font-family:inherit; transition:all .15s; white-space:nowrap; }
.btn-buy:hover:not(:disabled) { background:var(--accent-dark); }
.btn-buy:disabled { opacity:.5; cursor:not-allowed; }
.btn-cart { padding:.52rem 1rem; background:var(--surface); color:var(--text); border:1.5px solid var(--border); border-radius:8px; font-size:.82rem; font-weight:600; cursor:pointer; font-family:inherit; transition:all .15s; white-space:nowrap; }
.btn-cart:hover { border-color:var(--accent); color:var(--accent); }
.btn-cart.active { background:var(--accent-light); border-color:var(--accent); color:var(--accent); }
.btn-wish { padding:.52rem .8rem; background:none; border:1.5px solid var(--border); border-radius:8px; font-size:.88rem; cursor:pointer; transition:all .15s; }
.btn-wish:hover, .btn-wish.active { border-color:#ef4444; }

/* Overview */
.ov-section { margin-bottom:1.1rem; }
.ov-h3 { font-size:.9rem; font-weight:800; color:var(--text); margin-bottom:.6rem; }
.ov-desc { font-size:.87rem; color:var(--text2); line-height:1.75; }
.ov-stats-row { display:flex; flex-wrap:wrap; gap:.6rem 1.4rem; padding:.75rem 0; border-top:1px solid var(--border); border-bottom:1px solid var(--border); margin-bottom:.9rem; }
.ov-stat { display:flex; align-items:center; gap:.38rem; font-size:.82rem; color:var(--text2); }
.ov-stat strong { color:var(--text); }
.ov-instructor { display:flex; align-items:center; gap:.75rem; }
.ov-inst-av { width:40px; height:40px; border-radius:50%; background:linear-gradient(135deg,var(--accent),#7c3aed); color:#fff; font-size:1rem; font-weight:800; display:flex; align-items:center; justify-content:center; flex-shrink:0; }
.ov-inst-name { font-size:.87rem; font-weight:700; color:var(--text); }
.ov-inst-role { font-size:.74rem; color:var(--muted); margin-top:.08rem; }
.ov-cert-box { background:var(--surface2); border:1.5px solid var(--border); border-radius:11px; padding:.85rem 1rem; margin-top:.9rem; }
.ocb-title { font-size:.8rem; font-weight:700; margin-bottom:.55rem; }
.ocb-row { display:flex; align-items:center; gap:.5rem; font-size:.8rem; color:var(--text2); margin-bottom:.28rem; }
.ocb-dot { width:14px; height:14px; border-radius:50%; flex-shrink:0; }
.ocb-dot.ok { background:var(--green); }
.ocb-dot.ng { background:var(--border); border:2px solid var(--border2); }
.hint-box { display:flex; flex-direction:column; align-items:center; gap:.65rem; padding:2.5rem 1rem; color:var(--muted); text-align:center; }
.hint-box p { font-size:.84rem; }

/* ═══ SIDEBAR ═══ */
.cd-sidebar { border-left:1.5px solid var(--border); background:var(--surface); display:flex; flex-direction:column; overflow:hidden; }
.sidebar-hd { display:flex; align-items:center; justify-content:space-between; padding:.85rem 1.1rem .7rem; border-bottom:1.5px solid var(--border); flex-shrink:0; background:var(--surface); position:sticky; top:0; z-index:1; }
.sb-title { font-size:.86rem; font-weight:800; color:var(--text); }
.sb-hd-right { display:flex; align-items:center; gap:.5rem; }
.sb-count { font-size:.71rem; color:var(--muted); background:var(--surface2); border:1px solid var(--border); padding:.08rem .42rem; border-radius:100px; }

/* Auto-next toggle button */
.sb-autonext-btn { display:inline-flex; align-items:center; gap:.3rem; padding:.2rem .55rem; border-radius:100px; font-size:.67rem; font-weight:700; cursor:pointer; border:1.5px solid var(--border); background:var(--surface2); color:var(--muted); font-family:inherit; transition:all .15s; }
.sb-autonext-btn:hover { border-color:var(--accent); color:var(--accent); }
.sb-autonext-btn.active { background:var(--accent-light); border-color:var(--accent); color:var(--accent); }

/* Search box */
.sb-search-wrap { position:relative; padding:.55rem 1.1rem; border-bottom:1px solid var(--border); flex-shrink:0; display:flex; align-items:center; gap:.5rem; }
.sb-search-icon { color:var(--muted); flex-shrink:0; }
.sb-search-input { flex:1; background:none; border:none; outline:none; font-size:.8rem; color:var(--text); font-family:inherit; }
.sb-search-input::placeholder { color:var(--muted); }
.sb-search-clear { background:none; border:none; cursor:pointer; color:var(--muted); display:flex; align-items:center; padding:.1rem; border-radius:3px; flex-shrink:0; }
.sb-search-clear:hover { color:var(--text); }

/* Search results */
.sb-search-results { flex:1; overflow-y:auto; }
.sb-search-empty { padding:1.2rem 1.1rem; font-size:.8rem; color:var(--muted); text-align:center; }
:deep(.search-hl) { background:var(--yellow-light,#fef9c3); color:var(--text); border-radius:2px; padding:0 1px; font-style:normal; }

/* Auto-next banner */
.sb-autonext-banner { display:flex; align-items:center; gap:.5rem; padding:.55rem 1.1rem; background:var(--accent-light); border-bottom:1px solid var(--border); font-size:.78rem; color:var(--accent); font-weight:600; flex-shrink:0; }
.sb-autonext-banner strong { font-weight:800; }
.anb-cancel { margin-left:auto; background:none; border:1.5px solid var(--accent); color:var(--accent); border-radius:6px; padding:.15rem .55rem; font-size:.7rem; font-weight:700; cursor:pointer; font-family:inherit; transition:all .15s; }
.anb-cancel:hover { background:var(--accent); color:#fff; }
.slide-down-enter-active, .slide-down-leave-active { transition:all .2s; }
.slide-down-enter-from, .slide-down-leave-to { opacity:0; transform:translateY(-8px); }

/* Section meta with duration */
.sec-meta-col { display:flex; flex-direction:column; align-items:flex-end; flex-shrink:0; gap:.08rem; }
.sec-dur { font-size:.6rem; color:var(--muted); white-space:nowrap; }

/* Progress */
.sb-progress { padding:.65rem 1.1rem .55rem; border-bottom:1px solid var(--border); flex-shrink:0; }
.sbp-bar-wrap { height:5px; background:var(--border); border-radius:100px; overflow:hidden; margin-bottom:.38rem; }
.sbp-bar-fill { height:100%; background:var(--accent); border-radius:100px; transition:width .4s; }
.sbp-bar-fill.done { background:var(--green); }
.sbp-label { display:flex; justify-content:space-between; font-size:.71rem; color:var(--muted); }
.sbp-done { color:var(--green); font-weight:700; }

/* Enroll strip */
.sb-enroll-strip { display:flex; align-items:center; justify-content:space-between; padding:.55rem 1.1rem; background:var(--accent-light); border-bottom:1px solid var(--border); flex-shrink:0; }
.sbe-price { font-size:.88rem; font-weight:700; color:var(--accent); }
.btn-enroll-sm { padding:.32rem .8rem; background:var(--accent); color:#fff; border:none; border-radius:7px; font-size:.76rem; font-weight:700; cursor:pointer; font-family:inherit; }
.btn-enroll-sm:disabled { opacity:.5; cursor:not-allowed; }
.sb-empty { padding:1.5rem 1.1rem; font-size:.82rem; color:var(--muted); text-align:center; }

/* Scrollable lesson list */
.sb-lessons { flex:1; overflow-y:auto; }
.sb-lessons::-webkit-scrollbar { width:3px; }
.sb-lessons::-webkit-scrollbar-thumb { background:var(--border2); }

/* ── Section headers ── */
.sb-section { border-bottom:1px solid var(--border); }
.sec-hd {
  width:100%;
  display:flex;
  align-items:flex-start;
  gap:.55rem;
  padding:.65rem 1rem;
  background:var(--surface2);
  border:none;
  border-bottom:1px solid var(--border);
  cursor:pointer;
  text-align:left;
  font-family:inherit;
  transition:background .12s;
}
.sec-hd:hover { background:var(--border); }
.sec-hd-other { cursor:default; }
.sec-hd-other:hover { background:var(--surface2); }
.sec-chevron {
  flex-shrink:0;
  margin-top:.15rem;
  color:var(--muted);
  transition:transform .2s;
}
.sec-chevron.collapsed { transform:rotate(-90deg); }
.sec-hd-body { flex:1; min-width:0; }
.sec-label { display:block; font-size:.62rem; font-weight:700; color:var(--muted); text-transform:uppercase; letter-spacing:.04em; margin-bottom:.12rem; }
.sec-title { display:block; font-size:.8rem; font-weight:700; color:var(--text); line-height:1.35; }
.sec-meta { flex-shrink:0; font-size:.67rem; color:var(--muted); margin-top:.15rem; white-space:nowrap; }

.sec-lessons { }

/* Lesson rows */
.sl-row { display:flex; align-items:center; gap:.65rem; padding:.65rem 1rem; border-bottom:1px solid var(--border); cursor:pointer; transition:background .12s; }
.sl-row:last-child { border-bottom:none; }
.sl-row:hover:not(.locked) { background:var(--surface2); }
.sl-row.active { background:var(--accent-light); border-left:3px solid var(--accent); padding-left:calc(1rem - 3px); }
.sl-row.locked { cursor:default; opacity:.6; }

.sl-icon { width:24px; height:24px; border-radius:6px; display:flex; align-items:center; justify-content:center; font-size:.68rem; font-weight:700; flex-shrink:0; border:1.5px solid var(--border); background:var(--surface2); color:var(--text2); }
.icon-done { background:var(--green-light); border-color:#a7f3d0; color:var(--green); }
.icon-play { background:var(--accent-light); border-color:#bfdbfe; color:var(--accent); }

.sl-body { flex:1; min-width:0; }
.sl-title { font-size:.8rem; font-weight:600; color:var(--text); line-height:1.38; display:-webkit-box; -webkit-line-clamp:2; -webkit-box-orient:vertical; overflow:hidden; }
.sl-row.active .sl-title { color:var(--accent); }
.sl-meta { display:flex; align-items:center; gap:.25rem; margin-top:.18rem; flex-wrap:wrap; }
.sl-tag { font-size:.6rem; font-weight:700; padding:.06rem .34rem; border-radius:4px; display:inline-flex; align-items:center; gap:.2rem; }
.sl-video  { background:#d1fae5; color:#059669; }
.sl-doc    { background:#f1f5f9; color:var(--muted); }
.sl-quiz   { background:#ede9fe; color:#7c3aed; }
.sl-assign { background:#fef3c7; color:#b45309; }
.sl-code   { background:#dbeafe; color:#1d4ed8; }
[data-theme="dark"] .sl-video  { background:rgba(16,185,129,.15); color:#34d399; }
[data-theme="dark"] .sl-doc    { background:var(--surface2); color:var(--muted); }
[data-theme="dark"] .sl-quiz   { background:rgba(124,58,237,.2); color:#a78bfa; }
[data-theme="dark"] .sl-assign { background:rgba(245,158,11,.15); color:#fbbf24; }
[data-theme="dark"] .sl-code   { background:rgba(59,130,246,.15); color:#60a5fa; }
.sl-dur   { font-size:.6rem; color:var(--muted); }
.sl-score { font-size:.6rem; font-weight:800; padding:.02rem .25rem; border-radius:3px; }
.sl-score.pass { background:var(--green-light); color:var(--green); }
.sl-score.fail { background:var(--red-light); color:var(--red); }
.sl-right { flex-shrink:0; }
.sl-lock { font-size:.75rem; }
.sl-done-badge { width:16px; height:16px; border-radius:50%; background:var(--green); color:#fff; display:flex; align-items:center; justify-content:center; }

/* Lesson detail */
.sl-detail { border-top:2px solid var(--border); background:var(--surface2); flex-shrink:0; }
.sld-text { padding:.8rem 1.1rem; font-size:.79rem; color:var(--text2); line-height:1.65; border-bottom:1px solid var(--border); }
.sld-quiz { padding:.75rem 1.1rem; display:flex; align-items:flex-start; justify-content:space-between; gap:.65rem; border-bottom:1px solid var(--border); }
.sldq-left { flex:1; min-width:0; }
.sldq-title { font-size:.8rem; font-weight:700; color:var(--text); margin-bottom:.2rem; }
.sldq-meta { font-size:.7rem; color:var(--muted); }
.sldq-best { margin-top:.25rem; font-size:.72rem; font-weight:700; }
.sldq-best.pass { color:var(--green); }
.sldq-best.fail { color:var(--red); }
.btn-quiz { display:inline-flex; align-items:center; gap:.28rem; padding:.34rem .72rem; background:var(--accent); color:#fff; border:none; border-radius:7px; font-size:.73rem; font-weight:700; cursor:pointer; font-family:inherit; white-space:nowrap; flex-shrink:0; }
.btn-quiz:hover:not(:disabled) { background:var(--accent-dark); }
.btn-quiz:disabled { opacity:.5; cursor:not-allowed; }
.sld-actions { padding:.65rem 1.1rem; display:flex; flex-direction:column; gap:.35rem; }
.gate-notice { display:flex; align-items:center; gap:.35rem; font-size:.72rem; color:var(--yellow); background:var(--yellow-light); border-radius:6px; padding:.3rem .6rem; }
.btn-complete { display:flex; align-items:center; justify-content:center; gap:.3rem; padding:.42rem; width:100%; background:var(--green); color:#fff; border:none; border-radius:8px; font-size:.76rem; font-weight:700; cursor:pointer; font-family:inherit; }
.btn-complete:hover:not(:disabled) { background:#047857; }
.btn-complete:disabled { opacity:.5; cursor:not-allowed; }
.btn-unmark { display:flex; align-items:center; justify-content:center; padding:.36rem; width:100%; background:var(--surface); color:var(--muted); border:1.5px solid var(--border); border-radius:8px; font-size:.74rem; font-weight:600; cursor:pointer; font-family:inherit; }
.btn-unmark:hover:not(:disabled) { border-color:var(--red); color:var(--red); }

/* SKELETON */
.sk { background:var(--border); border-radius:8px; animation:shimmer 1.4s ease-in-out infinite; }
@keyframes shimmer { 0%,100%{opacity:1} 50%{opacity:.35} }
.sk-video { width:100%; aspect-ratio:16/9; border-radius:0; }
.sk-back { width:80px; height:28px; }
.sk-title-bar { flex:1; height:16px; }
.sk-lesson-row { display:flex; align-items:center; gap:.65rem; padding:.65rem 1rem; border-bottom:1px solid var(--border); }
.sk-num { width:24px; height:24px; border-radius:6px; flex-shrink:0; }
.sk-lname { flex:1; height:13px; }

/* NOT FOUND */
.nf-wrap { display:flex; align-items:center; justify-content:center; min-height:60vh; }
.nf-box { text-align:center; max-width:380px; padding:2rem; }
.nf-box h2 { font-size:1.25rem; font-weight:700; margin-bottom:.5rem; }
.nf-box p { color:var(--muted); margin-bottom:1.4rem; font-size:.88rem; }
.btn-accent-pill { display:inline-flex; align-items:center; padding:.6rem 1.3rem; background:var(--accent); color:#fff; border-radius:100px; font-size:.85rem; font-weight:700; text-decoration:none; }

/* TOAST */
.toast { position:fixed; bottom:2rem; right:2rem; padding:.65rem 1.1rem; border-radius:10px; font-size:.82rem; font-weight:600; z-index:999; border:1.5px solid; animation:toastIn .22s ease; box-shadow:var(--shadow); }
.toast.success { background:var(--green-light); color:var(--green); border-color:#6ee7b7; }
.toast.error { background:var(--red-light); color:var(--red); border-color:#fca5a5; }
@keyframes toastIn { from{transform:translateX(100%);opacity:0} to{transform:translateX(0);opacity:1} }

/* RESPONSIVE */
@media (max-width:900px) { .cd-body { grid-template-columns:1fr 280px; } }
@media (max-width:700px) {
  .cd-body { grid-template-columns:1fr; height:auto; overflow:visible; }
  .cd-main { overflow:visible; }
  .cd-sidebar { height:auto; max-height:360px; border-left:none; border-top:2px solid var(--border); overflow-y:auto; }
}
@media (max-width:500px) {
  .cd-topbar { padding:0 .85rem; }
  .topbar-title { font-size:.79rem; }
  .cd-tabs { overflow-x:auto; flex-wrap:nowrap; padding:0 .85rem; }
  .cd-tab { flex-shrink:0; padding:.65rem .8rem; }
  .cd-panel { padding:1rem; }
}
/* ══════════════════════════════════════════
   LESSON TYPE VIEWS
   ══════════════════════════════════════════ */

/* ── ARTICLE VIEW ── */
.article-view {
  background: var(--surface);
  min-height: 340px;
  display: flex;
  flex-direction: column;
}
.av-header {
  padding: 1.5rem 2rem 1rem;
  border-bottom: 1px solid var(--border);
  background: var(--surface2);
}
.av-type-badge {
  display: inline-flex; align-items: center; gap: .4rem;
  font-size: .72rem; font-weight: 700;
  background: var(--accent-light); color: var(--accent);
  padding: .2rem .6rem; border-radius: 4px;
  margin-bottom: .65rem;
}
.av-title { font-size: 1.3rem; font-weight: 800; color: var(--text); margin: 0; line-height: 1.35; }
.av-body { padding: 1.5rem 2rem; flex: 1; }
.av-content {
  font-size: .92rem; line-height: 1.8; color: var(--text2);
  max-width: 100%;
}
:deep(.av-content .md-h1) { font-size: 1.4rem; font-weight: 800; margin: 1.2rem 0 .5rem; color: var(--text); }
:deep(.av-content .md-h2) { font-size: 1.15rem; font-weight: 700; margin: 1rem 0 .4rem; color: var(--text); }
:deep(.av-content .md-h3) { font-size: 1rem; font-weight: 700; margin: .8rem 0 .3rem; color: var(--text); }
:deep(.av-content .md-p)  { margin: .65rem 0; }
:deep(.av-content .md-uli), :deep(.av-content .md-oli) { margin: .3rem 0; padding-left: 1.2rem; }
:deep(.av-content .md-code) {
  background: var(--surface2); color: var(--accent);
  padding: .15rem .4rem; border-radius: 3px;
  font-family: monospace; font-size: .85em;
  border: 1px solid var(--border);
}
/* PDF & file attachments inside article */
.av-pdf-block {
  margin-top: 1.5rem;
  border: 1.5px solid var(--border);
  border-radius: 10px;
  overflow: hidden;
}
.av-pdf-label {
  display: flex; align-items: center; gap: .45rem;
  padding: .65rem 1rem;
  background: var(--surface2);
  border-bottom: 1.5px solid var(--border);
  font-size: .8rem; font-weight: 700; color: var(--text2);
}
.av-pdf-preview {
  display: flex; flex-direction: column; align-items: center;
  gap: .75rem; padding: 2rem 1rem;
  background: var(--surface);
  text-align: center;
}
.av-pdf-name { font-size: .84rem; color: var(--text2); font-weight: 600; margin: 0; }
.av-pdf-open-btn {
  display: inline-flex; align-items: center; gap: .4rem;
  padding: .5rem 1.2rem; border-radius: 8px;
  background: var(--accent); color: #fff; border: none;
  font-size: .82rem; font-weight: 700;
  text-decoration: none; cursor: pointer; transition: background .15s;
}
.av-pdf-open-btn:hover { background: var(--accent-dark); }
.av-files-block { margin-top: 1.2rem; }
.av-files-label { font-size: .78rem; font-weight: 700; color: var(--muted); margin-bottom: .5rem; }
.av-files-list { display: flex; flex-wrap: wrap; gap: .5rem; }
.av-file-link {
  display: inline-flex; align-items: center; gap: .35rem;
  padding: .35rem .8rem; border-radius: 6px;
  background: var(--surface2); border: 1.5px solid var(--border);
  font-size: .78rem; font-weight: 600; color: var(--accent);
  text-decoration: none; transition: background .15s;
}
.av-file-link:hover { background: var(--accent-light); }

/* ── ASSIGNMENT VIEW ── */
.assignment-view {
  height: 100%;
  min-height: 340px;
}

/* ── QUIZ-ONLY VIEW ── */
.quiz-only-view {
  display: flex; flex-direction: column; align-items: center;
  justify-content: center; gap: 1rem;
  padding: 3rem 2rem;
  background: var(--surface);
  min-height: 340px;
  text-align: center;
}
.qov-icon { font-size: 3.5rem; line-height: 1; }
.qov-title { font-size: 1.2rem; font-weight: 800; color: var(--text); margin: 0; }
.qov-desc  { font-size: .86rem; color: var(--muted); max-width: 480px; line-height: 1.6; margin: 0; }
.qov-quiz-card {
  display: flex; align-items: center; gap: 1.5rem;
  background: var(--purple-light); border: 1px solid rgba(124,58,237,.2);
  border-radius: 8px; padding: 1.25rem 1.5rem;
  width: 100%; max-width: 480px; text-align: left;
  flex-wrap: wrap;
}
.qov-qc-info { flex: 1; min-width: 0; }
.qov-qc-title { font-size: .92rem; font-weight: 700; color: var(--purple); margin-bottom: .3rem; }
.qov-qc-meta  { font-size: .76rem; color: var(--muted); margin-bottom: .3rem; }
.qov-best { font-size: .78rem; font-weight: 700; }
.qov-best.pass { color: var(--green); }
.qov-best.fail { color: var(--red); }
.qov-start-btn {
  display: inline-flex; align-items: center; gap: .4rem;
  padding: .6rem 1.3rem; border-radius: 4px;
  background: var(--accent); color: #fff; border: none;
  font-size: .86rem; font-weight: 700; cursor: pointer; font-family: inherit;
  transition: all .15s; flex-shrink: 0;
}
.qov-start-btn:hover:not(:disabled) { background: var(--accent-dark); transform: translateY(-1px); }
.qov-start-btn:disabled { opacity: .6; cursor: not-allowed; }
.qov-no-quiz { font-size: .84rem; color: var(--muted); }

/* ── CODING VIEW ── */
.coding-view {
  background: var(--surface);
  min-height: 340px;
  overflow-y: auto;
  max-height: calc(100vh - 150px);
}
.cv-header { padding: 1.5rem 2rem 1rem; border-bottom: 1px solid var(--border); background: var(--surface2); }
.cv-type-badge {
  display: inline-flex; align-items: center; gap: .4rem;
  font-size: .72rem; font-weight: 700;
  background: var(--blue-light); color: var(--blue);
  padding: .2rem .6rem; border-radius: 4px; margin-bottom: .65rem;
}
.cv-title { font-size: 1.2rem; font-weight: 800; color: var(--text); margin: 0 0 .4rem; }
.cv-desc  { font-size: .86rem; color: var(--muted); line-height: 1.6; margin: 0; }
.cv-problem { padding: 1.25rem 2rem; border-bottom: 1px solid var(--border); }
.cv-problem-label { font-size: .72rem; font-weight: 700; text-transform: uppercase; letter-spacing: .06em; color: var(--muted); margin-bottom: .6rem; }
.cv-problem-text { font-size: .86rem; line-height: 1.7; color: var(--text2); }
.cv-starter { padding: 1.25rem 2rem; }
.cv-starter-label { font-size: .72rem; font-weight: 700; text-transform: uppercase; letter-spacing: .06em; color: var(--muted); margin-bottom: .6rem; }
.cv-code {
  background: #1e293b; color: #e2e8f0;
  border-radius: 6px; padding: 1.1rem 1.25rem;
  font-size: .84rem; line-height: 1.65;
  overflow-x: auto; font-family: 'Fira Code', 'Consolas', monospace;
  white-space: pre;
}
/* ── SIDEBAR ATTACHMENTS ── */
.sld-attachments {
  padding: .65rem 1.1rem;
  border-bottom: 1px solid var(--border);
}
.sld-att-label {
  font-size: .67rem; font-weight: 700;
  text-transform: uppercase; letter-spacing: .06em;
  color: var(--muted); margin-bottom: .45rem;
}
.sld-att-item {
  display: flex; align-items: center; gap: .45rem;
  padding: .38rem .55rem; border-radius: 4px;
  border: 1px solid var(--border); background: var(--surface);
  text-decoration: none; color: var(--text2);
  font-size: .78rem; margin-bottom: .3rem;
  transition: all .15s;
}
.sld-att-item:hover { border-color: var(--accent); color: var(--accent); background: var(--accent-light); }
.sld-att-icon { font-size: .95rem; flex-shrink: 0; }
.sld-att-name { flex: 1; min-width: 0; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; font-weight: 500; }
.sld-att-ext  { flex-shrink: 0; color: var(--muted); }
</style>