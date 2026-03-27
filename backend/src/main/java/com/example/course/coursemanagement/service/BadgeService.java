package com.example.course.coursemanagement.service;

import com.example.course.coursemanagement.entity.*;
import com.example.course.coursemanagement.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * BadgeService — trao badge và XP tự động.
 *
 * Được gọi từ các service khác sau khi event xảy ra:
 *   EnrollmentService.enrollCourse()     → onEnroll()
 *   LessonCompletionService.complete()   → onLessonComplete()
 *   QuizService.submitQuiz()             → onQuizPass()
 *   EnrollmentService (khi COMPLETED)    → onCourseComplete()
 */
@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class BadgeService {

    private final BadgeRepository       badgeRepo;
    private final UserXPRepository      xpRepo;
    private final UserRepository        userRepo;
    private final NotificationService   notificationService;

    // XP cho từng hành động
    private static final long XP_ENROLL          = 5L;
    private static final long XP_LESSON_COMPLETE = 5L;
    private static final long XP_QUIZ_PASS       = 20L;
    private static final long XP_COURSE_COMPLETE = 100L;

    // ── Public API — gọi từ các service khác ──────────────────────────────

    /** Gọi sau khi user enroll khóa học. totalEnrollments = tổng enrollment sau khi enroll */
    public void onEnroll(Long userId, long totalEnrollments) {
        addXp(userId, XP_ENROLL);
        if (totalEnrollments == 1) {
            awardBadge(userId, Badge.BadgeType.FIRST_ENROLL);
        }
    }

    /** Gọi sau khi user hoàn thành bài học. totalCompleted = tổng bài đã hoàn thành */
    public void onLessonComplete(Long userId, long totalCompleted) {
        addXp(userId, XP_LESSON_COMPLETE);
        if (totalCompleted == 10) {
            awardBadge(userId, Badge.BadgeType.LESSON_STREAK);
        }
    }

    /** Gọi sau khi user vượt qua quiz. passedQuizzes = tổng quiz đã pass */
    public void onQuizPass(Long userId, double score, long passedQuizzes) {
        addXp(userId, XP_QUIZ_PASS);
        if (score >= 100.0) {
            awardBadge(userId, Badge.BadgeType.PERFECT_SCORE);
        }
        if (passedQuizzes == 10) {
            awardBadge(userId, Badge.BadgeType.QUIZ_MASTER);
        }
    }

    /** Gọi sau khi enrollment status → COMPLETED. completedCourses = tổng khóa đã hoàn thành */
    public void onCourseComplete(Long userId, long completedCourses) {
        addXp(userId, XP_COURSE_COMPLETE);
        if (completedCourses == 1)  awardBadge(userId, Badge.BadgeType.FIRST_COURSE);
        if (completedCourses == 5)  awardBadge(userId, Badge.BadgeType.FIVE_COURSES);
        if (completedCourses == 10) awardBadge(userId, Badge.BadgeType.TEN_COURSES);
    }

    /** Gọi khi tính leaderboard — trao TOP_LEARNER cho top 3 */
    public void updateTopLearnerBadges(List<Long> top3UserIds) {
        for (Long userId : top3UserIds) {
            awardBadge(userId, Badge.BadgeType.TOP_LEARNER);
        }
    }

    // ── GET badges của user ────────────────────────────────────────────────

    @Transactional(readOnly = true)
    public List<Map<String, Object>> getUserBadges(Long userId) {
        return badgeRepo.findByUserIdOrderByEarnedAtDesc(userId)
                .stream()
                .map(b -> {
                    Map<String, Object> m = new java.util.LinkedHashMap<>();
                    m.put("id",          b.getId());
                    m.put("type",        b.getBadgeType().name());
                    m.put("label",       b.getBadgeType().label != null        ? b.getBadgeType().label        : "");
                    m.put("description", b.getBadgeType().description != null  ? b.getBadgeType().description  : "");
                    m.put("icon",        b.getBadgeType().icon != null         ? b.getBadgeType().icon         : "🏅");
                    m.put("xpReward",    b.getBadgeType().xpReward);
                    m.put("earnedAt",    b.getEarnedAt() != null ? b.getEarnedAt().toString() : "");
                    return m;
                })
                .toList();
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getUserXpInfo(Long userId) {
        UserXP xp = getOrCreateXP(userId);
        Map<String, Object> result = new java.util.LinkedHashMap<>();
        result.put("totalXp",       xp.getTotalXp());
        result.put("level",         xp.getLevel());
        result.put("xpToNextLevel", xp.xpToNextLevel());
        result.put("badges",        getUserBadges(userId));
        return result;
    }

    // ── Private helpers ────────────────────────────────────────────────────

    private void addXp(Long userId, long amount) {
        UserXP xp = getOrCreateXP(userId);
        int oldLevel = xp.getLevel();
        xp.addXp(amount);
        xpRepo.save(xp);

        // Level up notification
        if (xp.getLevel() > oldLevel) {
            notificationService.create(userId, Notification.Type.SYSTEM,
                    "🎉 Level Up!",
                    "Chúc mừng! Bạn đã lên Level " + xp.getLevel(),
                    "/leaderboard");
            log.info("[XP] User {} leveled up to {}", userId, xp.getLevel());
        }
    }

    private void awardBadge(Long userId, Badge.BadgeType type) {
        // Idempotent — không trao 2 lần cùng badge
        if (badgeRepo.existsByUserIdAndBadgeType(userId, type)) return;

        User user = userRepo.findById(userId).orElse(null);
        if (user == null) return;

        Badge badge = Badge.builder()
                .user(user)
                .badgeType(type)
                .build();
        badgeRepo.save(badge);

        // Thưởng XP cho badge
        addXp(userId, type.xpReward);

        // Thông báo
        notificationService.create(userId, Notification.Type.SYSTEM,
                type.icon + " Huy hiệu mới: " + type.label,
                type.description,
                "/leaderboard");

        log.info("[Badge] Awarded {} to userId={}", type, userId);
    }

    private UserXP getOrCreateXP(Long userId) {
        return xpRepo.findByUserId(userId).orElseGet(() -> {
            User user = userRepo.findById(userId).orElseThrow();
            return xpRepo.save(UserXP.builder().user(user).totalXp(0L).build());
        });
    }
}