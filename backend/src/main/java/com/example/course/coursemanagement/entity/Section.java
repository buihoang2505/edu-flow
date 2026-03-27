package com.example.course.coursemanagement.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Chương học (Section) – nhóm nhiều Lesson lại theo chủ đề.
 * Mỗi Course có nhiều Section; mỗi Section có nhiều Lesson.
 */
@Entity
@Table(name = "sections", indexes = {
        @Index(name = "idx_section_course", columnList = "course_id")
})
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Getter
@Setter
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
@ToString(onlyExplicitlyIncluded = true)
public class Section {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @EqualsAndHashCode.Include
    @ToString.Include
    private Long id;

    @NotBlank(message = "Tên chương không được để trống")
    @Column(nullable = false, length = 200)
    private String title;

    /** Thứ tự hiển thị trong khóa học */
    @Column(name = "order_num", nullable = false)
    private Integer orderNum = 1;

    @CreationTimestamp
    @Column(updatable = false)
    private LocalDateTime createdAt;

    // ─── Relationships ────────────────────────────────────────────

    @JsonIgnore
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "course_id", nullable = false)
    private Course course;

    /** Các bài học thuộc chương này, sắp theo orderNum */
    @JsonIgnore
    @OneToMany(mappedBy = "section", fetch = FetchType.LAZY)
    @OrderBy("orderNum ASC")
    private List<Lesson> lessons = new ArrayList<>();
}