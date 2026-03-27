package com.example.course.coursemanagement.repository;

import com.example.course.coursemanagement.entity.Section;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface SectionRepository extends JpaRepository<Section, Long> {

    /** Lấy tất cả chương của khóa học, sắp theo orderNum */
    @Query("SELECT s FROM Section s LEFT JOIN FETCH s.lessons WHERE s.course.id = :courseId ORDER BY s.orderNum")
    List<Section> findByCourseIdWithLessons(@Param("courseId") Long courseId);

    /** Đơn giản hơn – không fetch lessons (dùng khi không cần đếm) */
    List<Section> findByCourseIdOrderByOrderNum(Long courseId);

    /** Kiểm tra thứ tự trùng trong cùng khóa */
    boolean existsByCourseIdAndOrderNum(Long courseId, Integer orderNum);
}