<template>
  <div class="page">
    <div class="page-header">
      <h1>Giảng viên</h1>
      <p>Xin chào, <strong>{{ auth.user?.username }}</strong> — Quản lý khóa học và bài học của bạn</p>
    </div>

    <div class="admin-shell">

      <!-- ── SIDEBAR ── -->
      <div class="sidebar">
        <button v-for="t in tabs" :key="t.key"
                :class="['stab', { active: activeTab===t.key }]"
                @click="switchTab(t.key)">
          <span>{{ t.icon }}</span>
          <span class="stab-label">{{ t.label }}</span>
        </button>
      </div>

      <!-- ── PANEL ── -->
      <div class="panel">

        <!-- Panel header -->
        <div class="panel-hd">
          <template v-if="activeTab==='dashboard'">
            <span class="phd-title">📊 Tổng quan của tôi</span>
            <button @click="loadStats" class="btn btn-ghost btn-sm">↺ Làm mới</button>
          </template>

          <template v-else-if="activeTab==='courses'">
            <span class="phd-title">Khóa học của tôi</span>
            <button @click="openCourseModal()" class="btn btn-accent btn-sm">+ Thêm</button>
          </template>

          <template v-else-if="activeTab==='lessons'">
            <div>
              <span class="phd-title">Nội dung khóa học</span>
              <span class="phd-sub"> — {{ selectedCourse?.title || 'Chọn khóa học' }}</span>
            </div>
            <div class="hd-right">
              <select v-model="lessonCourseId" @change="onLessonCourseChange" class="sel">
                <option value="">-- Chọn khóa học --</option>
                <option v-for="c in courses" :key="c.id" :value="c.id">{{ c.title }}</option>
              </select>
              <template v-if="selectedCourse">
                <button @click="openSectionModal()" class="btn btn-ghost btn-sm">+ Chương</button>
                <button @click="openLessonModal()" class="btn btn-accent btn-sm">+ Bài học</button>
              </template>
            </div>
          </template>

          <template v-else-if="activeTab==='quiz'">
            <span class="phd-title">🧩 Quiz của tôi</span>
          </template>

          <template v-else-if="activeTab==='students'">
            <span class="phd-title">Học viên</span>
            <select v-model="studentCourseId" @change="onStudentCourseChange" class="sel sel-lg">
              <option value="">-- Chọn khóa học --</option>
              <option v-for="c in courses" :key="c.id" :value="c.id">{{ c.title }}</option>
            </select>
          </template>

          <template v-else-if="activeTab==='qa'">
            <span class="phd-title">💬 Hỏi đáp học viên</span>
            <div class="hd-right">
              <button :class="['ab','ab-filter',!qaFilter&&'ab-filter-active']"
                      @click="qaFilter=false;loadQA()">⏳ Chưa trả lời</button>
              <button :class="['ab','ab-filter',qaFilter&&'ab-filter-active']"
                      @click="qaFilter=true;loadQA()">✅ Đã giải quyết</button>
            </div>
          </template>

          <template v-else-if="activeTab==='revenue'">
            <span class="phd-title">💰 Doanh thu</span>
          </template>
        </div>

        <!-- Panel body -->
        <div class="panel-body">

          <!-- ════ DASHBOARD ════ -->
          <div v-show="activeTab==='dashboard'">
            <div v-if="loadingStats" class="center-state"><div class="spinner"></div><p>Đang tải...</p></div>
            <div v-else class="db-wrap">
              <!-- KPI cards -->
              <div class="kpi-row">
                <div class="kpi-card">
                  <div class="kpi-icon" style="background:#dbeafe">📚</div>
                  <div><div class="kpi-n">{{ stats.totalCourses ?? '—' }}</div><div class="kpi-l">Khóa học</div></div>
                </div>
                <div class="kpi-card">
                  <div class="kpi-icon" style="background:#d1fae5">✅</div>
                  <div><div class="kpi-n" style="color:var(--green)">{{ stats.activeCourses ?? '—' }}</div><div class="kpi-l">Đang active</div></div>
                </div>
                <div class="kpi-card">
                  <div class="kpi-icon" style="background:#ede9fe">👥</div>
                  <div><div class="kpi-n" style="color:var(--purple)">{{ stats.totalStudents ?? '—' }}</div><div class="kpi-l">Tổng học viên</div></div>
                </div>
                <div class="kpi-card">
                  <div class="kpi-icon" style="background:#fef9c3">📖</div>
                  <div><div class="kpi-n" style="color:#ca8a04">{{ stats.totalLessons ?? '—' }}</div><div class="kpi-l">Tổng bài học</div></div>
                </div>
              </div>
              <!-- Quick course table -->
              <div class="chart-card">
                <div class="chart-hd">📚 Danh sách khóa học</div>
                <div v-if="!courses.length" class="center-state" style="height:90px">
                  <p>Chưa có khóa học nào.</p>
                </div>
                <table v-else class="tbl">
                  <thead><tr><th>Tên khóa học</th><th>Trạng thái</th><th>Học viên</th><th>Bài học</th></tr></thead>
                  <tbody>
                  <tr v-for="c in courses" :key="c.id">
                    <td><div class="ct">{{ c.title }}</div></td>
                    <td><span :class="['badge', c.status==='ACTIVE'?'badge-green':c.status==='DRAFT'?'badge-yellow':'badge-gray']">{{ c.status }}</span></td>
                    <td><span class="badge badge-blue">{{ studentCounts[c.id] ?? '...' }}</span></td>
                    <td><span class="badge badge-purple">{{ lessonCounts[c.id] ?? '...' }}</span></td>
                  </tr>
                  </tbody>
                </table>
              </div>
            </div>
          </div>

          <!-- ════ COURSES ════ -->
          <div v-show="activeTab==='courses'" class="tab-inner">
            <div class="filter-bar">
              <div class="search-wrap">
                <svg class="search-ico" width="13" height="13" fill="none" stroke="currentColor" stroke-width="2" viewBox="0 0 24 24"><circle cx="11" cy="11" r="8"/><line x1="21" y1="21" x2="16.65" y2="16.65"/></svg>
                <input v-model="search" placeholder="Tìm khóa học..." class="filter-input"/>
              </div>
            </div>
            <div v-if="loadingCourses" class="center-state"><div class="spinner"></div></div>
            <div v-else-if="!filteredCourses.length" class="center-state">
              <div class="empty-ico">📭</div>
              <p>{{ courses.length ? 'Không tìm thấy kết quả' : 'Chưa có khóa học nào' }}</p>
            </div>
            <table v-else class="tbl">
              <thead><tr><th>ID</th><th>Tên khóa học</th><th>Giảng viên</th><th>TC</th><th>Bài học</th><th>Học viên</th><th>Trạng thái</th><th>Thao tác</th></tr></thead>
              <tbody>
              <tr v-for="c in filteredCourses" :key="c.id">
                <td class="id-col">#{{ c.id }}</td>
                <td>
                  <div class="ct">{{ c.title }}</div>
                  <div class="cs">{{ c.description?.slice(0,60) }}{{ c.description?.length>60?'...':'' }}</div>
                </td>
                <td>{{ c.instructor || '—' }}</td>
                <td><span class="badge badge-blue">{{ c.credits }}</span></td>
                <td>
                  <button class="ab" @click="goToLessons(c)">📖 {{ lessonCounts[c.id] ?? '...' }}</button>
                </td>
                <td>
                  <button class="ab" @click="goToStudents(c)">👥 {{ studentCounts[c.id] ?? '...' }}</button>
                </td>
                <td>
                  <span :class="['badge', c.status==='ACTIVE'?'badge-green':c.status==='DRAFT'?'badge-yellow':'badge-gray']">
                    {{ c.status }}
                  </span>
                </td>
                <td>
                  <div class="acts">
                    <button @click="openCourseModal(c)" class="ab">✏️ Sửa</button>
                    <button @click="deleteCourse(c)" class="ab ab-red">🗑️</button>
                  </div>
                </td>
              </tr>
              </tbody>
            </table>
          </div>

          <!-- ════ LESSONS ════ -->
          <div v-show="activeTab==='lessons'" class="tab-inner">
            <div v-if="!selectedCourse" class="center-state"><div class="empty-ico">📖</div><p>Chọn khóa học ở trên</p></div>
            <div v-else-if="loadingLessons" class="center-state"><div class="spinner"></div></div>
            <div v-else>
              <!-- Empty state -->
              <div v-if="!sections.length && !unsectionedLessons.length" class="center-state">
                <div class="empty-ico">📝</div>
                <p>Chưa có nội dung nào. Hãy thêm chương và bài học.</p>
                <div style="display:flex;gap:.5rem;margin-top:.5rem">
                  <button class="btn btn-ghost btn-sm" @click="openSectionModal()">+ Thêm chương</button>
                  <button class="btn btn-accent btn-sm" @click="openLessonModal()">+ Thêm bài học</button>
                </div>
              </div>

              <!-- Sections accordion -->
              <div v-else class="curriculum">

                <!-- Sections với lessons bên trong -->
                <div v-for="sec in sections" :key="sec.id" class="curr-section">
                  <div class="curr-section-hd">
                    <button class="curr-toggle" @click="toggleSection(sec.id)">
                      <svg :style="sectionOpen[sec.id] ? 'transform:rotate(90deg)' : ''" width="14" height="14" fill="none" stroke="currentColor" stroke-width="2.5" viewBox="0 0 24 24" style="transition:.2s"><polyline points="9 18 15 12 9 6"/></svg>
                    </button>
                    <div class="curr-section-info">
                      <span class="curr-section-title">{{ sec.title }}</span>
                      <span class="curr-section-meta">{{ lessonsInSection(sec.id).length }} bài học</span>
                    </div>
                    <div class="acts curr-section-acts">
                      <button @click="openLessonModal(null, sec.id)" class="ab ab-sm">+ Bài học</button>
                      <button @click="openSectionModal(sec)" class="ab ab-sm">✏️</button>
                      <button @click="deleteSection(sec)" class="ab ab-sm ab-red">🗑️</button>
                    </div>
                  </div>

                  <!-- Lessons in this section -->
                  <div v-show="sectionOpen[sec.id] !== false" class="curr-lessons">
                    <div v-if="!lessonsInSection(sec.id).length" class="curr-empty">
                      <span>Chưa có bài học — </span>
                      <button class="link-btn" @click="openLessonModal(null, sec.id)">thêm bài học vào chương này</button>
                    </div>
                    <div v-for="l in lessonsInSection(sec.id)" :key="l.id" class="curr-item">
                      <div class="curr-item-icon" :class="'type-'+l.lessonType.toLowerCase()">
                        <span>{{ lessonTypeIcon(l.lessonType) }}</span>
                      </div>
                      <div class="curr-item-body">
                        <span class="curr-item-title">{{ l.title }}</span>
                        <div class="curr-item-meta">
                          <span class="ltype-badge" :class="'ltype-'+l.lessonType.toLowerCase()">{{ lessonTypeLabel(l.lessonType) }}</span>
                          <span v-if="l.durationSeconds" class="curr-dur">{{ formatDuration(l.durationSeconds) }}</span>
                          <span v-if="l.timeLimitMinutes" class="curr-dur">⏱ {{ l.timeLimitMinutes }} phút</span>
                        </div>
                      </div>
                      <div class="acts">
                        <button @click="openLessonModal(l)" class="ab ab-sm">✏️</button>
                        <button @click="deleteLesson(l)" class="ab ab-sm ab-red">🗑️</button>
                      </div>
                    </div>
                  </div>
                </div>

                <!-- Unsectioned lessons -->
                <div v-if="unsectionedLessons.length" class="curr-section">
                  <div class="curr-section-hd">
                    <button class="curr-toggle" @click="toggleSection('none')">
                      <svg :style="sectionOpen['none'] ? 'transform:rotate(90deg)' : ''" width="14" height="14" fill="none" stroke="currentColor" stroke-width="2.5" viewBox="0 0 24 24" style="transition:.2s"><polyline points="9 18 15 12 9 6"/></svg>
                    </button>
                    <div class="curr-section-info">
                      <span class="curr-section-title" style="color:var(--muted);font-style:italic">Chưa có chương</span>
                      <span class="curr-section-meta">{{ unsectionedLessons.length }} bài học</span>
                    </div>
                  </div>
                  <div v-show="sectionOpen['none'] !== false" class="curr-lessons">
                    <div v-for="l in unsectionedLessons" :key="l.id" class="curr-item">
                      <div class="curr-item-icon" :class="'type-'+l.lessonType.toLowerCase()">
                        <span>{{ lessonTypeIcon(l.lessonType) }}</span>
                      </div>
                      <div class="curr-item-body">
                        <span class="curr-item-title">{{ l.title }}</span>
                        <div class="curr-item-meta">
                          <span class="ltype-badge" :class="'ltype-'+l.lessonType.toLowerCase()">{{ lessonTypeLabel(l.lessonType) }}</span>
                          <span v-if="l.durationSeconds" class="curr-dur">{{ formatDuration(l.durationSeconds) }}</span>
                        </div>
                      </div>
                      <div class="acts">
                        <button @click="openLessonModal(l)" class="ab ab-sm">✏️</button>
                        <button @click="deleteLesson(l)" class="ab ab-sm ab-red">🗑️</button>
                      </div>
                    </div>
                  </div>
                </div>

              </div>
            </div>
          </div>

          <!-- ════ QUIZ ════ -->
          <div v-show="activeTab==='quiz'" class="tab-inner">
            <div v-if="!showQuizEditor">
              <div class="quiz-tab-actions">
                <div class="filter-bar">
                  <div class="search-wrap">
                    <svg class="search-ico" width="13" height="13" fill="none" stroke="currentColor" stroke-width="2" viewBox="0 0 24 24"><circle cx="11" cy="11" r="8"/><line x1="21" y1="21" x2="16.65" y2="16.65"/></svg>
                    <input v-model="quizSearch" placeholder="Tìm quiz theo tên..." class="filter-input"/>
                  </div>
                  <select v-model="quizCourseFilter" @change="onQuizCourseFilter" class="sel">
                    <option value="">-- Tất cả khóa học --</option>
                    <option v-for="c in courses" :key="c.id" :value="c.id">{{ c.title }}</option>
                  </select>
                </div>
                <button @click="openQuizCreate" class="btn btn-accent btn-sm">+ Tạo Quiz mới</button>
              </div>
              <div v-if="loadingQuizzes" class="center-state"><div class="spinner"></div></div>
              <div v-else-if="!filteredQuizzes.length" class="center-state">
                <div class="empty-ico">🧩</div>
                <p>{{ quizList.length ? 'Không tìm thấy quiz phù hợp' : 'Chưa có quiz. Nhấn "Tạo Quiz mới"!' }}</p>
              </div>
              <table v-else class="tbl">
                <thead><tr><th>ID</th><th>Tiêu đề Quiz</th><th>Bài học</th><th>Khóa học</th><th>Câu hỏi</th><th>Trạng thái</th><th>Thao tác</th></tr></thead>
                <tbody>
                <tr v-for="q in filteredQuizzes" :key="q.id">
                  <td class="id-col">#{{ q.id }}</td>
                  <td><div class="ct">{{ q.title }}</div><div class="cs">{{ q.description }}</div></td>
                  <td>{{ q.lessonTitle||'—' }}</td>
                  <td>{{ q.courseTitle||'—' }}</td>
                  <td><span class="badge badge-blue">{{ q.questionCount }} câu</span></td>
                  <td><span :class="['badge', q.isActive?'badge-green':'badge-gray']">{{ q.isActive?'Hoạt động':'Ẩn' }}</span></td>
                  <td><div class="acts">
                    <button @click="openQuizEdit(q)" class="ab">✏️ Sửa</button>
                    <button @click="delQuiz(q.id)" class="ab ab-red">🗑️</button>
                  </div></td>
                </tr>
                </tbody>
              </table>
            </div>
            <!-- Quiz Editor -->
            <div v-else>
              <div class="quiz-editor-topbar">
                <button @click="showQuizEditor=false" class="btn btn-ghost btn-sm">← Quay lại danh sách</button>
                <span class="phd-sub">{{ editingQuiz ? '✏️ Chỉnh sửa quiz' : '➕ Tạo quiz mới' }}</span>
              </div>
              <QuizEditor :existingQuiz="editingQuiz" @saved="onQuizSaved" @cancel="showQuizEditor=false"/>
            </div>
          </div>

          <!-- ════ STUDENTS ════ -->
          <div v-show="activeTab==='students'" class="tab-inner">
            <div v-if="!studentCourseId" class="center-state"><div class="empty-ico">👥</div><p>Chọn khóa học để xem học viên</p></div>
            <div v-else-if="loadingStudents" class="center-state"><div class="spinner"></div></div>
            <div v-else-if="!students.length" class="center-state"><div class="empty-ico">👤</div><p>Chưa có học viên đăng ký</p></div>
            <template v-else>
              <div class="mini-stats">
                <div class="ms-it"><span class="ms-n">{{ students.length }}</span><span class="ms-l">Tổng học viên</span></div>
              </div>
              <table class="tbl">
                <thead><tr><th>#</th><th>Học viên</th><th>Email</th><th>Ngày đăng ký</th></tr></thead>
                <tbody>
                <tr v-for="(s, idx) in students" :key="s.id">
                  <td class="id-col">{{ idx+1 }}</td>
                  <td>
                    <div class="ucell">
                      <div class="uav">{{ s.username?.slice(0,1).toUpperCase() }}</div>
                      <div class="uname">{{ s.username }}</div>
                    </div>
                  </td>
                  <td class="muted-col">{{ s.email }}</td>
                  <td class="muted-col">{{ s.enrolledAt ? new Date(s.enrolledAt).toLocaleDateString('vi-VN') : '—' }}</td>
                </tr>
                </tbody>
              </table>
            </template>
          </div>


          <!-- ════ Q&A INBOX ════ -->
          <div v-show="activeTab==='qa'" class="tab-inner">
            <div v-if="loadingQA" class="center-state"><div class="spinner"></div></div>
            <div v-else-if="!qaList.length" class="center-state">
              <div class="empty-ico">💬</div>
              <p>{{ qaFilter ? 'Không có câu hỏi đã giải quyết' : 'Tất cả câu hỏi đã được xử lý 🎉' }}</p>
            </div>
            <div v-else class="qa-inbox">
              <div v-for="q in qaList" :key="q.id" class="qi-card" :class="{resolved:q.resolved}">
                <div class="qi-head">
                  <div class="uav" style="width:28px;height:28px;font-size:.7rem;flex-shrink:0">
                    {{ (q.author||'?')[0].toUpperCase() }}
                  </div>
                  <div class="qi-meta">
                    <span class="uname">{{ q.author }}</span>
                    <span class="qi-ctx">📖 {{ q.lessonTitle }} &nbsp;·&nbsp; 📚 {{ q.courseTitle }}</span>
                    <span class="uid">{{ new Date(q.createdAt).toLocaleString('vi-VN') }}</span>
                  </div>
                  <div class="acts" style="margin-left:auto;flex-shrink:0">
                    <span v-if="q.resolved" class="badge badge-green" style="font-size:.65rem">✅ Xử lý</span>
                    <button @click="toggleQAResolve(q)" class="ab" style="font-size:.71rem"
                            :title="q.resolved?'Bỏ giải quyết':'Đánh dấu đã xử lý'">
                      {{ q.resolved ? '↩' : '✓' }}
                    </button>
                    <button @click="delQA(q.id)" class="ab ab-red" style="font-size:.71rem">🗑</button>
                  </div>
                </div>
                <p class="qi-body">{{ q.content }}</p>

                <div v-if="q.replies?.length" class="qi-replies">
                  <div v-for="r in q.replies" :key="r.id" class="qi-reply" :class="{official:r.official}">
                    <div class="uav" style="width:22px;height:22px;font-size:.62rem;flex-shrink:0;background:linear-gradient(135deg,#059669,#10b981)">
                      {{ (r.author||'?')[0].toUpperCase() }}
                    </div>
                    <div class="qi-rb">
                      <div style="display:flex;align-items:center;gap:.35rem;margin-bottom:.15rem;flex-wrap:wrap">
                        <span class="uname" style="font-size:.78rem">{{ r.author }}</span>
                        <span v-if="r.official" class="badge badge-blue" style="font-size:.62rem">
                          {{ r.role==='ADMIN'?'🛡 Admin':'👨‍🏫 GV' }}
                        </span>
                      </div>
                      <p class="qi-rtext">{{ r.content }}</p>
                    </div>
                  </div>
                </div>

                <div style="margin-top:.5rem">
                  <textarea v-if="qaReplyOpen[q.id]" v-model="qaReplyText[q.id]"
                            class="qi-textarea" rows="2"
                            placeholder="Viết câu trả lời của bạn..."
                            :ref="el => el && el.focus()"></textarea>
                  <div style="display:flex;gap:.4rem;margin-top:.35rem">
                    <button v-if="!qaReplyOpen[q.id]"
                            @click="qaReplyOpen[q.id]=true;qaReplyText[q.id]=''"
                            class="btn btn-accent btn-sm">✏️ Trả lời</button>
                    <template v-else>
                      <button class="btn btn-ghost btn-sm" @click="qaReplyOpen[q.id]=false">Hủy</button>
                      <button class="btn btn-accent btn-sm" @click="submitQAReply(q)"
                              :disabled="!qaReplyText[q.id]?.trim()||qaReplying[q.id]">
                        {{ qaReplying[q.id]?'…':'Gửi trả lời' }}
                      </button>
                    </template>
                  </div>
                </div>
              </div>
            </div>
          </div>

          <!-- ════ REVENUE ════ -->
          <div v-show="activeTab==='revenue'" class="tab-inner">
            <div v-if="loadingRevenue" class="center-state"><div class="spinner"></div><p>Đang tải...</p></div>
            <div v-else>
              <!-- 3 KPI -->
              <div class="kpi-row" style="margin-bottom:1.2rem">
                <div class="kpi-card">
                  <div class="kpi-icon" style="background:#d1fae5">💵</div>
                  <div>
                    <div class="kpi-n" style="color:var(--green)">{{ fmtPrice(revenue.totalRevenue) }}</div>
                    <div class="kpi-l">Tổng doanh thu</div>
                  </div>
                </div>
                <div class="kpi-card">
                  <div class="kpi-icon" style="background:#dbeafe">🛒</div>
                  <div>
                    <div class="kpi-n">{{ revenue.totalSales }}</div>
                    <div class="kpi-l">Lượt mua</div>
                  </div>
                </div>
                <div class="kpi-card">
                  <div class="kpi-icon" style="background:#ede9fe">📈</div>
                  <div>
                    <div class="kpi-n" style="color:var(--purple)">{{ fmtPrice(avgRevenue) }}</div>
                    <div class="kpi-l">Trung bình/đơn</div>
                  </div>
                </div>
              </div>

              <!-- Bar chart 12 tháng -->
              <div class="chart-card" style="margin-bottom:1rem">
                <div class="chart-hd">📅 Doanh thu 12 tháng gần nhất</div>
                <div v-if="!revenue.byMonth?.length" class="center-state" style="height:80px">
                  <p>Chưa có dữ liệu</p>
                </div>
                <div v-else style="overflow-x:auto">
                  <div class="rv-bars">
                    <div v-for="m in revenue.byMonth" :key="m.month" class="rv-bar-col">
                      <div class="rv-bar-wrap">
                        <div class="rv-bar-fill"
                             :style="{ height: (m.revenue / maxMonthRevenue * 100) + '%' }"
                             :title="fmtPrice(m.revenue)">
                        </div>
                      </div>
                      <div class="rv-bar-label">{{ m.month }}</div>
                    </div>
                  </div>
                </div>
              </div>

              <!-- Bảng chi tiết theo khóa học -->
              <div class="chart-card">
                <div class="chart-hd">📚 Doanh thu theo khóa học</div>
                <table class="tbl">
                  <thead>
                  <tr><th>Khóa học</th><th>Lượt mua</th><th>Doanh thu</th></tr>
                  </thead>
                  <tbody>
                  <tr v-for="c in revenue.byCourse" :key="c.courseId">
                    <td><div class="ct">{{ c.title }}</div></td>
                    <td><span class="badge badge-blue">{{ c.sales }}</span></td>
                    <td style="color:var(--green);font-weight:500">{{ fmtPrice(c.revenue) }}</td>
                  </tr>
                  <tr v-if="!revenue.byCourse?.length">
                    <td colspan="3" style="text-align:center;color:var(--muted);padding:1.5rem">
                      Chưa có doanh thu
                    </td>
                  </tr>
                  </tbody>
                </table>
              </div>
            </div>
          </div>

        </div><!-- /panel-body -->
      </div><!-- /panel -->
    </div><!-- /admin-shell -->

    <!-- ── MODAL KHÓA HỌC ── -->
    <div v-if="showCourseModal" class="modal-overlay" @click.self="showCourseModal=false">
      <div class="modal">
        <h2>{{ editingCourse ? '✏️ Sửa khóa học' : '➕ Tạo khóa học mới' }}</h2>
        <div class="form-group"><label>Tên khóa học *</label><input v-model="courseForm.title" placeholder="VD: Lập trình Java cơ bản"/></div>
        <div class="form-group"><label>Mô tả</label><textarea v-model="courseForm.description" rows="3" placeholder="Mô tả ngắn..."></textarea></div>
        <div class="f2">
          <div class="form-group"><label>Tên giảng viên</label><input v-model="courseForm.instructor" :placeholder="auth.user?.username"/></div>
          <div class="form-group"><label>Số tín chỉ *</label><input v-model.number="courseForm.credits" type="number" min="1" max="10"/></div>
        </div>
        <div class="form-group">
          <label>Trạng thái</label>
          <select v-model="courseForm.status">
            <option value="DRAFT">📝 Draft</option>
            <option value="ACTIVE">✅ Active</option>
            <option value="INACTIVE">⏸ Inactive</option>
          </select>
        </div>
        <!-- Giá khóa học -->
        <div class="form-group">
          <label style="display:flex;align-items:center;gap:.6rem;cursor:pointer;font-weight:600">
            <input type="checkbox" v-model="courseForm.isFree"
                   style="width:15px;height:15px;cursor:pointer;accent-color:var(--accent)"/>
            Khóa học miễn phí
          </label>
        </div>
        <div v-if="!courseForm.isFree" class="form-group">
          <label>Học phí (VNĐ) *</label>
          <input v-model.number="courseForm.price" type="number" min="1000" step="1000"
                 placeholder="VD: 299000"/>
          <div class="field-hint">Nhập số nguyên, đơn vị VNĐ. VD: 299000 = 299.000 đ</div>
        </div>

        <!-- Thumbnail — chỉ hiện khi đang sửa khoá đã tồn tại -->
        <div v-if="editingCourse" class="form-group">
          <label>Ảnh thumbnail</label>
          <div class="thumb-upload-wrap">
            <div class="thumb-preview">
              <img v-if="thumbPreview || editingCourse.thumbnail"
                   :src="thumbPreview || editingCourse.thumbnail"
                   class="thumb-img" alt="thumbnail"/>
              <div v-else class="thumb-placeholder">
                <svg width="28" height="28" fill="none" stroke="var(--muted)" stroke-width="1.5" viewBox="0 0 24 24">
                  <rect x="3" y="3" width="18" height="18" rx="3"/>
                  <circle cx="8.5" cy="8.5" r="1.5"/><polyline points="21 15 16 10 5 21"/>
                </svg>
                <span>Chưa có ảnh</span>
              </div>
            </div>
            <div class="thumb-actions">
              <label class="btn btn-ghost btn-sm thumb-pick-btn">
                <svg width="13" height="13" fill="none" stroke="currentColor" stroke-width="2" viewBox="0 0 24 24"><path d="M21 15v4a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-4"/><polyline points="17 8 12 3 7 8"/><line x1="12" y1="3" x2="12" y2="15"/></svg>
                Chọn ảnh
                <input type="file" accept="image/jpeg,image/png,image/webp" style="display:none"
                       @change="onThumbChange"/>
              </label>
              <button v-if="thumbFile" class="btn btn-accent btn-sm"
                      :disabled="thumbUploading"
                      @click="uploadThumb">
                {{ thumbUploading ? 'Đang tải...' : 'Lưu ảnh' }}
              </button>
              <span v-if="thumbMsg" :class="['thumb-msg', thumbMsgType]">{{ thumbMsg }}</span>
            </div>
            <div class="field-hint">JPG, PNG, WebP · Tối đa 5MB · Khuyến nghị 16:9</div>
          </div>
        </div>
        <div v-else class="field-hint" style="margin-bottom:.8rem">
          💡 Tạo khóa học xong, bạn có thể thêm ảnh thumbnail khi sửa
        </div>

        <div v-if="modalError" class="msg-error">⚠️ {{ modalError }}</div>
        <div class="modal-actions">
          <button class="btn btn-ghost" @click="showCourseModal=false">Hủy</button>
          <button class="btn btn-accent" @click="saveCourse" :disabled="saving">{{ saving ? '...' : (editingCourse ? 'Lưu thay đổi' : 'Tạo khóa học') }}</button>
        </div>
      </div>
    </div>

    <!-- ── MODAL CHƯƠNG ── -->
    <div v-if="showSectionModal" class="modal-overlay" @click.self="showSectionModal=false">
      <div class="modal modal-sm">
        <h2>{{ editingSection ? '✏️ Sửa chương' : '➕ Thêm chương mới' }}</h2>
        <div class="form-group"><label>Tên chương *</label><input v-model="sectionForm.title" placeholder="VD: Chương 1: Giới thiệu"/></div>
        <div class="form-group"><label>Thứ tự</label><input v-model.number="sectionForm.orderNum" type="number" min="1"/></div>
        <div v-if="modalError" class="msg-error">⚠️ {{ modalError }}</div>
        <div class="modal-actions">
          <button class="btn btn-ghost" @click="showSectionModal=false">Hủy</button>
          <button class="btn btn-accent" @click="saveSection" :disabled="saving">{{ saving ? '...' : (editingSection ? 'Lưu' : 'Thêm chương') }}</button>
        </div>
      </div>
    </div>

    <!-- ── MODAL BÀI HỌC ── -->
    <div v-if="showLessonModal" class="modal-overlay" @click.self="showLessonModal=false">
      <div class="modal modal-lg">
        <h2>{{ editingLesson ? '✏️ Sửa bài học' : '➕ Thêm bài học mới' }}</h2>

        <!-- Row 1: title + order -->
        <div class="f2">
          <div class="form-group" style="flex:2">
            <label>Tiêu đề bài học *</label>
            <input v-model="lessonForm.title" placeholder="VD: Bài 1: Giới thiệu Java"/>
          </div>
          <div class="form-group">
            <label>Thứ tự</label>
            <input v-model.number="lessonForm.orderNum" type="number" min="1"/>
          </div>
        </div>

        <!-- Row 2: type + section -->
        <div class="f2">
          <div class="form-group">
            <label>Loại bài học *</label>
            <select v-model="lessonForm.lessonType" class="sel" style="width:100%">
              <option value="VIDEO">🎬 Video</option>
              <option value="ARTICLE">📄 Article</option>
              <option value="QUIZ">🧩 Quiz</option>
              <option value="ASSIGNMENT">📝 Assignment</option>
              <option value="CODING_EXERCISE">💻 Coding Exercise</option>
            </select>
          </div>
          <div class="form-group">
            <label>Thuộc chương</label>
            <select v-model="lessonForm.sectionId" class="sel" style="width:100%">
              <option :value="null">— Không thuộc chương nào —</option>
              <option v-for="s in sections" :key="s.id" :value="s.id">{{ s.title }}</option>
            </select>
          </div>
        </div>

        <!-- VIDEO fields -->
        <template v-if="lessonForm.lessonType === 'VIDEO'">
          <div class="form-group">
            <label>Upload / URL video</label>
            <VideoUploader v-model="lessonForm.videoUrl" :lessonId="editingLesson?.id ?? null"/>
            <div v-if="!editingLesson?.id" class="field-hint">💡 Lưu bài học trước rồi mở lại để upload file.</div>
          </div>
          <div class="f2">
            <div class="form-group">
              <label>Video URL</label>
              <input v-model="lessonForm.videoUrl" placeholder="https://..."/>
            </div>
            <div class="form-group">
              <label>Thời lượng (giây)</label>
              <input v-model.number="lessonForm.durationSeconds" type="number" min="0" placeholder="360"/>
            </div>
          </div>
          <div class="form-group">
            <label>Mô tả / tài liệu đi kèm</label>
            <textarea v-model="lessonForm.content" rows="3" placeholder="Tóm tắt nội dung video, tài liệu..."></textarea>
          </div>
        </template>

        <!-- ARTICLE fields -->
        <template v-else-if="lessonForm.lessonType === 'ARTICLE'">
          <div class="form-group">
            <label>Nội dung bài viết *</label>
            <textarea v-model="lessonForm.content" rows="8" placeholder="Viết nội dung bài học dạng bài viết (Markdown hỗ trợ)..."></textarea>
          </div>
        </template>

        <!-- QUIZ: chỉ cần tên, quiz editor riêng -->
        <template v-else-if="lessonForm.lessonType === 'QUIZ'">
          <div class="type-info-box">
            <span>🧩</span>
            <div>
              <strong>Bài quiz</strong>
              <p>Sau khi tạo bài học, vào tab <strong>Quiz</strong> để thêm câu hỏi cho bài này.</p>
            </div>
          </div>
          <div class="form-group">
            <label>Mô tả (tùy chọn)</label>
            <textarea v-model="lessonForm.content" rows="3" placeholder="Mô tả ngắn về bài quiz..."></textarea>
          </div>
        </template>

        <!-- ASSIGNMENT fields -->
        <template v-else-if="lessonForm.lessonType === 'ASSIGNMENT'">
          <div class="f2">
            <div class="form-group">
              <label>Thời gian làm bài (phút)</label>
              <input v-model.number="lessonForm.timeLimitMinutes" type="number" min="1" placeholder="60"/>
            </div>
            <div class="form-group" style="flex:2">
              <label>Mô tả ngắn</label>
              <input v-model="lessonForm.content" placeholder="VD: Practice calculating future value."/>
            </div>
          </div>
          <div class="form-group">
            <label>Đề bài / Yêu cầu *</label>
            <textarea v-model="lessonForm.assignmentContent" rows="8"
                      placeholder="Viết đề bài, yêu cầu bài tập, ví dụ mẫu... (Markdown hỗ trợ)"></textarea>
          </div>
        </template>

        <!-- CODING_EXERCISE fields -->
        <template v-else-if="lessonForm.lessonType === 'CODING_EXERCISE'">
          <div class="f2">
            <div class="form-group">
              <label>Ngôn ngữ lập trình</label>
              <select v-model="lessonForm.codingLanguage" class="sel" style="width:100%">
                <option value="java">Java</option>
                <option value="python">Python</option>
                <option value="javascript">JavaScript</option>
                <option value="cpp">C++</option>
                <option value="csharp">C#</option>
                <option value="sql">SQL</option>
              </select>
            </div>
            <div class="form-group">
              <label>Thời gian làm bài (phút)</label>
              <input v-model.number="lessonForm.timeLimitMinutes" type="number" min="1" placeholder="30"/>
            </div>
          </div>
          <div class="form-group">
            <label>Đề bài / Yêu cầu *</label>
            <textarea v-model="lessonForm.assignmentContent" rows="5"
                      placeholder="Mô tả bài toán, input/output..."></textarea>
          </div>
          <div class="form-group">
            <label>Starter code</label>
            <textarea v-model="lessonForm.starterCode" rows="6"
                      class="code-area" placeholder="// Viết code khởi đầu cho học viên..."></textarea>
          </div>
        </template>

        <!-- ── FILE ATTACHMENTS (tất cả loại bài học) ── -->
        <div class="form-group attach-section">
          <label>
            📎 Tài liệu đính kèm
            <span class="field-hint" style="font-weight:400;text-transform:none;letter-spacing:0"> — PDF, slide, file Excel...</span>
          </label>

          <!-- Upload button -->
          <label class="attach-upload-btn" :class="{ loading: uploadingFile }">
            <input type="file"
                   accept=".pdf,.doc,.docx,.xls,.xlsx,.ppt,.pptx,.txt,.zip,.mp4,.mov,.webm"
                   style="display:none"
                   :disabled="uploadingFile"
                   @change="uploadAttachment"/>
            <template v-if="uploadingFile">
              <div class="attach-spin"></div>
              Đang upload...
            </template>
            <template v-else>
              <svg width="13" height="13" fill="none" stroke="currentColor" stroke-width="2.5" viewBox="0 0 24 24">
                <path d="M21 15v4a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-4"/>
                <polyline points="17 8 12 3 7 8"/><line x1="12" y1="3" x2="12" y2="15"/>
              </svg>
              Chọn file để upload
            </template>
          </label>

          <div v-if="fileUploadError" class="attach-error">⚠️ {{ fileUploadError }}</div>

          <!-- Attachment list -->
          <div v-if="lessonForm.attachments.length" class="attach-list">
            <div v-for="(att, i) in lessonForm.attachments" :key="i" class="attach-item">
              <span class="attach-icon">{{ attachmentIcon(att.type) }}</span>
              <a :href="att.url" target="_blank" class="attach-name" :title="att.url">{{ att.name }}</a>
              <span class="attach-type-badge">{{ att.type.toUpperCase() }}</span>
              <button class="attach-del" @click="removeAttachment(i)" title="Xóa">
                <svg width="12" height="12" fill="none" stroke="currentColor" stroke-width="2.5" viewBox="0 0 24 24"><line x1="18" y1="6" x2="6" y2="18"/><line x1="6" y1="6" x2="18" y2="18"/></svg>
              </button>
            </div>
          </div>
          <div v-else class="attach-empty">Chưa có tài liệu đính kèm</div>
        </div>

        <div v-if="modalError" class="msg-error">⚠️ {{ modalError }}</div>
        <div class="modal-actions">
          <button class="btn btn-ghost" @click="showLessonModal=false">Hủy</button>
          <button class="btn btn-accent" @click="saveLesson" :disabled="saving">
            {{ saving ? 'Đang lưu...' : (editingLesson ? 'Lưu thay đổi' : 'Thêm bài học') }}
          </button>
        </div>
      </div>
    </div>

    <div v-if="toast.show" :class="['toast', toast.type]">{{ toast.text }}</div>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted, watch } from 'vue'
import api from '../services/api'
import { useAuthStore } from '../stores/auth'
import VideoUploader from '../components/VideoUploader.vue'
import QuizEditor from '../components/QuizEditor.vue'

const auth = useAuthStore()

// ── Tabs ──
const activeTab = ref('dashboard')
const tabs = [
  { key: 'dashboard', icon: '📊', label: 'Dashboard' },
  { key: 'courses',   icon: '📚', label: 'Khóa học'  },
  { key: 'lessons',   icon: '📖', label: 'Bài học'   },
  { key: 'quiz',      icon: '❓', label: 'Quiz'      },
  { key: 'students',  icon: '👥', label: 'Học viên'  },
  { key: 'qa',        icon: '💬', label: 'Hỏi đáp'   },
  { key: 'revenue',   icon: '💰', label: 'Doanh thu' },
]

// ── State ──
const revenue        = ref({ totalRevenue: 0, totalSales: 0, byMonth: [], byCourse: [] })
const loadingRevenue = ref(false)
const courses        = ref([])
const lessons        = ref([])
const students       = ref([])
const selectedCourse = ref(null)
const search         = ref('')
const lessonCourseId  = ref('')
const studentCourseId = ref('')

const showQuizEditor  = ref(false)
// ── Q&A ──
const qaList      = ref([])
const loadingQA   = ref(false)
const qaFilter    = ref(false)
const qaReplyOpen = {}
const qaReplyText = {}
const qaReplying  = {}
const editingQuiz     = ref(null)
const quizList        = ref([])
const loadingQuizzes  = ref(false)
const quizSearch      = ref('')
const quizCourseFilter = ref('')

const loadingStats    = ref(false)
const loadingCourses  = ref(true)
const loadingLessons  = ref(false)
const loadingStudents = ref(false)

const stats         = reactive({})
const studentCounts = reactive({})
const lessonCounts  = reactive({})

const showCourseModal  = ref(false)
const thumbFile        = ref(null)
const thumbPreview     = ref(null)
const thumbUploading   = ref(false)
const thumbMsg         = ref('')
const thumbMsgType     = ref('')
const showLessonModal  = ref(false)
const showSectionModal = ref(false)
const editingCourse    = ref(null)
const editingLesson    = ref(null)
const editingSection   = ref(null)
const saving           = ref(false)
const modalError       = ref('')
const toast            = reactive({ show: false, text: '', type: 'success' })

// Section state
const sections       = ref([])
const sectionOpen    = reactive({})  // sectionId -> bool (expanded)

const courseForm  = reactive({ title: '', description: '', instructor: '', credits: 3, status: 'DRAFT', price: 0, isFree: true })
const sectionForm = reactive({ title: '', orderNum: 1 })
const lessonForm  = reactive({
  title: '', content: '', videoUrl: '', orderNum: 1,
  lessonType: 'VIDEO', sectionId: null,
  durationSeconds: null, timeLimitMinutes: null,
  assignmentContent: '', codingLanguage: 'java', starterCode: '',
  attachments: []   // [{ name, url, type }]
})

// ── PDF / File Attachment state ──────────────────────────────────────────
const uploadingFile    = ref(false)
const fileUploadError  = ref('')

async function uploadAttachment(event) {
  const file = event.target.files?.[0]
  if (!file) return
  const maxMB = 50
  if (file.size > maxMB * 1024 * 1024) {
    fileUploadError.value = `File tối đa ${maxMB}MB!`; return
  }
  uploadingFile.value = true; fileUploadError.value = ''
  try {
    const fd = new FormData()
    fd.append('file', file)
    const isVideo = file.type.startsWith('video/')
    let endpoint, urlKey
    if (isVideo && editingLesson.value?.id) {
      endpoint = `/upload/video?lessonId=${editingLesson.value.id}`
      urlKey = 'videoUrl'
    } else {
      endpoint = '/upload/document'
      urlKey = 'url'
    }
    const r = await api.post(endpoint, fd, { headers: { 'Content-Type': 'multipart/form-data' } })
    const url = r.data[urlKey] || r.data.url || r.data.documentUrl || r.data.videoUrl || ''
    const fileType = file.type === 'application/pdf' ? 'pdf'
        : isVideo ? 'video'
            : file.name.match(/\.(doc|docx)$/i) ? 'doc'
                : file.name.match(/\.(xls|xlsx)$/i) ? 'excel'
                    : file.name.match(/\.(ppt|pptx)$/i) ? 'slide'
                        : 'file'
    lessonForm.attachments.push({
      name: file.name,
      url,
      type: fileType
    })
    event.target.value = ''
  } catch (e) {
    fileUploadError.value = e.response?.data?.error || 'Upload thất bại!'
  } finally { uploadingFile.value = false }
}

function removeAttachment(idx) {
  lessonForm.attachments.splice(idx, 1)
}

function attachmentIcon(type) {
  const icons = { pdf: '📄', video: '🎬', doc: '📝', excel: '📊', slide: '📑', file: '📎' }
  return icons[type] || '📎'
}

// ── Computed ──
const filteredCourses = computed(() =>
    courses.value.filter(c => !search.value || c.title.toLowerCase().includes(search.value.toLowerCase()))
)

const filteredQuizzes = computed(() => {
  const q = quizSearch.value.toLowerCase()
  return quizList.value.filter(quiz =>
      (!q || (quiz.title||'').toLowerCase().includes(q)) &&
      (!quizCourseFilter.value || quiz.courseId == quizCourseFilter.value)
  )
})

// ── Curriculum helpers ──
function lessonsInSection(sectionId) {
  return lessons.value.filter(l => l.sectionId === sectionId)
}
const unsectionedLessons = computed(() =>
    lessons.value.filter(l => !l.sectionId)
)

function lessonTypeIcon(type) {
  const icons = { VIDEO: '🎬', ARTICLE: '📄', QUIZ: '🧩', ASSIGNMENT: '📝', CODING_EXERCISE: '💻' }
  return icons[type] || '📖'
}
function lessonTypeLabel(type) {
  const labels = { VIDEO: 'Video', ARTICLE: 'Bài viết', QUIZ: 'Quiz', ASSIGNMENT: 'Bài tập', CODING_EXERCISE: 'Lập trình' }
  return labels[type] || type
}
function formatDuration(seconds) {
  if (!seconds) return ''
  const m = Math.floor(seconds / 60), s = seconds % 60
  return m > 0 ? `${m}:${String(s).padStart(2,'0')}` : `${s}s`
}

// ── Navigation helpers ──
async function loadQA() {
  loadingQA.value = true
  try {
    const r = await api.get(`/instructor/questions/inbox?resolved=${qaFilter.value}`)
    qaList.value = Array.isArray(r.data) ? r.data : []
  } catch { showToast('Lỗi tải câu hỏi!','error') }
  finally { loadingQA.value = false }
}
async function toggleQAResolve(q) {
  try {
    const r = await api.patch(`/questions/${q.id}/resolve`)
    q.resolved = r.data.resolved
    if (!qaFilter.value && q.resolved)
      setTimeout(() => { qaList.value = qaList.value.filter(x => x.id !== q.id) }, 700)
  } catch { showToast('Lỗi!','error') }
}
async function delQA(qId) {
  if (!confirm('Xóa câu hỏi này?')) return
  try {
    await api.delete(`/questions/${qId}`)
    qaList.value = qaList.value.filter(q => q.id !== qId)
    showToast('Đã xóa')
  } catch(e) { showToast(e.response?.data?.error||'Lỗi!','error') }
}
async function submitQAReply(q) {
  const content = (qaReplyText[q.id]||'').trim()
  if (!content) return
  qaReplying[q.id] = true
  try {
    const r = await api.post(`/questions/${q.id}/replies`, { content })
    if (!q.replies) q.replies = []
    q.replies.push(r.data)
    if (r.data.official) q.resolved = true
    qaReplyOpen[q.id] = false; qaReplyText[q.id] = ''
    showToast('Đã gửi câu trả lời!')
    if (!qaFilter.value && q.resolved)
      setTimeout(() => { qaList.value = qaList.value.filter(x => x.id !== q.id) }, 800)
  } catch(e) { showToast(e.response?.data?.error||'Lỗi!','error') }
  finally { qaReplying[q.id] = false }
}

function switchTab(key) {
  activeTab.value = key
  if (key === 'qa') loadQA()
  if (key === 'quiz') { showQuizEditor.value = false; loadQuizzes() }
}

function goToLessons(course) {
  selectedCourse.value = course
  lessonCourseId.value  = course.id
  sections.value = []
  activeTab.value = 'lessons'
  loadLessons()
}

function goToStudents(course) {
  studentCourseId.value = course.id
  activeTab.value = 'students'
  loadStudentsForCourse(course.id)
}

function onLessonCourseChange() {
  const c = courses.value.find(c => c.id == lessonCourseId.value)
  selectedCourse.value = c || null
  if (c) loadLessons()
  else { lessons.value = []; sections.value = [] }
}

function onStudentCourseChange() {
  if (studentCourseId.value) loadStudentsForCourse(studentCourseId.value)
  else students.value = []
}

// ── Load ──
async function loadRevenue() {
  loadingRevenue.value = true
  try {
    const r = await api.get('/instructor/revenue')
    revenue.value = r.data
  } catch (e) { console.error(e) }
  finally { loadingRevenue.value = false }
}

async function loadStats() {
  loadingStats.value = true
  try { const r = await api.get('/instructor/dashboard'); Object.assign(stats, r.data) }
  catch {} finally { loadingStats.value = false }
}

async function loadCourses() {
  loadingCourses.value = true
  try {
    const r = await api.get('/instructor/courses')
    courses.value = r.data
    for (const c of r.data) {
      loadStudentCount(c.id)
      loadLessonCount(c.id)
    }
  } catch {} finally { loadingCourses.value = false }
}

async function loadStudentCount(courseId) {
  try { const r = await api.get(`/instructor/courses/${courseId}/students`); studentCounts[courseId] = r.data.total }
  catch { studentCounts[courseId] = 0 }
}

async function loadLessonCount(courseId) {
  try { const r = await api.get(`/instructor/courses/${courseId}/lessons`); lessonCounts[courseId] = r.data.length }
  catch { lessonCounts[courseId] = 0 }
}

async function loadLessons() {
  if (!selectedCourse.value) return
  loadingLessons.value = true
  try {
    const [lr, sr] = await Promise.all([
      api.get(`/instructor/courses/${selectedCourse.value.id}/lessons`),
      api.get(`/instructor/courses/${selectedCourse.value.id}/sections`)
    ])
    lessons.value = lr.data.sort((a, b) => a.orderNum - b.orderNum)
    sections.value = sr.data.sort((a, b) => a.orderNum - b.orderNum)
    // default expand all sections
    for (const s of sections.value) {
      if (sectionOpen[s.id] === undefined) sectionOpen[s.id] = true
    }
    if (sectionOpen['none'] === undefined) sectionOpen['none'] = true
  } catch { lessons.value = []; sections.value = [] }
  finally { loadingLessons.value = false }
}

async function loadStudentsForCourse(courseId) {
  loadingStudents.value = true
  try {
    const r = await api.get(`/instructor/courses/${courseId}/students`)
    students.value = r.data.students
  } catch { students.value = [] } finally { loadingStudents.value = false }
}

// ── Course CRUD ──
function openCourseModal(course = null) {
  editingCourse.value = course
  modalError.value = ''
  thumbFile.value = null
  thumbPreview.value = null
  thumbMsg.value = ''
  if (course) {
    Object.assign(courseForm, { title: course.title, description: course.description || '', instructor: course.instructor || '', credits: course.credits || 3, status: course.status || 'DRAFT' , price: course.price || 0, isFree: course.isFree !== false })
  } else {
    Object.assign(courseForm, { title: '', description: '', instructor: auth.user?.username || '', credits: 3, status: 'DRAFT' , price: 0, isFree: true })
  }
  showCourseModal.value = true
}

function onThumbChange(e) {
  const file = e.target.files[0]
  if (!file) return
  thumbFile.value = file
  thumbPreview.value = URL.createObjectURL(file)
  thumbMsg.value = ''
}

async function uploadThumb() {
  if (!thumbFile.value || !editingCourse.value) return
  thumbUploading.value = true
  thumbMsg.value = ''
  try {
    const fd = new FormData()
    fd.append('file', thumbFile.value)
    const r = await api.post(`/upload/thumbnail?courseId=${editingCourse.value.id}`, fd, {
      headers: { 'Content-Type': 'multipart/form-data' }
    })
    editingCourse.value.thumbnail = r.data.thumbnailUrl
    // Cập nhật trong danh sách courses
    const idx = courses.value.findIndex(c => c.id === editingCourse.value.id)
    if (idx !== -1) courses.value[idx].thumbnail = r.data.thumbnailUrl
    thumbFile.value = null
    thumbMsg.value = '✓ Đã lưu ảnh'
    thumbMsgType.value = 'ok'
  } catch (e) {
    thumbMsg.value = e.response?.data?.error || 'Upload thất bại!'
    thumbMsgType.value = 'err'
  } finally {
    thumbUploading.value = false
  }
}

async function saveCourse() {
  if (!courseForm.title.trim()) { modalError.value = 'Tên khóa học không được để trống!'; return }
  saving.value = true; modalError.value = ''
  try {
    if (editingCourse.value) {
      await api.put(`/instructor/courses/${editingCourse.value.id}`, { ...courseForm })
      showToast('Cập nhật khóa học thành công!')
    } else {
      await api.post('/instructor/courses', { ...courseForm })
      showToast('Tạo khóa học thành công!')
    }
    showCourseModal.value = false
    await loadCourses(); await loadStats()
  } catch (e) { modalError.value = e.response?.data?.error || 'Lỗi! Vui lòng thử lại.' }
  finally { saving.value = false }
}

async function deleteCourse(course) {
  if (!confirm(`Xóa khóa học "${course.title}"?\nTất cả bài học sẽ bị xóa!`)) return
  try {
    await api.delete(`/instructor/courses/${course.id}`)
    if (selectedCourse.value?.id === course.id) selectedCourse.value = null
    showToast('Đã xóa khóa học!')
    await loadCourses(); await loadStats()
  } catch (e) { showToast(e.response?.data?.error || 'Xóa thất bại!', 'error') }
}

// ── Section CRUD ──
function openSectionModal(section = null) {
  editingSection.value = section
  modalError.value = ''
  if (section) {
    Object.assign(sectionForm, { title: section.title, orderNum: section.orderNum || 1 })
  } else {
    sectionForm.title = ''
    sectionForm.orderNum = sections.value.length + 1
  }
  showSectionModal.value = true
}

async function saveSection() {
  if (!sectionForm.title.trim()) { modalError.value = 'Tên chương không được để trống!'; return }
  saving.value = true; modalError.value = ''
  try {
    if (editingSection.value) {
      await api.put(`/instructor/sections/${editingSection.value.id}`, { ...sectionForm })
      showToast('Cập nhật chương thành công!')
    } else {
      await api.post(`/instructor/courses/${selectedCourse.value.id}/sections`, { ...sectionForm })
      showToast('Thêm chương thành công!')
    }
    showSectionModal.value = false
    await loadLessons()
  } catch (e) { modalError.value = e.response?.data?.error || 'Lỗi! Vui lòng thử lại.' }
  finally { saving.value = false }
}

async function deleteSection(section) {
  if (!confirm(`Xóa chương "${section.title}"?\nCác bài học trong chương sẽ không bị xóa.`)) return
  try {
    await api.delete(`/instructor/sections/${section.id}`)
    showToast('Đã xóa chương!')
    await loadLessons()
  } catch (e) { showToast(e.response?.data?.error || 'Xóa thất bại!', 'error') }
}

function toggleSection(id) {
  sectionOpen[id] = sectionOpen[id] === false ? true : false
}

// ── Lesson CRUD ──
function openLessonModal(lesson = null, defaultSectionId = null) {
  editingLesson.value = lesson
  modalError.value = ''
  fileUploadError.value = ''
  if (lesson) {
    Object.assign(lessonForm, {
      title:             lesson.title,
      content:           lesson.content || '',
      videoUrl:          lesson.videoUrl || '',
      orderNum:          lesson.orderNum || 1,
      lessonType:        lesson.lessonType || 'VIDEO',
      sectionId:         lesson.sectionId || null,
      durationSeconds:   lesson.durationSeconds || null,
      timeLimitMinutes:  lesson.timeLimitMinutes || null,
      assignmentContent: lesson.assignmentContent || '',
      codingLanguage:    lesson.codingLanguage || 'java',
      starterCode:       lesson.starterCode || '',
      attachments:       lesson.attachments ? [...lesson.attachments] : []
    })
  } else {
    const sectionLessons = defaultSectionId
        ? lessons.value.filter(l => l.sectionId === defaultSectionId)
        : lessons.value
    const nextOrder = sectionLessons.length > 0
        ? Math.max(...sectionLessons.map(l => l.orderNum)) + 1
        : (lessons.value.length + 1)
    Object.assign(lessonForm, {
      title: '', content: '', videoUrl: '', orderNum: nextOrder,
      lessonType: 'VIDEO', sectionId: defaultSectionId,
      durationSeconds: null, timeLimitMinutes: null,
      assignmentContent: '', codingLanguage: 'java', starterCode: '',
      attachments: []
    })
  }
  showLessonModal.value = true
}

async function saveLesson() {
  if (!lessonForm.title.trim()) { modalError.value = 'Tiêu đề bài học không được để trống!'; return }
  saving.value = true; modalError.value = ''
  try {
    const payload = {
      title:             lessonForm.title.trim(),
      content:           lessonForm.content || '',
      videoUrl:          lessonForm.videoUrl || '',
      orderNum:          lessonForm.orderNum || 1,
      lessonType:        lessonForm.lessonType || 'VIDEO',
      sectionId:         lessonForm.sectionId || null,
      durationSeconds:   lessonForm.durationSeconds || null,
      timeLimitMinutes:  lessonForm.timeLimitMinutes || null,
      assignmentContent: lessonForm.assignmentContent || '',
      codingLanguage:    lessonForm.codingLanguage || null,
      starterCode:       lessonForm.starterCode || '',
      attachments:       lessonForm.attachments || []
    }
    if (editingLesson.value) {
      await api.put(`/instructor/lessons/${editingLesson.value.id}`, payload)
      showToast('Cập nhật bài học thành công!')
    } else {
      await api.post(`/instructor/courses/${selectedCourse.value.id}/lessons`, payload)
      showToast('Thêm bài học thành công!')
    }
    showLessonModal.value = false
    await loadLessons()
    loadLessonCount(selectedCourse.value.id)
    await loadStats()
  } catch (e) { modalError.value = e.response?.data?.error || 'Lỗi! Vui lòng thử lại.' }
  finally { saving.value = false }
}

async function deleteLesson(lesson) {
  if (!confirm(`Xóa bài học "${lesson.title}"?`)) return
  try {
    await api.delete(`/instructor/lessons/${lesson.id}`)
    showToast('Đã xóa bài học!')
    await loadLessons()
    loadLessonCount(selectedCourse.value.id)
    await loadStats()
  } catch (e) { showToast(e.response?.data?.error || 'Xóa thất bại!', 'error') }
}

// ── Quiz ──
async function loadQuizzes() {
  loadingQuizzes.value = true
  try {
    const url = quizCourseFilter.value
        ? `/quizzes/admin/course/${quizCourseFilter.value}`
        : '/quizzes/admin/all'
    quizList.value = (await api.get(url)).data || []
  } catch {} finally { loadingQuizzes.value = false }
}
function onQuizCourseFilter() { quizList.value = []; loadQuizzes() }
function openQuizCreate() { editingQuiz.value = null; showQuizEditor.value = true }
async function openQuizEdit(q) {
  try { editingQuiz.value = (await api.get(`/quizzes/${q.id}/admin/detail`)).data }
  catch { editingQuiz.value = q }
  showQuizEditor.value = true
}
async function delQuiz(id) {
  if (!confirm('Xóa quiz này?')) return
  try { await api.delete(`/quizzes/${id}`); showToast('Đã xóa quiz!'); loadQuizzes() }
  catch { showToast('Xóa thất bại!', 'error') }
}
function onQuizSaved() { showToast('Lưu quiz thành công!'); showQuizEditor.value = false; loadQuizzes() }

// ── Helpers ──
const maxMonthRevenue = computed(() =>
    Math.max(...(revenue.value.byMonth || []).map(m => m.revenue), 1)
)

const avgRevenue = computed(() => {
  const s = revenue.value.totalSales
  const r = revenue.value.totalRevenue
  return s > 0 ? Math.round(r / s) : 0
})

function fmtPrice(v) {
  if (!v) return '0 ₫'
  return new Intl.NumberFormat('vi-VN', { style: 'currency', currency: 'VND' }).format(v)
}

function showToast(text, type = 'success') {
  toast.text = text; toast.type = type; toast.show = true
  setTimeout(() => toast.show = false, 3000)
}

onMounted(() => { loadStats(); loadCourses() })
watch(activeTab, (tab) => {
  if (tab === 'revenue' && !revenue.value.totalRevenue && !loadingRevenue.value) loadRevenue()
})
</script>

<style scoped>
/* ════ Layout — giống hệt AdminView ════ */
.page {
  padding: 0;
  max-width: 100%;
  margin: 0;
  height: calc(100vh - 62px);
  display: flex;
  flex-direction: column;
  overflow: hidden;
}
.page-header {
  flex-shrink: 0;
  padding: 1.2rem 2.5rem .8rem;
  border-bottom: 1.5px solid var(--border);
  background: var(--surface);
}
.page-header h1 { font-size:1.4rem; font-weight:800; margin-bottom:.15rem; }
.page-header p  { color:var(--muted); font-size:.82rem; }

.admin-shell {
  display: flex;
  flex: 1;
  min-height: 0;
  overflow: hidden;
  background: var(--surface);
}

/* ── Sidebar ── */
.sidebar {
  width: 160px; flex-shrink: 0;
  background: var(--surface2);
  border-right: 1.5px solid var(--border);
  display: flex; flex-direction: column;
  padding: .6rem .5rem; gap: .2rem;
}
.stab {
  display:flex; align-items:center; gap:.5rem;
  padding:.6rem .75rem; border-radius:8px; border:none;
  background:transparent; color:var(--muted); font-size:.81rem;
  font-weight:500; cursor:pointer; transition:all .15s;
  font-family:'Plus Jakarta Sans',sans-serif;
  width:100%; text-align:left; flex-shrink:0;
}
.stab:hover  { background:rgba(0,0,0,.04); color:var(--text2); }
.stab.active { background:var(--accent); color:#fff; font-weight:700; }
.stab-label  { white-space:nowrap; overflow:hidden; text-overflow:ellipsis; }

/* ── Panel ── */
.panel {
  flex: 1; min-width: 0;
  display: flex; flex-direction: column;
  height: 100%; overflow: hidden;
}
.panel-hd {
  flex-shrink: 0;
  height: 58px;
  display: flex; align-items: center; justify-content: space-between;
  padding: 0 1.4rem;
  border-bottom: 1.5px solid var(--border);
  gap: 1rem;
}
.phd-title { font-size:.95rem; font-weight:700; }
.phd-sub   { font-size:.84rem; color:var(--muted); }
.hd-right  { display:flex; gap:.6rem; align-items:center; }

.panel-body {
  flex: 1; min-height: 0;
  overflow-y: auto;
  padding: 1.1rem 1.4rem;
}

/* ── Dashboard ── */
.db-wrap { display:flex; flex-direction:column; gap:.9rem; }
.kpi-row { display:grid; grid-template-columns:repeat(4,1fr); gap:.7rem; }
.kpi-card {
  background:var(--surface2); border:1.5px solid var(--border);
  border-radius:12px; padding:.9rem 1rem;
  display:flex; align-items:center; gap:.75rem;
}
.kpi-icon { width:38px; height:38px; border-radius:9px; display:flex; align-items:center; justify-content:center; font-size:1.1rem; flex-shrink:0; }
.kpi-n { font-size:1.35rem; font-weight:800; line-height:1.1; }
.kpi-l { font-size:.7rem; color:var(--muted); margin-top:.1rem; }
.chart-card { background:var(--surface2); border:1.5px solid var(--border); border-radius:12px; padding:.9rem 1rem; }
.chart-hd   { font-size:.8rem; font-weight:700; color:var(--text2); margin-bottom:.65rem; }

/* ── Tab inner ── */
.tab-inner { display:flex; flex-direction:column; gap:.8rem; }

/* ── Filter bar ── */
.filter-bar { display:flex; gap:.6rem; flex-wrap:wrap; flex-shrink:0; }
.search-wrap  { position:relative; }
.search-ico   { position:absolute; left:.7rem; top:50%; transform:translateY(-50%); color:var(--muted); pointer-events:none; }
.filter-input {
  padding:.44rem .85rem .44rem 2.1rem;
  background:var(--surface); border:1.5px solid var(--border);
  border-radius:8px; color:var(--text); font-size:.82rem;
  outline:none; font-family:'Plus Jakarta Sans',sans-serif; width:240px;
}
.filter-input:focus { border-color:var(--accent); box-shadow:0 0 0 3px var(--accent-light); }

/* ── Table ── */
.tbl { width:100%; border-collapse:collapse; font-size:.83rem; }
.tbl th {
  background:var(--surface2); color:var(--muted); padding:.55rem .9rem;
  text-align:left; font-size:.7rem; font-weight:700;
  text-transform:uppercase; letter-spacing:.06em;
  border-bottom:1.5px solid var(--border); white-space:nowrap;
  position:sticky; top:0; z-index:1;
}
.tbl td { padding:.68rem .9rem; border-bottom:1px solid var(--border); vertical-align:middle; color:var(--text); }
.tbl tr:last-child td { border-bottom:none; }
.tbl tr:hover td { background:var(--surface2); }
.id-col    { color:var(--muted); font-size:.74rem; font-family:monospace; white-space:nowrap; }
.muted-col { font-size:.79rem; color:var(--muted); }
.empty-cell{ text-align:center; padding:2rem; color:var(--muted); }
.ct { font-weight:600; font-size:.84rem; }
.cs { font-size:.73rem; color:var(--muted); max-width:200px; overflow:hidden; text-overflow:ellipsis; white-space:nowrap; }
.ucell { display:flex; align-items:center; gap:.55rem; }
.uav   { width:28px; height:28px; border-radius:50%; background:linear-gradient(135deg,var(--accent),#7c3aed); color:#fff; font-size:.75rem; font-weight:700; display:flex; align-items:center; justify-content:center; flex-shrink:0; }
.uname { font-weight:700; font-size:.84rem; }

/* ── Action buttons ── */
.acts  { display:flex; gap:.28rem; flex-wrap:wrap; }
.ab {
  padding:.25rem .58rem; font-size:.73rem; font-weight:600;
  border-radius:6px; cursor:pointer;
  border:1.5px solid var(--border); background:var(--surface); color:var(--text2);
  font-family:'Plus Jakarta Sans',sans-serif; transition:all .15s; white-space:nowrap;
}
.ab:hover        { border-color:var(--accent); color:var(--accent); background:rgba(59,130,246,.12); }
.ab.ab-red       { }
.ab.ab-red:hover { border-color:var(--red); color:var(--red); background:rgba(248,113,113,.12); }

/* ── Badges ── */
.badge        { font-size:.66rem; font-weight:700; padding:.17rem .52rem; border-radius:100px; }
.badge-green  { background:rgba(16,185,129,.12);  color:var(--green);  border:1px solid rgba(16,185,129,.3); }
.badge-blue   { background:rgba(59,130,246,.12); color:var(--accent); border:1px solid rgba(59,130,246,.3); }
.badge-purple { background:#f3e8ff; color:#7c3aed; border:1px solid #ddd6fe; }
.badge-yellow { background:#fef9c3; color:#a16207; border:1px solid rgba(245,158,11,.3); }
.badge-gray   { background:var(--surface2); color:var(--muted); border:1px solid var(--border); }

/* ── Curriculum ── */
.curriculum { display:flex; flex-direction:column; gap:.5rem; }
.curr-section { border:1.5px solid var(--border); border-radius:12px; overflow:hidden; background:var(--surface); }
.curr-section-hd {
  display:flex; align-items:center; gap:.6rem;
  padding:.65rem 1rem; background:var(--surface2);
  border-bottom:1px solid var(--border);
}
.curr-toggle {
  width:22px; height:22px; display:flex; align-items:center; justify-content:center;
  border:none; background:none; cursor:pointer; color:var(--muted); flex-shrink:0; padding:0;
}
.curr-section-info { flex:1; display:flex; align-items:center; gap:.6rem; min-width:0; }
.curr-section-title { font-size:.85rem; font-weight:700; }
.curr-section-meta  { font-size:.73rem; color:var(--muted); }
.curr-section-acts  { flex-shrink:0; }
.curr-lessons { padding:.4rem; display:flex; flex-direction:column; gap:.25rem; }
.curr-empty { font-size:.78rem; color:var(--muted); padding:.5rem .6rem; }
.link-btn { background:none; border:none; color:var(--accent); font-size:.78rem; cursor:pointer; text-decoration:underline; }
.curr-item {
  display:flex; align-items:center; gap:.7rem;
  padding:.5rem .7rem; border-radius:8px; background:var(--surface2);
  border:1px solid transparent; transition:border-color .15s;
}
.curr-item:hover { border-color:var(--border); }
.curr-item-icon {
  width:30px; height:30px; border-radius:7px; flex-shrink:0;
  display:flex; align-items:center; justify-content:center; font-size:.85rem;
}
.type-video           { background:rgba(16,185,129,.12); }
.type-article         { background:rgba(59,130,246,.12); }
.type-quiz            { background:rgba(139,92,246,.12); }
.type-assignment      { background:rgba(245,158,11,.12); }
.type-coding_exercise { background:rgba(239,68,68,.12); }
.curr-item-body { flex:1; min-width:0; display:flex; flex-direction:column; gap:.2rem; }
.curr-item-title { font-size:.83rem; font-weight:600; white-space:nowrap; overflow:hidden; text-overflow:ellipsis; }
.curr-item-meta  { display:flex; align-items:center; gap:.35rem; }
.curr-dur        { font-size:.7rem; color:var(--muted); }
.ltype-badge {
  font-size:.64rem; font-weight:700; padding:.1rem .42rem; border-radius:100px; border:1px solid;
}
.ltype-video      { background:rgba(16,185,129,.1);  color:#16a34a; border-color:rgba(16,185,129,.3); }
.ltype-article    { background:rgba(59,130,246,.1);  color:#2563eb; border-color:rgba(59,130,246,.3); }
.ltype-quiz       { background:rgba(139,92,246,.1);  color:#7c3aed; border-color:rgba(139,92,246,.3); }
.ltype-assignment { background:rgba(245,158,11,.1);  color:#d97706; border-color:rgba(245,158,11,.3); }
.ltype-coding_exercise { background:rgba(239,68,68,.1); color:#dc2626; border-color:rgba(239,68,68,.3); }
.ab-sm { font-size:.72rem; padding:.2rem .5rem; }

/* ── Type info box ── */
.type-info-box {
  display:flex; align-items:flex-start; gap:.8rem;
  background:rgba(59,130,246,.07); border:1.5px solid rgba(59,130,246,.2);
  border-radius:10px; padding:.9rem 1rem; margin-bottom:.5rem; font-size:.82rem;
}
.type-info-box > span { font-size:1.4rem; flex-shrink:0; }
.type-info-box p { color:var(--muted); margin-top:.25rem; font-size:.78rem; }

/* ── Code textarea ── */
.code-area { font-family:'Fira Code','Courier New',monospace; font-size:.78rem; background:var(--surface2); }

/* ── Modals ── */
.modal-sm { max-width:440px; }
.modal-lg { max-width:700px; }

/* ── Lesson list (legacy - keep for fallback) ── */
.lesson-list { display:flex; flex-direction:column; gap:.5rem; }
.lcard {
  background:var(--surface2); border:1.5px solid var(--border);
  border-radius:10px; padding:.8rem 1rem;
  display:flex; align-items:flex-start; gap:.8rem;
}

/* ── Mini stats ── */
.mini-stats {
  display:flex; align-items:center; gap:1.2rem;
  background:var(--surface2); border:1.5px solid var(--border);
  border-radius:10px; padding:.65rem 1rem; flex-shrink:0;
}
.ms-it { display:flex; flex-direction:column; align-items:center; }
.ms-n  { font-size:1.2rem; font-weight:800; }
.ms-l  { font-size:.67rem; color:var(--muted); margin-top:.1rem; }

/* ── Select ── */
.sel    { padding:.44rem .8rem; background:var(--surface); border:1.5px solid var(--border); border-radius:8px; color:var(--text); font-size:.82rem; outline:none; font-family:'Plus Jakarta Sans',sans-serif; }
.sel:focus { border-color:var(--accent); }
.sel-lg { min-width:200px; }

/* ── Center state ── */
.center-state { display:flex; flex-direction:column; align-items:center; justify-content:center; height:260px; gap:.7rem; color:var(--muted); }
.spinner { width:28px; height:28px; border:3px solid var(--border); border-top-color:var(--accent); border-radius:50%; animation:spin .7s linear infinite; }
@keyframes spin { to{transform:rotate(360deg)} }
.empty-ico { font-size:2rem; opacity:.4; }
.center-state p { font-size:.87rem; }

/* ── Buttons ── */
.btn { display:inline-flex; align-items:center; gap:.35rem; padding:.48rem 1rem; border-radius:8px; font-size:.83rem; font-weight:600; cursor:pointer; border:none; transition:all .15s; font-family:'Plus Jakarta Sans',sans-serif; white-space:nowrap; }
.btn-sm { padding:.36rem .8rem; font-size:.78rem; }
.btn-accent { background:var(--accent); color:#fff; }
.btn-accent:hover:not(:disabled) { background:var(--accent-dark); }
.btn-accent:disabled { opacity:.5; cursor:not-allowed; }
.btn-ghost { background:var(--surface); color:var(--text2); border:1.5px solid var(--border); }
.btn-ghost:hover { border-color:var(--accent); color:var(--accent); }

/* ── Modal ── */
.modal-overlay { position:fixed; inset:0; background:rgba(15,23,42,.45); backdrop-filter:blur(4px); display:flex; align-items:center; justify-content:center; z-index:200; padding:1rem; }
.modal { background:var(--surface); border:1px solid var(--border); border-radius:16px; padding:1.8rem; width:100%; max-width:520px; box-shadow:var(--shadow-lg); }
.modal h2 { font-size:1.1rem; font-weight:800; margin-bottom:1.3rem; }
.modal-actions { display:flex; gap:.6rem; justify-content:flex-end; margin-top:1.3rem; }

/* ── Thumbnail upload ── */
.thumb-upload-wrap { display:flex; flex-direction:column; gap:.65rem; }
.thumb-preview { width:100%; height:140px; border-radius:10px; border:1.5px solid var(--border); background:var(--surface2); overflow:hidden; display:flex; align-items:center; justify-content:center; }
.thumb-img { width:100%; height:100%; object-fit:cover; display:block; }
.thumb-placeholder { display:flex; flex-direction:column; align-items:center; gap:.45rem; color:var(--muted); font-size:.78rem; }
.thumb-actions { display:flex; align-items:center; gap:.5rem; flex-wrap:wrap; }
.thumb-pick-btn { cursor:pointer; }
.thumb-msg { font-size:.77rem; font-weight:600; }
.thumb-msg.ok  { color:var(--green); }
.thumb-msg.err { color:var(--red); }
.form-group { margin-bottom:.9rem; }
.form-group label { display:block; font-size:.73rem; font-weight:700; color:var(--muted); margin-bottom:.36rem; text-transform:uppercase; letter-spacing:.05em; }
.form-group input,
.form-group textarea,
.form-group select {
  width:100%; padding:.6rem .88rem; background:var(--surface);
  border:1.5px solid var(--border); border-radius:8px; color:var(--text);
  font-size:.87rem; outline:none; font-family:'Plus Jakarta Sans',sans-serif;
  box-sizing: border-box;
}
.form-group input:focus,
.form-group textarea:focus,
.form-group select:focus { border-color:var(--accent); box-shadow:0 0 0 3px var(--accent-light); }
.form-group textarea { resize:vertical; min-height:80px; }
.f2 { display:grid; grid-template-columns:1fr 1fr; gap:0 1rem; }
.field-hint { font-size:.75rem; color:var(--muted); margin-top:.4rem; background:var(--surface2); border:1px solid var(--border); border-radius:7px; padding:.4rem .7rem; }
.quiz-tab-actions { display:flex; align-items:center; justify-content:space-between; gap:1rem; margin-bottom:.75rem; flex-wrap:wrap; }
.quiz-editor-topbar { display:flex; align-items:center; gap:1rem; margin-bottom:1rem; padding-bottom:.75rem; border-bottom:1.5px solid var(--border); }
.msg-error { font-size:.8rem; color:var(--red); background:rgba(248,113,113,.12); border:1px solid rgba(248,113,113,.3); border-radius:8px; padding:.5rem .8rem; margin-bottom:.5rem; }

/* ── Toast ── */
.toast { position:fixed; bottom:2rem; right:2rem; padding:.72rem 1.1rem; border-radius:10px; font-size:.84rem; font-weight:600; z-index:999; animation:toastIn .25s ease; border:1.5px solid; box-shadow:var(--shadow); }
.toast.success { background:rgba(16,185,129,.12); color:var(--green); border-color:rgba(16,185,129,.3); }
.toast.error   { background:rgba(248,113,113,.12);   color:var(--red);   border-color:rgba(248,113,113,.3); }
@keyframes toastIn { from{transform:translateX(110%);opacity:0} to{transform:translateX(0);opacity:1} }

/* Q&A Inbox */
.qa-inbox { display:flex; flex-direction:column; gap:.65rem; }
.qi-card  { background:var(--surface); border:1.5px solid var(--border); border-radius:11px; padding:.85rem 1rem; transition:border-color .15s; }
.qi-card:hover { border-color:var(--accent); }
.qi-card.resolved { border-color:#a7f3d0; background:rgba(16,185,129,.08); opacity:.82; }
.qi-head  { display:flex; align-items:flex-start; gap:.55rem; margin-bottom:.5rem; flex-wrap:wrap; }
.qi-meta  { flex:1; min-width:0; display:flex; flex-direction:column; gap:.1rem; }
.qi-ctx   { font-size:.71rem; color:var(--muted); white-space:nowrap; overflow:hidden; text-overflow:ellipsis; }
.qi-body  { font-size:.83rem; line-height:1.6; margin:0 0 .6rem; white-space:pre-wrap; color:var(--text); }
.qi-replies { padding-left:.8rem; border-left:2px solid var(--border); display:flex; flex-direction:column; gap:.4rem; margin-bottom:.6rem; }
.qi-reply { display:flex; gap:.45rem; align-items:flex-start; }
.qi-reply.official { background:rgba(16,185,129,.08); border-radius:6px; padding:.35rem .5rem; }
.qi-rb   { flex:1; }
.qi-rtext { font-size:.8rem; line-height:1.5; margin:0; white-space:pre-wrap; color:var(--text); }
.qi-textarea { width:100%; padding:.45rem .7rem; background:var(--surface); border:1.5px solid var(--border); border-radius:8px; color:var(--text); font-size:.82rem; font-family:inherit; resize:none; outline:none; box-sizing:border-box; display:block; }
.qi-textarea:focus { border-color:var(--accent); box-shadow:0 0 0 3px var(--accent-light); }
.ab-filter-active { background:var(--accent) !important; color:#fff !important; border-color:var(--accent) !important; }

/* QA inbox — thêm classes còn thiếu */
.qi-ctx    { font-size:.71rem; color:var(--muted); margin-top:.1rem; }
.qi-acts   { display:flex; align-items:center; gap:.3rem; flex-shrink:0; margin-left:auto; }
.qi-time   { font-size:.7rem; color:var(--muted); }
.qi-rtext  { font-size:.81rem; color:var(--text); line-height:1.55; margin:0; white-space:pre-wrap; }
.qi-rmeta  { display:flex; align-items:center; gap:.4rem; margin-bottom:.18rem; flex-wrap:wrap; }
.qi-textarea { width:100%; padding:.45rem .75rem; background:var(--surface); border:1.5px solid var(--border); border-radius:8px; color:var(--text); font-size:.82rem; font-family:'Plus Jakarta Sans',sans-serif; resize:none; outline:none; transition:border-color .15s; box-sizing:border-box; }
.qi-textarea:focus { border-color:var(--accent); }
.qi-reply-acts { display:flex; gap:.4rem; margin-top:.35rem; justify-content:flex-end; }

/* ── Revenue tab ── */
.rv-wrap { display: flex; flex-direction: column; gap: 1rem; }
.rv-kpi-row { display: grid; grid-template-columns: repeat(3, 1fr); gap: .75rem; }
@media (max-width: 600px) { .rv-kpi-row { grid-template-columns: 1fr; } }
.rv-kpi { background: var(--surface2); border: 1.5px solid var(--border); border-radius: 12px; padding: .9rem 1rem; display: flex; align-items: center; gap: .75rem; }
.rv-kpi-icon { width: 38px; height: 38px; border-radius: 9px; display: flex; align-items: center; justify-content: center; font-size: 1.1rem; flex-shrink: 0; }
.rv-kpi-n { font-size: 1.25rem; font-weight: 800; line-height: 1.1; }
.rv-kpi-l { font-size: .7rem; color: var(--muted); margin-top: .1rem; }
.rv-section { background: var(--surface2); border: 1.5px solid var(--border); border-radius: 12px; padding: 1rem; }
.rv-section-title { font-size: .82rem; font-weight: 700; color: var(--text2); margin-bottom: .85rem; }
.rv-chart { overflow-x: auto; }
.rv-bars { display: flex; align-items: flex-end; gap: .35rem; height: 140px; padding-bottom: 1.5rem; min-width: 500px; }
.rv-bar-col { flex: 1; display: flex; flex-direction: column; align-items: center; gap: .2rem; height: 100%; }
.rv-bar-wrap { flex: 1; width: 100%; display: flex; align-items: flex-end; }
.rv-bar-fill { width: 100%; background: linear-gradient(180deg, var(--accent), #60a5fa); border-radius: 4px 4px 0 0; min-height: 2px; transition: height .5s ease; }
.rv-bar-label { font-size: .6rem; color: var(--muted); white-space: nowrap; }
.rv-empty { text-align: center; padding: 2rem; color: var(--muted); font-size: .85rem; }/* ── FILE ATTACHMENTS ── */
.attach-section { margin-top: .25rem; }
.attach-section > label { font-size:.73rem; font-weight:700; color:var(--muted); text-transform:uppercase; letter-spacing:.06em; display:block; margin-bottom:.5rem; }

.attach-upload-btn {
  display: inline-flex; align-items: center; gap: .45rem;
  padding: .45rem 1rem; border-radius: 4px;
  border: 1.5px dashed var(--border2); background: var(--surface2);
  color: var(--text2); font-size: .8rem; font-weight: 600;
  cursor: pointer; transition: all .15s; font-family: inherit;
}
.attach-upload-btn:hover:not(.loading) { border-color: var(--accent); color: var(--accent); background: var(--accent-light); }
.attach-upload-btn.loading { opacity: .7; cursor: wait; }
.attach-spin { width:13px; height:13px; border:2px solid rgba(86,36,208,.3); border-top-color:var(--accent); border-radius:50%; animation:att-spin .7s linear infinite; }
@keyframes att-spin { to{transform:rotate(360deg)} }

.attach-error { font-size:.76rem; color:var(--red); margin-top:.4rem; }

.attach-list { margin-top: .6rem; display:flex; flex-direction:column; gap:.35rem; }
.attach-item {
  display: flex; align-items: center; gap: .55rem;
  padding: .45rem .75rem; border-radius: 4px;
  border: 1px solid var(--border); background: var(--surface);
  font-size: .8rem; transition: border-color .15s;
}
.attach-item:hover { border-color: var(--accent); }
.attach-icon { font-size: 1rem; flex-shrink: 0; }
.attach-name {
  flex: 1; min-width: 0; color: var(--accent);
  text-decoration: none; overflow: hidden; text-overflow: ellipsis; white-space: nowrap;
  font-weight: 500;
}
.attach-name:hover { text-decoration: underline; }
.attach-type-badge {
  font-size: .58rem; font-weight: 800;
  padding: .1rem .38rem; border-radius: 3px;
  background: var(--surface2); color: var(--muted);
  border: 1px solid var(--border); flex-shrink: 0;
}
.attach-del {
  width: 22px; height: 22px;
  display: flex; align-items: center; justify-content: center;
  border: 1px solid var(--border); border-radius: 3px;
  background: none; color: var(--muted); cursor: pointer;
  flex-shrink: 0; transition: all .15s;
}
.attach-del:hover { border-color: var(--red); color: var(--red); background: var(--red-light); }
.attach-empty { font-size:.76rem; color:var(--muted); margin-top:.4rem; font-style:italic; }

</style>