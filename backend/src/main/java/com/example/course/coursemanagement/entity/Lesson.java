package com.example.course.coursemanagement.entity;

import jakarta.persistence.*;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "lessons", indexes = {
        @Index(name = "idx_lesson_course",   columnList = "course_id"),
        @Index(name = "idx_lesson_section",  columnList = "section_id"),
        @Index(name = "idx_lesson_order",    columnList = "course_id, order_num")
})
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Getter
@Setter
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
@ToString(onlyExplicitlyIncluded = true)
public class Lesson {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @EqualsAndHashCode.Include
    @ToString.Include
    private Long id;

    @NotBlank(message = "Tiêu đề bài học không được để trống")
    @Column(nullable = false, length = 200)
    private String title;

    /** Nội dung rich-text (dùng cho Article, Assignment description) */
    @Column(columnDefinition = "TEXT")
    private String content;

    @Min(value = 1, message = "Thứ tự bài học phải >= 1")
    @Column(name = "order_num", nullable = false)
    private Integer orderNum = 1;

    /** Dùng cho loại VIDEO */
    @Column(name = "video_url", length = 500)
    private String videoUrl;

    @Column(name = "duration_seconds")
    private Integer durationSeconds;

    /**
     * Loại bài học: VIDEO | ARTICLE | QUIZ | ASSIGNMENT | CODING_EXERCISE
     * Dùng String thay vì @Enumerated để migrate dễ hơn.
     */
    @Column(name = "lesson_type", nullable = false, length = 30,
            columnDefinition = "VARCHAR(30) DEFAULT 'VIDEO'")
    @Builder.Default
    private String lessonType = "VIDEO";

    /**
     * Nội dung đề bài cho ASSIGNMENT (Markdown / plain text).
     * Khác với `content` (article body) — trường này chứa yêu cầu bài tập.
     */
    @Column(name = "assignment_content", columnDefinition = "TEXT")
    private String assignmentContent;

    /**
     * Thời gian làm bài (phút) — dùng cho ASSIGNMENT và CODING_EXERCISE.
     */
    @Column(name = "time_limit_minutes")
    private Integer timeLimitMinutes;

    /**
     * Ngôn ngữ lập trình — dùng cho CODING_EXERCISE.
     * VD: "java", "python", "javascript"
     */
    @Column(name = "coding_language", length = 50)
    private String codingLanguage;

    /**
     * Starter code — dùng cho CODING_EXERCISE.
     */
    @Column(name = "starter_code", columnDefinition = "TEXT")
    private String starterCode;

    /**
     * Tài liệu đính kèm — JSON array: [{"name":"slides.pdf","url":"https://...","type":"pdf"}]
     * Lưu dạng TEXT thay vì @ElementCollection để đơn giản.
     */
    @Column(name = "attachments", columnDefinition = "TEXT")
    private String attachments;

    @CreationTimestamp
    @Column(updatable = false)
    private LocalDateTime createdAt;

    // ─── Relationships ─────────────────────────────────────────────

    @JsonIgnore
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "course_id", nullable = false)
    private Course course;

    /**
     * Chương học chứa bài này.
     * ON DELETE SET NULL → xóa section không kéo theo lesson.
     */
    @JsonIgnore
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "section_id", foreignKey = @ForeignKey(
            name = "fk_lesson_section",
            foreignKeyDefinition = "FOREIGN KEY (section_id) REFERENCES sections(id) ON DELETE SET NULL"
    ))
    private Section section;

    @JsonIgnore
    @OneToOne(mappedBy = "lesson", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private Quiz quiz;
}