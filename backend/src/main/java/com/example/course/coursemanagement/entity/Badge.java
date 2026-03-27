package com.example.course.coursemanagement.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

/**
 * Badge — huy hiệu user nhận được khi đạt mốc nhất định.
 *
 * Các badge được tự động trao khi:
 *   - Hoàn thành khóa học đầu tiên → FIRST_COURSE
 *   - Hoàn thành 5 khóa            → FIVE_COURSES
 *   - Hoàn thành 10 khóa           → TEN_COURSES
 *   - Đạt điểm quiz 100/100        → PERFECT_SCORE
 *   - Hoàn thành 10 bài học        → LESSON_STREAK
 *   - Top 3 leaderboard            → TOP_LEARNER
 *   - Đăng ký khóa học đầu tiên    → FIRST_ENROLL
 */
@Entity
@Table(name = "badges",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_badge_user_type",
                columnNames = {"user_id", "badge_type"}
        ))
@Getter
@Setter
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
@ToString(onlyExplicitlyIncluded = true)
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Badge {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @EqualsAndHashCode.Include
    @ToString.Include
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(name = "badge_type", nullable = false, length = 50)
    private BadgeType badgeType;

    @CreationTimestamp
    @Column(name = "earned_at", updatable = false)
    private LocalDateTime earnedAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    // ── Badge definitions ──────────────────────────────────────────────────
    public enum BadgeType {
        FIRST_ENROLL    ("Học viên mới",        "Đăng ký khóa học đầu tiên",        "🎓", 10),
        FIRST_COURSE    ("Hoàn thành đầu tiên", "Hoàn thành khóa học đầu tiên",     "🏆", 50),
        FIVE_COURSES    ("Học không ngừng",     "Hoàn thành 5 khóa học",            "🔥", 100),
        TEN_COURSES     ("Chuyên gia",          "Hoàn thành 10 khóa học",           "💎", 200),
        PERFECT_SCORE   ("Hoàn hảo",            "Đạt 100 điểm trong quiz",          "⭐", 75),
        LESSON_STREAK   ("Chăm chỉ",            "Hoàn thành 10 bài học",            "📚", 30),
        TOP_LEARNER     ("Top học viên",        "Lọt top 3 bảng xếp hạng",         "👑", 150),
        QUIZ_MASTER     ("Quiz Master",         "Vượt qua 10 quiz",                 "🧠", 80);

        public final String label;
        public final String description;
        public final String icon;
        public final int    xpReward;   // XP thưởng khi nhận badge

        BadgeType(String label, String description, String icon, int xpReward) {
            this.label       = label;
            this.description = description;
            this.icon        = icon;
            this.xpReward    = xpReward;
        }
    }
}