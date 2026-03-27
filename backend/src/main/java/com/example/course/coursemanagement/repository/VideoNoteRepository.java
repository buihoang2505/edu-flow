package com.example.course.coursemanagement.repository;

import com.example.course.coursemanagement.entity.VideoNote;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface VideoNoteRepository extends JpaRepository<VideoNote, Long> {

    // Lấy tất cả ghi chú của user trong 1 lesson, sắp xếp theo timestamp
    @Query("SELECT n FROM VideoNote n WHERE n.user.id = :userId AND n.lesson.id = :lessonId ORDER BY n.timestampSeconds ASC")
    List<VideoNote> findByUserAndLesson(@Param("userId") Long userId, @Param("lessonId") Long lessonId);

    // Lấy 1 note cụ thể — dùng khi edit/delete (verify ownership)
    Optional<VideoNote> findByIdAndUserId(Long id, Long userId);

    // Xóa tất cả note khi user bị xóa
    @Modifying
    @Query("DELETE FROM VideoNote n WHERE n.user.id = :userId")
    void deleteByUserId(@Param("userId") Long userId);
}