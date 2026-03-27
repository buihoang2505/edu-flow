package com.example.course.coursemanagement.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

/**
 * Lưu tổng XP của mỗi user.
 * XP tăng khi:
 *   - Hoàn thành bài học     : +5 XP
 *   - Vượt qua quiz          : +20 XP
 *   - Hoàn thành khóa học    : +100 XP
 *   - Nhận badge             : + xpReward của badge đó
 *
 * Level được tính từ totalXp:
 *   Level = floor(sqrt(totalXp / 100)) + 1
 *   VD: 0 XP = Level 1, 100 XP = Level 2, 400 XP = Level 3, 900 XP = Level 4
 */
@Entity
@Table(name = "user_xp")
@Getter
@Setter
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
@ToString(onlyExplicitlyIncluded = true)
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UserXP {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @EqualsAndHashCode.Include
    @ToString.Include
    private Long id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    private User user;

    @Builder.Default
    @Column(nullable = false)
    private Long totalXp = 0L;

    @UpdateTimestamp
    private LocalDateTime updatedAt;

    // ── Helper ─────────────────────────────────────────────────────────────
    public int getLevel() {
        return (int) Math.floor(Math.sqrt(totalXp / 100.0)) + 1;
    }

    /** XP cần để lên level tiếp theo */
    public long xpToNextLevel() {
        int nextLevel = getLevel();
        return (long) Math.pow(nextLevel, 2) * 100 - totalXp;
    }

    public void addXp(long amount) {
        this.totalXp += amount;
    }
}