package com.example.course.coursemanagement.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

/**
 * Ghi chú của user tại một thời điểm cụ thể trong video bài học.
 * User click "Ghi chú" khi đang xem video → lưu timestamp + nội dung.
 * Click vào ghi chú → video nhảy đến đúng thời điểm đó.
 */
@Entity
@Table(name = "video_notes", indexes = {
        @Index(name = "idx_note_user_lesson", columnList = "user_id, lesson_id")
})
@Getter
@Setter
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
@ToString(onlyExplicitlyIncluded = true)
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class VideoNote {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @EqualsAndHashCode.Include
    @ToString.Include
    private Long id;

    // Thời điểm trong video (giây) — vd: 185 = 3:05
    @Column(nullable = false)
    private Integer timestampSeconds;

    // Nội dung ghi chú
    @NotBlank(message = "Nội dung ghi chú không được để trống")
    @Column(nullable = false, columnDefinition = "TEXT")
    private String content;

    @CreationTimestamp
    @Column(updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    private LocalDateTime updatedAt;

    // ── Relationships ──────────────────────────────────────────────────────

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "lesson_id", nullable = false)
    private Lesson lesson;

    // ── Helper ─────────────────────────────────────────────────────────────

    /** Chuyển seconds thành "mm:ss" để hiển thị trên UI */
    public String getTimestampFormatted() {
        int m = timestampSeconds / 60;
        int s = timestampSeconds % 60;
        return String.format("%02d:%02d", m, s);
    }
}