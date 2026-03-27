package com.example.course.coursemanagement.service;

import com.example.course.coursemanagement.dto.ProgressDTO;
import com.example.course.coursemanagement.entity.*;
import com.example.course.coursemanagement.repository.*;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class LessonCompletionService {

    private final LessonCompletionRepository completionRepo;
    private final LessonRepository           lessonRepo;
    private final UserRepository             userRepo;
    private final EnrollmentRepository       enrollmentRepo;
    private final NotificationService        notificationService;
    private final CertificateService         certificateService;
    private final EmailService               emailService;
    private final QuizAttemptRepository      attemptRepo;
    private final QuizRepository             quizRepo;
    private final BadgeService               badgeService;

    public ProgressDTO markComplete(Long userId, Long lessonId) {
        if (completionRepo.existsByUserIdAndLessonId(userId, lessonId)) {
            throw new IllegalStateException("Bài học này đã được đánh dấu hoàn thành!");
        }

        Lesson lesson = lessonRepo.findById(lessonId)
                .orElseThrow(() -> new EntityNotFoundException("Không tìm thấy bài học!"));
        User user = userRepo.findById(userId)
                .orElseThrow(() -> new EntityNotFoundException("Không tìm thấy user!"));

        // Kiểm tra user đã enroll khóa học này chưa
        Long courseId = lesson.getCourse().getId();
        if (!enrollmentRepo.existsByUserIdAndCourseId(userId, courseId)) {
            throw new IllegalStateException("Bạn chưa đăng ký khóa học này!");
        }

        // ── LOGIC MỚI: bài có quiz thì phải qua quiz trước ─────────────────
        // Kiểm tra lesson này có quiz không
        quizRepo.findByLessonId(lessonId).ifPresent(quiz -> {
            boolean passed = attemptRepo.existsByQuizIdAndUserIdAndPassedTrue(quiz.getId(), userId);
            if (!passed) {
                throw new IllegalStateException(
                        "Bạn cần vượt qua quiz \"" + quiz.getTitle() + "\" trước khi đánh dấu hoàn thành bài học này!");
            }
        });

        LessonCompletion completion = new LessonCompletion();
        completion.setUser(user);
        completion.setLesson(lesson);
        completionRepo.save(completion);

        // Badge + XP
        try {
            long totalCompleted = completionRepo.countByUserId(userId);
            badgeService.onLessonComplete(userId, totalCompleted);
        } catch (Exception e) { log.warn("[Badge] onLessonComplete: {}", e.getMessage()); }

        return calculateAndAutoComplete(userId, courseId, user);
    }

    public ProgressDTO unmarkComplete(Long userId, Long lessonId) {
        LessonCompletion completion = completionRepo
                .findByUserIdAndLessonId(userId, lessonId)
                .orElseThrow(() -> new EntityNotFoundException("Chưa đánh dấu bài học này!"));

        Long courseId = completion.getLesson().getCourse().getId();
        completionRepo.delete(completion);
        return calculateProgress(userId, courseId);
    }

    @Transactional(readOnly = true)
    public ProgressDTO getProgress(Long userId, Long courseId) {
        return calculateProgress(userId, courseId);
    }

    // ── PRIVATE ───────────────────────────────────────────────

    private ProgressDTO calculateProgress(Long userId, Long courseId) {
        List<Lesson> allLessons = lessonRepo.findByCourseIdOrderByOrderNum(courseId);
        int total = allLessons.size();
        long completed = completionRepo.countByUserIdAndCourseId(userId, courseId);
        List<Long> completedIds = completionRepo
                .findCompletedLessonIdsByUserAndCourse(userId, courseId);
        String courseTitle = allLessons.isEmpty() ? ""
                : allLessons.get(0).getCourse().getTitle();
        return ProgressDTO.of(courseId, courseTitle, total, completed, completedIds);
    }

    private ProgressDTO calculateAndAutoComplete(Long userId, Long courseId, User user) {
        ProgressDTO progress = calculateProgress(userId, courseId);

        if (progress.isCourseCompleted()) {
            enrollmentRepo.findByUserIdWithCourse(userId).stream()
                    .filter(e -> e.getCourse() != null
                            && e.getCourse().getId().equals(courseId)
                            && e.getStatus() != Enrollment.EnrollmentStatus.COMPLETED)
                    .findFirst()
                    .ifPresent(enrollment -> {
                        enrollment.setStatus(Enrollment.EnrollmentStatus.COMPLETED);
                        enrollmentRepo.save(enrollment);

                        // Badge + XP khi hoàn thành khóa học
                        try {
                            long completedCourses = enrollmentRepo.countCompletedByUserId(userId);
                            badgeService.onCourseComplete(userId, completedCourses);
                        } catch (Exception e) { log.warn("[Badge] onCourseComplete: {}", e.getMessage()); }

                        // In-app notification
                        notificationService.notifyCompletion(userId, progress.getCourseTitle());

                        // ── Email: học viên hoàn thành khóa học ───────────
                        try {
                            emailService.sendCourseCompleted(
                                    user.getUsername(),
                                    user.getEmail(),
                                    progress.getCourseTitle());
                        } catch (Exception ex) {
                            log.warn("Failed to enqueue course-completed email for {}: {}",
                                    user.getUsername(), ex.getMessage());
                        }
                    });

            // Auto check và cấp chứng chỉ
            try {
                certificateService.tryIssueCertificate(userId, courseId);
            } catch (Exception e) {
                log.warn("[LessonCompletionService] certificate check error: {}", e.getMessage());
            }
        }

        return progress;
    }

    // ════════════════════════════════════════════════════
    //  ADMIN — OVERRIDE MARK COMPLETE (bỏ qua quiz gate)
    // ════════════════════════════════════════════════════

    /**
     * Admin/Instructor đánh dấu hoàn thành bài học cho học viên, bỏ qua quiz gate.
     * Dùng khi học viên gặp sự cố kỹ thuật (lỗi submit quiz, mất mạng, hết lượt do lỗi hệ thống).
     */
    public ProgressDTO adminMarkComplete(Long adminUserId, Long targetUserId, Long lessonId) {
        // Không cần kiểm tra quiz — đây là admin override
        if (completionRepo.existsByUserIdAndLessonId(targetUserId, lessonId)) {
            throw new IllegalStateException("Bài học này học viên đã hoàn thành rồi!");
        }

        Lesson lesson = lessonRepo.findById(lessonId)
                .orElseThrow(() -> new jakarta.persistence.EntityNotFoundException("Không tìm thấy bài học!"));
        User user = userRepo.findById(targetUserId)
                .orElseThrow(() -> new jakarta.persistence.EntityNotFoundException("Không tìm thấy user!"));

        Long courseId = lesson.getCourse().getId();
        if (!enrollmentRepo.existsByUserIdAndCourseId(targetUserId, courseId)) {
            throw new IllegalStateException("Học viên chưa đăng ký khóa học này!");
        }

        LessonCompletion completion = new LessonCompletion();
        completion.setUser(user);
        completion.setLesson(lesson);
        completionRepo.save(completion);

        log.info("[Admin] adminId={} overrode markComplete lessonId={} for userId={}", adminUserId, lessonId, targetUserId);

        return calculateAndAutoComplete(targetUserId, courseId, user);
    }

    /**
     * Admin/Instructor xóa đánh dấu hoàn thành của học viên (rollback nếu cần).
     */
    public ProgressDTO adminUnmarkComplete(Long targetUserId, Long lessonId) {
        LessonCompletion completion = completionRepo
                .findByUserIdAndLessonId(targetUserId, lessonId)
                .orElseThrow(() -> new jakarta.persistence.EntityNotFoundException("Học viên chưa hoàn thành bài học này!"));
        Long courseId = completion.getLesson().getCourse().getId();
        completionRepo.delete(completion);
        return calculateProgress(targetUserId, courseId);
    }
}