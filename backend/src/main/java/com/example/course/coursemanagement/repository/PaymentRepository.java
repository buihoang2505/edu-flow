package com.example.course.coursemanagement.repository;

import com.example.course.coursemanagement.entity.Payment;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface PaymentRepository extends JpaRepository<Payment, Long> {

    Optional<Payment> findByTxnRef(String txnRef);

    // Pessimistic lock — tránh race condition khi user double-click confirm
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM Payment p WHERE p.txnRef = :txnRef")
    Optional<Payment> findByTxnRefWithLock(@Param("txnRef") String txnRef);

    boolean existsByUserIdAndCourseIdAndStatus(Long userId, Long courseId, Payment.PaymentStatus status);

    @Query("SELECT p FROM Payment p JOIN FETCH p.course JOIN FETCH p.user WHERE p.user.id = :userId ORDER BY p.createdAt DESC")
    List<Payment> findByUserIdWithDetails(@Param("userId") Long userId);

    @Query("SELECT p FROM Payment p JOIN FETCH p.course c JOIN FETCH p.user u ORDER BY p.createdAt DESC")
    List<Payment> findAllWithDetails();

    @Query("""
        SELECT p FROM Payment p
        JOIN FETCH p.course JOIN FETCH p.user
        WHERE p.course.id IN :courseIds
          AND p.status = :status
        ORDER BY p.paidAt DESC
        """)
    List<Payment> findConfirmedByCourseIds(@Param("courseIds") List<Long> courseIds,
                                           @Param("status") Payment.PaymentStatus status);

    default List<Payment> findSuccessByCourseIds(List<Long> courseIds) {
        return findConfirmedByCourseIds(courseIds, Payment.PaymentStatus.SUCCESS);
    }

    @Modifying
    @Query("DELETE FROM Payment p WHERE p.course.id = :courseId")
    void deleteByCourseId(@Param("courseId") Long courseId);
}