package com.example.course.coursemanagement.repository;

import com.example.course.coursemanagement.entity.Course;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CourseRepository extends JpaRepository<Course, Long> {

    // ── Method cũ — giữ nguyên ────────────────────────────────────────────
    List<Course> findByStatus(Course.CourseStatus status);
    List<Course> findByTitleContainingIgnoreCase(String keyword);

    @Query("SELECT c FROM Course c LEFT JOIN FETCH c.lessons WHERE c.id = :id")
    Optional<Course> findByIdWithLessons(@Param("id") Long id);

    List<Course> findByInstructor(String instructor);

    @Query("SELECT COUNT(e) FROM Enrollment e WHERE e.course.id = :courseId")
    Long countEnrollmentsByCourseId(@Param("courseId") Long courseId);

    // ── Pagination + Filter ───────────────────────────────────────────────

    /**
     * Tìm kiếm nâng cao với pagination.
     * Tất cả param optional — null = không filter theo field đó.
     * Pageable hỗ trợ sort: createdAt,desc | enrollCount,desc | price,asc ...
     */
    @Query("""
        SELECT c FROM Course c
        WHERE c.status = 'ACTIVE'
          AND (:keyword  IS NULL OR LOWER(c.title)       LIKE LOWER(CONCAT('%',:keyword,'%'))
                                 OR LOWER(c.description) LIKE LOWER(CONCAT('%',:keyword,'%'))
                                 OR LOWER(c.instructor)  LIKE LOWER(CONCAT('%',:keyword,'%')))
          AND (:category IS NULL OR c.category = :category)
          AND (:isFree   IS NULL OR c.isFree   = :isFree)
          AND (:priceMax IS NULL OR c.price   <= :priceMax)
          AND (:level    IS NULL OR c.level    = :level)
    """)
    Page<Course> findPagedActive(
            @Param("keyword")  String  keyword,
            @Param("category") String  category,
            @Param("isFree")   Boolean isFree,
            @Param("priceMax") Long    priceMax,
            @Param("level")    String  level,
            Pageable pageable
    );

    // Admin — tìm tất cả status có pagination
    @Query("""
        SELECT c FROM Course c
        WHERE (:keyword IS NULL OR LOWER(c.title) LIKE LOWER(CONCAT('%',:keyword,'%')))
          AND (:status  IS NULL OR c.status = :status)
    """)
    Page<Course> findPagedAll(
            @Param("keyword") String             keyword,
            @Param("status")  Course.CourseStatus status,
            Pageable pageable
    );

    // Danh sách category để FE render filter dropdown
    @Query("SELECT DISTINCT c.category FROM Course c WHERE c.category IS NOT NULL AND c.status = 'ACTIVE' ORDER BY c.category")
    List<String> findDistinctCategories();
}