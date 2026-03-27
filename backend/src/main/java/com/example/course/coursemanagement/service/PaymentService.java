package com.example.course.coursemanagement.service;

import com.example.course.coursemanagement.entity.*;
import com.example.course.coursemanagement.payment.VNPayUtil;
import com.example.course.coursemanagement.repository.*;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class PaymentService {

    private final PaymentRepository    paymentRepo;
    private final CourseRepository     courseRepo;
    private final UserRepository       userRepo;
    private final EnrollmentRepository enrollmentRepo;
    private final NotificationService  notificationService;
    private final EmailService         emailService;

    @Value("${vnpay.hash-secret:}")
    private String hashSecret;

    // ════════════════════════════════════════════════════════════════════════
    //  TẠO PAYMENT
    // ════════════════════════════════════════════════════════════════════════

    /**
     * Tạo mock payment — lưu DB với status PENDING.
     * txnRef random bằng VNPayUtil.generateTxnRef() — không đoán được.
     */
    public Map<String, Object> createPayment(Long userId, Long courseId, String ipAddr) throws Exception {
        Course course = courseRepo.findById(courseId)
                .orElseThrow(() -> new EntityNotFoundException("Không tìm thấy khóa học!"));

        if (enrollmentRepo.existsByUserIdAndCourseId(userId, courseId))
            throw new IllegalStateException("Bạn đã đăng ký khóa học này rồi!");

        boolean courseIsFree = (course.getPrice() == null || course.getPrice() == 0);
        if (courseIsFree)
            throw new IllegalStateException("Khóa học này miễn phí, vui lòng đăng ký trực tiếp!");

        User user = userRepo.findById(userId)
                .orElseThrow(() -> new EntityNotFoundException("Không tìm thấy user!"));

        String txnRef = VNPayUtil.generateTxnRef();

        paymentRepo.save(Payment.builder()
                .txnRef(txnRef)
                .amount(course.getPrice())
                .user(user)
                .course(course)
                .description("Thanh toán khóa học: " + course.getTitle())
                .build());

        log.info("[MockPayment] Created txnRef={} userId={} courseId={}", txnRef, userId, courseId);

        return Map.of(
                "txnRef",      txnRef,
                "amount",      course.getPrice(),
                "courseId",    course.getId(),
                "courseTitle", course.getTitle(),
                "mock",        true
        );
    }

    // ════════════════════════════════════════════════════════════════════════
    //  XÁC NHẬN PAYMENT — BẢO MẬT
    // ════════════════════════════════════════════════════════════════════════

    /**
     * Bảo mật so với version cũ:
     *   1. txnRef phải tồn tại trong DB
     *   2. txnRef phải thuộc đúng userId đang login
     *   3. Pessimistic lock tránh double-click
     *   4. Chỉ confirm khi status = PENDING
     */
    public Map<String, Object> confirmMockPayment(String txnRef, Long requestUserId) {
        Payment payment = paymentRepo.findByTxnRefWithLock(txnRef)
                .orElseThrow(() -> new EntityNotFoundException("Không tìm thấy giao dịch!"));

        // Verify ownership
        if (!payment.getUser().getId().equals(requestUserId))
            throw new IllegalStateException("Giao dịch không thuộc về tài khoản này!");

        if (payment.getStatus() == Payment.PaymentStatus.SUCCESS)
            return Map.of("success", true, "courseId", payment.getCourse().getId());

        if (payment.getStatus() != Payment.PaymentStatus.PENDING)
            throw new IllegalStateException("Giao dịch không ở trạng thái hợp lệ!");

        payment.setStatus(Payment.PaymentStatus.SUCCESS);
        payment.setPaidAt(LocalDateTime.now());
        payment.setVnpResponseCode("00");
        paymentRepo.save(payment);

        if (!enrollmentRepo.existsByUserIdAndCourseId(
                payment.getUser().getId(), payment.getCourse().getId())) {
            enrollmentRepo.save(Enrollment.builder()
                    .user(payment.getUser())
                    .course(payment.getCourse())
                    .status(Enrollment.EnrollmentStatus.ACTIVE)
                    .build());
        }

        notificationService.create(payment.getUser().getId(), Notification.Type.SYSTEM,
                "Thanh toán thành công!",
                "Bạn đã đăng ký: " + payment.getCourse().getTitle(),
                "/courses/" + payment.getCourse().getId());

        try {
            emailService.sendEnrollment(payment.getUser().getUsername(),
                    payment.getUser().getEmail(), payment.getCourse().getTitle(),
                    payment.getCourse().getInstructor() != null
                            ? payment.getCourse().getInstructor() : "EduFlow Academy");
        } catch (Exception e) {
            log.warn("[MockPayment] Email failed: {}", e.getMessage());
        }

        log.info("[MockPayment] CONFIRMED txnRef={} userId={} courseId={}",
                txnRef, requestUserId, payment.getCourse().getId());

        return Map.of("success", true, "courseId", payment.getCourse().getId());
    }

    // ════════════════════════════════════════════════════════════════════════
    //  VNPay callback — giữ lại cho khi có merchant thật
    // ════════════════════════════════════════════════════════════════════════
    public Map<String, Object> handleCallback(Map<String, String> params) throws Exception {
        if (!VNPayUtil.verifyIpn(params, hashSecret)) {
            log.warn("[VNPay] Invalid signature: {}", params);
            return Map.of("success", false, "message", "Chữ ký không hợp lệ!");
        }
        String txnRef       = params.get("vnp_TxnRef");
        String responseCode = params.get("vnp_ResponseCode");
        String transactionNo = params.getOrDefault("vnp_TransactionNo", "");
        Payment payment = paymentRepo.findByTxnRef(txnRef)
                .orElseThrow(() -> new EntityNotFoundException("Không tìm thấy giao dịch: " + txnRef));
        if (payment.getStatus() == Payment.PaymentStatus.SUCCESS)
            return Map.of("success", true, "courseId", payment.getCourse().getId());
        payment.setVnpResponseCode(responseCode);
        payment.setVnpTransactionNo(transactionNo);
        if ("00".equals(responseCode)) {
            payment.setStatus(Payment.PaymentStatus.SUCCESS);
            payment.setPaidAt(LocalDateTime.now());
            paymentRepo.save(payment);
            if (!enrollmentRepo.existsByUserIdAndCourseId(
                    payment.getUser().getId(), payment.getCourse().getId())) {
                enrollmentRepo.save(Enrollment.builder()
                        .user(payment.getUser()).course(payment.getCourse())
                        .status(Enrollment.EnrollmentStatus.ACTIVE).build());
            }
            notificationService.create(payment.getUser().getId(), Notification.Type.SYSTEM,
                    "Thanh toán thành công!", "Bạn đã đăng ký: " + payment.getCourse().getTitle(),
                    "/courses/" + payment.getCourse().getId());
            return Map.of("success", true, "courseId", payment.getCourse().getId());
        } else {
            payment.setStatus(Payment.PaymentStatus.FAILED);
            paymentRepo.save(payment);
            return Map.of("success", false, "message", "Thanh toán thất bại, mã lỗi: " + responseCode);
        }
    }

    // ════════════════════════════════════════════════════════════════════════
    //  QUERY
    // ════════════════════════════════════════════════════════════════════════
    @Transactional(readOnly = true)
    public List<Map<String, Object>> getMyPayments(Long userId) {
        return paymentRepo.findByUserIdWithDetails(userId).stream().map(this::toMap).toList();
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> getAllPayments() {
        return paymentRepo.findAllWithDetails().stream().map(this::toMap).toList();
    }

    private Map<String, Object> toMap(Payment p) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id",          p.getId());
        m.put("txnRef",      p.getTxnRef());
        m.put("amount",      p.getAmount());
        m.put("status",      p.getStatus().name());
        m.put("description", p.getDescription());
        m.put("createdAt",   p.getCreatedAt() != null ? p.getCreatedAt().toString() : null);
        m.put("paidAt",      p.getPaidAt()    != null ? p.getPaidAt().toString()    : null);
        m.put("courseId",    p.getCourse().getId());
        m.put("courseTitle", p.getCourse().getTitle());
        m.put("userId",      p.getUser().getId());
        m.put("username",    p.getUser().getUsername());
        return m;
    }
}