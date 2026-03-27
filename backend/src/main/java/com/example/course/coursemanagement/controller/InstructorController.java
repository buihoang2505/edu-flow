package com.example.course.coursemanagement.controller;

import com.example.course.coursemanagement.entity.Course;
import com.example.course.coursemanagement.entity.Lesson;
import com.example.course.coursemanagement.entity.Payment;
import com.example.course.coursemanagement.entity.Role;
import com.example.course.coursemanagement.entity.Section;
import com.example.course.coursemanagement.entity.User;
import com.example.course.coursemanagement.repository.CourseRepository;
import com.example.course.coursemanagement.repository.EnrollmentRepository;
import com.example.course.coursemanagement.repository.LessonRepository;
import com.example.course.coursemanagement.repository.SectionRepository;
import com.example.course.coursemanagement.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/instructor")
@RequiredArgsConstructor
public class InstructorController {

    private final CourseRepository     courseRepo;
    private final EnrollmentRepository enrollmentRepo;
    private final LessonRepository     lessonRepo;
    private final SectionRepository    sectionRepo;
    private final UserRepository       userRepo;
    private final com.example.course.coursemanagement.repository.PaymentRepository paymentRepo;

    // ── Helper: lấy user từ JWT, kiểm tra quyền INSTRUCTOR ──
    private User getInstructor(Authentication auth) {
        User user = userRepo.findByUsername(auth.getName())
                .orElseThrow(() -> new RuntimeException("User not found"));
        if (user.getRole() != Role.INSTRUCTOR && user.getRole() != Role.ADMIN) {
            throw new RuntimeException("Bạn không có quyền truy cập!");
        }
        return user;
    }

    // ── GET /api/instructor/dashboard ──
    // Stats: totalCourses, activeCourses, totalStudents, totalLessons
    @GetMapping("/dashboard")
    public ResponseEntity<?> dashboard(Authentication auth) {
        User instructor = getInstructor(auth);
        String username = instructor.getUsername();

        List<Course> myCourses = courseRepo.findByInstructor(username);
        long totalCourses  = myCourses.size();
        long activeCourses = myCourses.stream()
                .filter(c -> c.getStatus() == Course.CourseStatus.ACTIVE).count();

        long totalStudents = myCourses.stream()
                .mapToLong(c -> enrollmentRepo.countByCourseId(c.getId()))
                .sum();

        long totalLessons = myCourses.stream()
                .mapToLong(c -> lessonRepo.countByCourseId(c.getId()))
                .sum();

        return ResponseEntity.ok(Map.of(
                "totalCourses",  totalCourses,
                "activeCourses", activeCourses,
                "totalStudents", totalStudents,
                "totalLessons",  totalLessons
        ));
    }

    // ── GET /api/instructor/courses ──
    // Danh sách khóa học của instructor hiện tại
    @GetMapping("/courses")
    public ResponseEntity<?> getCourses(Authentication auth) {
        User instructor = getInstructor(auth);
        List<Map<String, Object>> result = courseRepo.findByInstructor(instructor.getUsername())
                .stream()
                .map(c -> Map.<String, Object>of(
                        "id",          c.getId(),
                        "title",       c.getTitle(),
                        "description", c.getDescription() != null ? c.getDescription() : "",
                        "instructor",  c.getInstructor() != null ? c.getInstructor() : "",
                        "credits",     c.getCredits() != null ? c.getCredits() : 0,
                        "status",      c.getStatus().name(),
                        "createdAt",   c.getCreatedAt() != null ? c.getCreatedAt().toString() : ""
                ))
                .collect(Collectors.toList());
        return ResponseEntity.ok(result);
    }

    // ── POST /api/instructor/courses ──
    @PostMapping("/courses")
    public ResponseEntity<?> createCourse(@RequestBody Map<String, Object> body,
                                          Authentication auth) {
        User instructor = getInstructor(auth);

        Course course = new Course();
        course.setTitle((String) body.get("title"));
        course.setDescription((String) body.getOrDefault("description", ""));
        // Luôn dùng username của instructor đang đăng nhập
        course.setInstructor(instructor.getUsername());
        Object credits = body.get("credits");
        course.setCredits(credits != null ? Integer.valueOf(credits.toString()) : 3);
        String status = (String) body.getOrDefault("status", "DRAFT");
        course.setStatus(Course.CourseStatus.valueOf(status));
        // Payment fields
        Object price  = body.get("price");
        Object isFree = body.get("isFree");
        course.setPrice(price  != null ? Long.valueOf(price.toString()) : 0L);
        course.setIsFree(isFree != null ? Boolean.parseBoolean(isFree.toString()) : true);
        course.setCreatedAt(LocalDateTime.now());
        course.setUpdatedAt(LocalDateTime.now());

        Course saved = courseRepo.save(course);
        return ResponseEntity.ok(Map.of(
                "id",      saved.getId(),
                "title",   saved.getTitle(),
                "status",  saved.getStatus().name()
        ));
    }

    // ── PUT /api/instructor/courses/{id} ──
    @PutMapping("/courses/{id}")
    public ResponseEntity<?> updateCourse(@PathVariable Long id,
                                          @RequestBody Map<String, Object> body,
                                          Authentication auth) {
        User instructor = getInstructor(auth);

        Course course = courseRepo.findById(id)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy khóa học!"));

        // Chỉ cho phép sửa khóa học của chính mình
        if (!course.getInstructor().equals(instructor.getUsername())
                && instructor.getRole() != Role.ADMIN) {
            return ResponseEntity.status(403)
                    .body(Map.of("error", "Bạn không có quyền sửa khóa học này!"));
        }

        if (body.containsKey("title"))       course.setTitle((String) body.get("title"));
        if (body.containsKey("description")) course.setDescription((String) body.get("description"));
        if (body.containsKey("credits"))     course.setCredits(Integer.valueOf(body.get("credits").toString()));
        if (body.containsKey("status"))      course.setStatus(Course.CourseStatus.valueOf((String) body.get("status")));
        course.setUpdatedAt(LocalDateTime.now());

        courseRepo.save(course);
        return ResponseEntity.ok(Map.of("success", true));
    }

    // ── DELETE /api/instructor/courses/{id} ──
    @DeleteMapping("/courses/{id}")
    public ResponseEntity<?> deleteCourse(@PathVariable Long id,
                                          Authentication auth) {
        User instructor = getInstructor(auth);

        Course course = courseRepo.findById(id)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy khóa học!"));

        if (!course.getInstructor().equals(instructor.getUsername())
                && instructor.getRole() != Role.ADMIN) {
            return ResponseEntity.status(403)
                    .body(Map.of("error", "Bạn không có quyền xóa khóa học này!"));
        }

        courseRepo.deleteById(id);
        return ResponseEntity.ok(Map.of("success", true));
    }

    // ── GET /api/instructor/courses/{id}/students ──
    // Trả về danh sách học viên + tổng số
    @GetMapping("/courses/{id}/students")
    public ResponseEntity<?> getStudents(@PathVariable Long id,
                                         Authentication auth) {
        getInstructor(auth); // verify quyền

        List<Map<String, Object>> students = enrollmentRepo.findByCourseIdWithUser(id)
                .stream()
                .map(e -> Map.<String, Object>of(
                        "id",           e.getUser().getId(),
                        "username",     e.getUser().getUsername(),
                        "email",        e.getUser().getEmail(),
                        "enrolledAt",   e.getEnrolledAt() != null ? e.getEnrolledAt().toString() : ""
                ))
                .collect(Collectors.toList());

        return ResponseEntity.ok(Map.of(
                "total",    students.size(),
                "students", students
        ));
    }

    // ══════════════════════════════════════════
    // LESSON MANAGEMENT
    // ══════════════════════════════════════════

    // ── SECTION CRUD ────────────────────────────────────────────────────────

    // GET /api/instructor/courses/{id}/sections
    @GetMapping("/courses/{id}/sections")
    public ResponseEntity<?> getSections(@PathVariable Long id, Authentication auth) {
        getInstructor(auth);
        List<Map<String, Object>> sections = sectionRepo.findByCourseIdOrderByOrderNum(id)
                .stream()
                .map(s -> {
                    java.util.LinkedHashMap<String, Object> m = new java.util.LinkedHashMap<>();
                    m.put("id",          s.getId());
                    m.put("title",       s.getTitle());
                    m.put("orderNum",    s.getOrderNum());
                    m.put("lessonCount", s.getLessons() != null ? s.getLessons().size() : 0);
                    return m;
                })
                .collect(Collectors.toList());
        return ResponseEntity.ok(sections);
    }

    // POST /api/instructor/courses/{id}/sections
    @PostMapping("/courses/{id}/sections")
    public ResponseEntity<?> createSection(@PathVariable Long id,
                                           @RequestBody Map<String, Object> body,
                                           Authentication auth) {
        getInstructor(auth);
        Course course = courseRepo.findById(id)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy khóa học!"));
        String title = (String) body.get("title");
        if (title == null || title.isBlank())
            return ResponseEntity.badRequest().body(Map.of("error", "Tên chương không được để trống!"));

        // auto orderNum
        List<Section> existing = sectionRepo.findByCourseIdOrderByOrderNum(id);
        int nextOrder = existing.isEmpty() ? 1 : existing.get(existing.size()-1).getOrderNum() + 1;
        Object orderObj = body.get("orderNum");
        int orderNum = orderObj != null ? Integer.parseInt(orderObj.toString()) : nextOrder;

        Section section = Section.builder()
                .course(course)
                .title(title.trim())
                .orderNum(orderNum)
                .build();
        Section saved = sectionRepo.save(section);
        return ResponseEntity.status(201).body(Map.of(
                "id",       saved.getId(),
                "title",    saved.getTitle(),
                "orderNum", saved.getOrderNum()
        ));
    }

    // PUT /api/instructor/sections/{sectionId}
    @PutMapping("/sections/{sectionId}")
    public ResponseEntity<?> updateSection(@PathVariable Long sectionId,
                                           @RequestBody Map<String, Object> body,
                                           Authentication auth) {
        getInstructor(auth);
        Section section = sectionRepo.findById(sectionId)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy chương!"));
        if (body.containsKey("title") && body.get("title") != null)
            section.setTitle(((String) body.get("title")).trim());
        if (body.containsKey("orderNum") && body.get("orderNum") != null)
            section.setOrderNum(Integer.parseInt(body.get("orderNum").toString()));
        sectionRepo.save(section);
        return ResponseEntity.ok(Map.of("success", true, "id", section.getId(), "title", section.getTitle()));
    }

    // DELETE /api/instructor/sections/{sectionId}
    @DeleteMapping("/sections/{sectionId}")
    public ResponseEntity<?> deleteSection(@PathVariable Long sectionId, Authentication auth) {
        getInstructor(auth);
        if (!sectionRepo.existsById(sectionId))
            return ResponseEntity.notFound().build();
        sectionRepo.deleteById(sectionId);
        return ResponseEntity.ok(Map.of("message", "Đã xóa chương!"));
    }

    // ── LESSON CRUD ─────────────────────────────────────────────────────────

    /** Helper: build full lesson DTO */
    private java.util.LinkedHashMap<String, Object> lessonDto(Lesson l) {
        java.util.LinkedHashMap<String, Object> m = new java.util.LinkedHashMap<>();
        m.put("id",                l.getId());
        m.put("title",             l.getTitle());
        m.put("content",           l.getContent()           != null ? l.getContent()           : "");
        m.put("orderNum",          l.getOrderNum());
        m.put("videoUrl",          l.getVideoUrl()          != null ? l.getVideoUrl()           : "");
        m.put("durationSeconds",   l.getDurationSeconds()   != null ? l.getDurationSeconds()    : 0);
        m.put("lessonType",        l.getLessonType()        != null ? l.getLessonType()         : "VIDEO");
        m.put("assignmentContent", l.getAssignmentContent() != null ? l.getAssignmentContent()  : "");
        m.put("timeLimitMinutes",  l.getTimeLimitMinutes()  != null ? l.getTimeLimitMinutes()   : null);
        m.put("codingLanguage",    l.getCodingLanguage()    != null ? l.getCodingLanguage()     : "");
        m.put("starterCode",       l.getStarterCode()       != null ? l.getStarterCode()        : "");
        m.put("sectionId",         l.getSection()           != null ? l.getSection().getId()    : null);
        m.put("createdAt",         l.getCreatedAt()         != null ? l.getCreatedAt().toString(): "");
        // Attachments — deserialize JSON string → list
        try {
            String attJson = l.getAttachments();
            if (attJson != null && !attJson.isBlank()) {
                com.fasterxml.jackson.databind.ObjectMapper om = new com.fasterxml.jackson.databind.ObjectMapper();
                m.put("attachments", om.readValue(attJson, java.util.List.class));
            } else {
                m.put("attachments", java.util.List.of());
            }
        } catch (Exception ex) {
            m.put("attachments", java.util.List.of());
        }
        return m;
    }

    // GET /api/instructor/courses/{id}/lessons
    @GetMapping("/courses/{id}/lessons")
    public ResponseEntity<?> getLessons(@PathVariable Long id, Authentication auth) {
        getInstructor(auth);
        List<Map<String, Object>> lessons = lessonRepo.findByCourseIdOrderByOrderNum(id)
                .stream()
                .map(this::lessonDto)
                .collect(Collectors.toList());
        return ResponseEntity.ok(lessons);
    }

    /** Apply common lesson fields from request body */
    private void applyLessonBody(Lesson lesson, Map<String, Object> body, Course course,
                                 boolean isCreate) {
        if (body.containsKey("title") && body.get("title") != null)
            lesson.setTitle(((String) body.get("title")).trim());
        if (body.containsKey("content"))
            lesson.setContent((String) body.get("content"));
        if (body.containsKey("videoUrl"))
            lesson.setVideoUrl((String) body.get("videoUrl"));
        if (body.containsKey("orderNum") && body.get("orderNum") != null)
            lesson.setOrderNum(Integer.parseInt(body.get("orderNum").toString()));
        if (body.containsKey("durationSeconds") && body.get("durationSeconds") != null)
            lesson.setDurationSeconds(Integer.parseInt(body.get("durationSeconds").toString()));
        if (body.containsKey("lessonType") && body.get("lessonType") != null)
            lesson.setLessonType((String) body.get("lessonType"));
        if (body.containsKey("assignmentContent"))
            lesson.setAssignmentContent((String) body.get("assignmentContent"));
        if (body.containsKey("timeLimitMinutes"))
            lesson.setTimeLimitMinutes(body.get("timeLimitMinutes") != null
                    ? Integer.parseInt(body.get("timeLimitMinutes").toString()) : null);
        if (body.containsKey("codingLanguage"))
            lesson.setCodingLanguage((String) body.get("codingLanguage"));
        if (body.containsKey("starterCode"))
            lesson.setStarterCode((String) body.get("starterCode"));
        // Attachments — serialize list → JSON string
        if (body.containsKey("attachments")) {
            Object att = body.get("attachments");
            if (att == null) {
                lesson.setAttachments("[]");
            } else {
                try {
                    com.fasterxml.jackson.databind.ObjectMapper om = new com.fasterxml.jackson.databind.ObjectMapper();
                    lesson.setAttachments(om.writeValueAsString(att));
                } catch (Exception ex) {
                    lesson.setAttachments("[]");
                }
            }
        }

        // section assignment
        if (body.containsKey("sectionId")) {
            Object sid = body.get("sectionId");
            if (sid != null) {
                Long sectionId = Long.parseLong(sid.toString());
                Section section = sectionRepo.findById(sectionId)
                        .orElseThrow(() -> new RuntimeException("Không tìm thấy chương!"));
                lesson.setSection(section);
            } else {
                lesson.setSection(null);
            }
        }

        if (isCreate) lesson.setCourse(course);
    }

    // POST /api/instructor/courses/{id}/lessons
    @PostMapping("/courses/{id}/lessons")
    public ResponseEntity<?> createLesson(@PathVariable Long id,
                                          @RequestBody Map<String, Object> body,
                                          Authentication auth) {
        getInstructor(auth);
        Course course = courseRepo.findById(id)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy khóa học!"));

        Lesson lesson = new Lesson();
        lesson.setOrderNum(1);
        lesson.setLessonType("VIDEO");
        applyLessonBody(lesson, body, course, true);

        Lesson saved = lessonRepo.save(lesson);
        return ResponseEntity.status(201).body(lessonDto(saved));
    }

    // PUT /api/instructor/lessons/{lessonId}
    @PutMapping("/lessons/{lessonId}")
    public ResponseEntity<?> updateLesson(@PathVariable Long lessonId,
                                          @RequestBody Map<String, Object> body,
                                          Authentication auth) {
        User instructor = getInstructor(auth);
        Lesson lesson = lessonRepo.findById(lessonId)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy bài học!"));

        if (!lesson.getCourse().getInstructor().equals(instructor.getUsername())
                && instructor.getRole() != Role.ADMIN) {
            return ResponseEntity.status(403).body(Map.of("error", "Không có quyền!"));
        }

        applyLessonBody(lesson, body, null, false);
        Lesson saved = lessonRepo.save(lesson);
        return ResponseEntity.ok(lessonDto(saved));
    }

    // DELETE /api/instructor/lessons/{lessonId}
    @DeleteMapping("/lessons/{lessonId}")
    public ResponseEntity<?> deleteLesson(@PathVariable Long lessonId, Authentication auth) {
        User instructor = getInstructor(auth);
        Lesson lesson = lessonRepo.findById(lessonId)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy bài học!"));

        if (!lesson.getCourse().getInstructor().equals(instructor.getUsername())
                && instructor.getRole() != Role.ADMIN) {
            return ResponseEntity.status(403).body(Map.of("error", "Không có quyền!"));
        }

        lessonRepo.deleteById(lessonId);
        return ResponseEntity.ok(Map.of("success", true));
    }
    // ── GET /api/instructor/revenue — doanh thu khóa học ──────────────────
    @GetMapping("/revenue")
    public ResponseEntity<?> revenue(Authentication auth) {
        User instructor = getInstructor(auth);
        List<Course> myCourses = courseRepo.findByInstructor(instructor.getUsername());

        if (myCourses.isEmpty()) {
            return ResponseEntity.ok(Map.of(
                    "totalRevenue", 0L, "totalSales", 0L,
                    "byMonth",  java.util.Collections.emptyList(),
                    "byCourse", java.util.Collections.emptyList()
            ));
        }

        List<Long> courseIds = myCourses.stream().map(Course::getId).collect(Collectors.toList());
        List<com.example.course.coursemanagement.entity.Payment> payments =
                paymentRepo.findConfirmedByCourseIds(courseIds, Payment.PaymentStatus.SUCCESS);

        long totalRevenue = payments.stream()
                .mapToLong(p -> p.getAmount() != null ? p.getAmount() : 0L).sum();
        long totalSales = payments.size();

        // Doanh thu theo tháng — 12 tháng gần nhất
        java.util.LinkedHashMap<String, Long> monthMap = new java.util.LinkedHashMap<>();
        java.time.LocalDateTime now = java.time.LocalDateTime.now();
        for (int i = 11; i >= 0; i--) {
            java.time.LocalDateTime m = now.minusMonths(i);
            monthMap.put(String.format("%02d/%d", m.getMonthValue(), m.getYear()), 0L);
        }
        for (var p : payments) {
            if (p.getPaidAt() != null) {
                String key = String.format("%02d/%d",
                        p.getPaidAt().getMonthValue(), p.getPaidAt().getYear());
                if (monthMap.containsKey(key))
                    monthMap.merge(key, p.getAmount() != null ? p.getAmount() : 0L, Long::sum);
            }
        }
        List<Map<String, Object>> byMonth = monthMap.entrySet().stream()
                .map(e -> Map.<String, Object>of("month", e.getKey(), "revenue", e.getValue()))
                .collect(Collectors.toList());

        // Doanh thu theo khóa học
        java.util.Map<Long, Long> revMap   = new java.util.HashMap<>();
        java.util.Map<Long, Long> salesMap = new java.util.HashMap<>();
        for (var p : payments) {
            Long cid = p.getCourse().getId();
            revMap.merge(cid,   p.getAmount() != null ? p.getAmount() : 0L, Long::sum);
            salesMap.merge(cid, 1L, Long::sum);
        }
        List<Map<String, Object>> byCourse = myCourses.stream()
                .map(c -> Map.<String, Object>of(
                        "courseId", c.getId(),
                        "title",    c.getTitle(),
                        "revenue",  revMap.getOrDefault(c.getId(), 0L),
                        "sales",    salesMap.getOrDefault(c.getId(), 0L),
                        "status",   c.getStatus().name()
                ))
                .sorted((a, b) -> Long.compare(
                        (Long) b.get("revenue"), (Long) a.get("revenue")))
                .collect(Collectors.toList());

        return ResponseEntity.ok(Map.of(
                "totalRevenue", totalRevenue,
                "totalSales",   totalSales,
                "byMonth",      byMonth,
                "byCourse",     byCourse
        ));
    }

}