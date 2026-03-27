package com.example.course.coursemanagement.repository;

import com.example.course.coursemanagement.entity.QuizAttempt;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface QuizAttemptRepository extends JpaRepository<QuizAttempt, Long> {

    // Lấy lần làm gần nhất của user
    Optional<QuizAttempt> findFirstByQuizIdAndUserIdOrderByStartedAtDesc(
            Long quizId, Long userId);

    // Đếm số lần user đã làm quiz
    long countByQuizIdAndUserId(Long quizId, Long userId);

    // Tất cả lần làm của user với quiz này (dùng để tìm điểm cao nhất)
    List<QuizAttempt> findByQuizIdAndUserId(Long quizId, Long userId);

    // Tất cả lần làm của user với quiz này, sắp theo mới nhất
    List<QuizAttempt> findByQuizIdAndUserIdOrderByStartedAtDesc(Long quizId, Long userId);

    // Lấy attempt kèm answers + choices của từng câu hỏi (tránh lazy load StackOverflow)
    // Tách 2 query vì không thể JOIN FETCH 2 collection (answers + choices) cùng lúc
    @Query("SELECT a FROM QuizAttempt a " +
            "LEFT JOIN FETCH a.answers ans " +
            "LEFT JOIN FETCH ans.question q " +
            "LEFT JOIN FETCH ans.choice " +
            "WHERE a.id = :id")
    Optional<QuizAttempt> findByIdWithAnswers(@Param("id") Long id);

    // Query thứ 2: fetch choices của tất cả questions trong attempt — dùng kèm với findByIdWithAnswers
    @Query("SELECT DISTINCT q FROM Question q " +
            "LEFT JOIN FETCH q.choices " +
            "WHERE q.id IN (" +
            "  SELECT ans.question.id FROM AttemptAnswer ans WHERE ans.attempt.id = :attemptId" +
            ")")
    java.util.List<com.example.course.coursemanagement.entity.Question> findQuestionsWithChoicesByAttemptId(
            @Param("attemptId") Long attemptId);

    // Thống kê: lấy tất cả attempt của 1 quiz (admin)
    List<QuizAttempt> findByQuizId(Long quizId);

    // Kiểm tra user đã pass quiz chưa
    boolean existsByQuizIdAndUserIdAndPassedTrue(Long quizId, Long userId);

    // Lấy điểm cao nhất của từng quiz trong 1 course cho 1 user
    // Dùng để tính finalScore = TB(best scores) thuần quiz
    @Query("SELECT MAX(a.score) FROM QuizAttempt a " +
            "WHERE a.user.id = :userId " +
            "AND a.quiz.lesson.course.id = :courseId " +
            "GROUP BY a.quiz.id")
    List<Double> findBestScoresPerQuizByCourse(@Param("userId") Long userId,
                                               @Param("courseId") Long courseId);

    // Đếm số quiz trong 1 course có ít nhất 1 attempt của user
    @Query("SELECT COUNT(DISTINCT a.quiz.id) FROM QuizAttempt a " +
            "WHERE a.user.id = :userId " +
            "AND a.quiz.lesson.course.id = :courseId")
    long countDistinctQuizAttemptedByCourse(@Param("userId") Long userId,
                                            @Param("courseId") Long courseId);
    // Thêm method này vào QuizAttemptRepository.java (đã có sẵn)

    // Lấy lần làm có điểm cao nhất (dùng tính avg certificate)
    Optional<QuizAttempt> findFirstByQuizIdAndUserIdOrderByScoreDesc(Long quizId, Long userId);

    // Đếm số quiz đã PASS của user (badge QUIZ_MASTER)
    @Query("SELECT COUNT(a) FROM QuizAttempt a WHERE a.user.id = :userId AND a.passed = true")
    long countPassedByUserId(@Param("userId") Long userId);

    // Dùng khi xóa user — xóa toàn bộ attempt (AttemptAnswer cascade ALL từ attempt)
    @Modifying
    @Query("DELETE FROM QuizAttempt a WHERE a.user.id = :userId")
    void deleteByUserId(@Param("userId") Long userId);

    /** IDs của attempts thuộc user+course — dùng cho unenroll */
    @Query("SELECT a.id FROM QuizAttempt a WHERE a.user.id = :userId AND a.quiz.lesson.course.id = :courseId")
    List<Long> findAttemptIdsByUserAndCourse(@Param("userId") Long userId,
                                             @Param("courseId") Long courseId);
}