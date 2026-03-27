package com.example.course.coursemanagement.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "courses")
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Getter
@Setter
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
@ToString(onlyExplicitlyIncluded = true)
public class Course {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @EqualsAndHashCode.Include
    @ToString.Include
    private Long id;

    @NotBlank(message = "Tên khóa học không được để trống")
    @Size(max = 200, message = "Tên khóa học không được quá 200 ký tự")
    @Column(nullable = false, length = 200)
    private String title;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Min(value = 1, message = "Số tín chỉ phải ít nhất là 1")
    private Integer credits;

    @Column(length = 100)
    private String instructor;

    private String category;
    private String thumbnail;
    private String level;          // BEGINNER, INTERMEDIATE, ADVANCED

    @Column(name = "total_hours")
    private Double totalHours;

    @Column(name = "avg_rating")
    private Double avgRating;

    @Column(name = "enroll_count", columnDefinition = "INT DEFAULT 0")
    private Integer enrollCount = 0;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private CourseStatus status = CourseStatus.ACTIVE;

    @Column(name = "price", columnDefinition = "BIGINT DEFAULT 0")
    private Long price = 0L;

    @Column(name = "is_free", nullable = false, columnDefinition = "TINYINT(1) DEFAULT 1")
    private Boolean isFree = true;

    @CreationTimestamp
    @Column(updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    private LocalDateTime updatedAt;

    // ─── Relationships ─────────────────────────────────────────────

    @JsonIgnore
    @OneToMany(mappedBy = "course", cascade = CascadeType.ALL, fetch = FetchType.LAZY, orphanRemoval = true)
    @OrderBy("orderNum ASC")
    private List<Lesson> lessons = new ArrayList<>();

    /** Các chương học thuộc khóa học, sắp theo orderNum */
    @JsonIgnore
    @OneToMany(mappedBy = "course", cascade = CascadeType.ALL, fetch = FetchType.LAZY, orphanRemoval = true)
    @OrderBy("orderNum ASC")
    private List<Section> sections = new ArrayList<>();

    @JsonIgnore
    @OneToMany(mappedBy = "course", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    private List<Enrollment> enrollments = new ArrayList<>();

    @PrePersist
    @PreUpdate
    public void syncIsFree() {
        this.isFree = (this.price == null || this.price == 0L);
    }

    public enum CourseStatus {
        ACTIVE, INACTIVE, DRAFT
    }
}