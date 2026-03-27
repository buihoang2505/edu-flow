package com.example.course.coursemanagement.service;

import com.example.course.coursemanagement.entity.Role;
import com.example.course.coursemanagement.entity.User;
import com.example.course.coursemanagement.repository.*;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import java.util.UUID;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
@Slf4j
public class UserService {

    @Value("${app.frontend.url:http://localhost:5173}")
    private String frontendUrl;

    private final UserRepository  userRepository;
    private final PasswordEncoder passwordEncoder;
    private final EmailService    emailService;
    private final QuizAttemptRepository attemptRepository;
    private final LessonCompletionRepository completionRepository;
    private final CertificateRepository certificateRepository;
    private final NotificationRepository       notificationRepository;
    private final ReviewRepository               reviewRepository;
    private final GradeRepository                gradeRepository;
    private final EnrollmentRepository           enrollmentRepository;
    private final InstructorApplicationRepository appRepository;
    private final VideoNoteRepository              videoNoteRepository;
    private final LessonQuestionRepository         lessonQuestionRepository;
    private final QuestionReplyRepository          questionReplyRepository;
    private final RefreshTokenRepository           refreshTokenRepository;
    private final UserXPRepository                 userXpRepository;
    private final BadgeRepository                  badgeRepository;

    public User createUser(User user) {
        if (userRepository.existsByEmail(user.getEmail()))
            throw new IllegalArgumentException("Email đã được sử dụng!");
        if (userRepository.existsByUsername(user.getUsername()))
            throw new IllegalArgumentException("Username đã được sử dụng!");
        user.setPassword(passwordEncoder.encode(user.getPassword()));
        // Tạo verification token, chưa kích hoạt
        user.setEmailVerified(false);
        user.setVerificationToken(UUID.randomUUID().toString());
        User saved = userRepository.save(user);
        // Gửi email xác minh (không gửi welcome nữa — sẽ gửi sau khi verify)
        try {
            String link = frontendUrl + "/verify-email?token=" + saved.getVerificationToken();
            emailService.sendVerificationEmail(saved.getUsername(), saved.getEmail(), link);
        } catch (Exception e) {
            log.warn("Failed to send verification email: {}", e.getMessage());
        }
        return saved;
    }

    // ── Tạo user từ Google OAuth ──────────────────────────────────────────────
    // Hoàn toàn tách biệt với createUser() — không hash password, không gửi email.
    public User createGoogleUser(String googleId, String email, String displayName) {
        String baseUsername = email.split("@")[0].replaceAll("[^a-zA-Z0-9_]", "");
        String username = baseUsername;
        int suffix = 1;
        while (userRepository.existsByUsername(username)) {
            username = baseUsername + suffix++;
        }
        User user = User.builder()
                .googleId(googleId)
                .email(email)
                .username(username)
                .password(null)
                .role(Role.STUDENT)
                .build();
        return userRepository.save(user);
    }

    @Transactional(readOnly = true)
    public List<User> getAllUsers() { return userRepository.findAll(); }

    @Transactional(readOnly = true)
    public User getUserById(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Không tìm thấy user: " + id));
    }

    @Transactional(readOnly = true)
    public User getUserByUsername(String username) {
        return userRepository.findByUsername(username)
                .orElseThrow(() -> new EntityNotFoundException("Không tìm thấy user: " + username));
    }

    @Transactional(readOnly = true)
    public User getUserByEmail(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new EntityNotFoundException("Không tìm thấy user: " + email));
    }

    public User updateUser(Long id, User updatedUser) {
        User existing = getUserById(id);
        existing.setUsername(updatedUser.getUsername());
        existing.setEmail(updatedUser.getEmail());
        if (updatedUser.getPassword() != null && !updatedUser.getPassword().isBlank())
            existing.setPassword(passwordEncoder.encode(updatedUser.getPassword()));
        return userRepository.save(existing);
    }

    // ── Đổi role (chỉ dành cho STUDENT / INSTRUCTOR / BANNED) ──
    // ADMIN không được phép dùng endpoint này để trao quyền ADMIN
    public User changeRole(Long id, Role newRole) {
        User user = getUserById(id);

        // Không cho phép trao quyền ADMIN qua endpoint này
        if (newRole == Role.ADMIN)
            throw new IllegalArgumentException("Không thể trao quyền ADMIN qua endpoint này!");

        // ADMIN chỉ có thể hạ cấp qua downgradeAdmin()
        if (user.getRole() == Role.ADMIN)
            throw new IllegalStateException("Không thể thay đổi role của ADMIN! Dùng endpoint /downgrade.");

        user.setRole(newRole);
        log.info("Role changed: userId={} username={} → {}", id, user.getUsername(), newRole);
        return userRepository.save(user);
    }

    // ── Hạ cấp ADMIN → STUDENT (chức năng riêng, kiểm soát chặt) ──
    public User downgradeAdmin(Long id) {
        User user = getUserById(id);
        if (user.getRole() != Role.ADMIN)
            throw new IllegalStateException("User này không phải ADMIN!");

        // Bảo vệ ADMIN cuối cùng — không cho hạ cấp nếu chỉ còn 1
        long adminCount = userRepository.countByRole(Role.ADMIN);
        if (adminCount <= 1)
            throw new IllegalStateException("Không thể hạ cấp! Hệ thống phải có ít nhất 1 ADMIN.");

        user.setRole(Role.STUDENT);
        log.info("ADMIN downgraded to STUDENT: userId={} username={}", id, user.getUsername());
        return userRepository.save(user);
    }

    // ── Đổi username ──
    public User changeUsername(Long id, String newUsername) {
        User user = getUserById(id);
        if (user.getUsername().equals(newUsername)) return user; // không có gì thay đổi
        if (userRepository.existsByUsername(newUsername))
            throw new IllegalArgumentException("Tên đăng nhập \"" + newUsername + "\" đã được sử dụng!");
        String oldUsername = user.getUsername();
        user.setUsername(newUsername);
        User saved = userRepository.save(user);
        log.info("Username changed: userId={} {} → {}", id, oldUsername, newUsername);
        return saved;
    }

    // ── Ban user ──
    public User banUser(Long id) {
        User user = getUserById(id);
        if (user.getRole() == Role.ADMIN)
            throw new IllegalStateException("Không thể ban tài khoản ADMIN!");
        user.setRole(Role.BANNED);
        log.info("User BANNED: userId={} username={}", id, user.getUsername());
        return userRepository.save(user);
    }

    // ── Unban user → trả về STUDENT ──
    public User unbanUser(Long id) {
        User user = getUserById(id);
        if (user.getRole() != Role.BANNED)
            throw new IllegalStateException("User này không bị ban!");
        user.setRole(Role.STUDENT);
        log.info("User UNBANNED: userId={} username={}", id, user.getUsername());
        return userRepository.save(user);
    }

    public void deleteUser(Long id) {
        User user = getUserById(id);
        // Xóa theo thứ tự: child trước, parent sau

        // 1. Refresh tokens (phải xóa trước khi xóa user)
        refreshTokenRepository.deleteByUserId(id);

        // 2. Ghi chú video
        videoNoteRepository.deleteByUserId(id);

        // 3. Replies của câu hỏi — xóa trước LessonQuestion (cascade không đủ khi xóa qua query)
        lessonQuestionRepository.findByIdsWithDetails(
                        lessonQuestionRepository.findAllIds()
                ).stream()
                .filter(q -> q.getUser() != null && q.getUser().getId().equals(id))
                .flatMap(q -> q.getReplies().stream())
                .forEach(r -> questionReplyRepository.deleteById(r.getId()));

        // 4. Câu hỏi bài học của user này
        lessonQuestionRepository.findByIdsWithDetails(
                        lessonQuestionRepository.findAllIds()
                ).stream()
                .filter(q -> q.getUser() != null && q.getUser().getId().equals(id))
                .forEach(q -> lessonQuestionRepository.deleteById(q.getId()));

        // 5. Quiz attempts
        attemptRepository.deleteByUserId(id);

        // 6. Lesson completions
        completionRepository.deleteByUserId(id);

        // 7. Điểm số — Grade gắn với Enrollment, xóa trước enrollment
        gradeRepository.findByEnrollment_User_Id(id)
                .forEach(g -> gradeRepository.deleteById(g.getId()));

        // 8. Enrollment
        enrollmentRepository.deleteByUserId(id);

        // 9. Chứng chỉ và review
        certificateRepository.deleteByUserId(id);
        reviewRepository.deleteByUserId(id);

        // 10. Badge và XP
        badgeRepository.findByUserIdOrderByEarnedAtDesc(id)
                .forEach(b -> badgeRepository.deleteById(b.getId()));
        userXpRepository.findByUserId(id)
                .ifPresent(xp -> userXpRepository.deleteById(xp.getId()));

        // 11. Đơn giảng viên
        appRepository.deleteByUserId(id);

        // 12. Thông báo
        notificationRepository.deleteByUserId(id);

        // 13. Xóa user cuối cùng (Profile được cascade ALL từ User entity)
        userRepository.delete(user);
        log.info("Deleted user id={} username={}", id, user.getUsername());
    }
    // ── Đổi mật khẩu ──────────────────────────────────────────────────────
    public void changePassword(Long userId, String currentPassword, String newPassword) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new jakarta.persistence.EntityNotFoundException("Không tìm thấy user!"));
        if (user.getPassword() == null || user.getPassword().isBlank()) {
            throw new IllegalStateException("Tài khoản này đăng nhập bằng Google, không thể đổi mật khẩu!");
        }
        if (!passwordEncoder.matches(currentPassword, user.getPassword())) {
            throw new IllegalArgumentException("Mật khẩu hiện tại không đúng!");
        }
        if (newPassword == null || newPassword.length() < 8) {
            throw new IllegalArgumentException("Mật khẩu mới phải có ít nhất 8 ký tự!");
        }
        user.setPassword(passwordEncoder.encode(newPassword));
        userRepository.save(user);
        log.info("Password changed for userId={}", userId);
    }
    // ── Quên mật khẩu ─────────────────────────────────────────────────────

    /** Tạo reset token, lưu vào User, gửi email */
    public void forgotPassword(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Không tìm thấy tài khoản với email này!"));

        // Google-only account không có password
        if (user.getPassword() == null || user.getPassword().isBlank()) {
            throw new IllegalStateException(
                    "Tài khoản này đăng nhập bằng Google. Không thể reset mật khẩu!");
        }

        String token = UUID.randomUUID().toString();
        user.setResetToken(token);
        user.setResetTokenExpiry(java.time.LocalDateTime.now().plusHours(1));
        userRepository.save(user);

        // Gửi email reset
        String resetLink = frontendUrl + "/reset-password?token=" + token;
        emailService.sendPasswordReset(user.getUsername(), email, resetLink);
        log.info("Password reset token created for userId={}", user.getId());
    }

    /** Xác thực token và đặt mật khẩu mới */
    public void resetPassword(String token, String newPassword) {
        User user = userRepository.findByResetToken(token)
                .orElseThrow(() -> new IllegalArgumentException("Link reset không hợp lệ!"));

        if (user.getResetTokenExpiry() == null
                || user.getResetTokenExpiry().isBefore(java.time.LocalDateTime.now())) {
            throw new IllegalStateException("Link reset đã hết hạn (1 giờ). Vui lòng yêu cầu lại!");
        }

        if (newPassword == null || newPassword.length() < 8) {
            throw new IllegalArgumentException("Mật khẩu phải có ít nhất 8 ký tự!");
        }

        user.setPassword(passwordEncoder.encode(newPassword));
        user.setResetToken(null);
        user.setResetTokenExpiry(null);
        userRepository.save(user);
        log.info("Password reset success for userId={}", user.getId());
    }
    // ── Xác minh email ────────────────────────────────────────────────────
    public void verifyEmail(String token) {
        User user = userRepository.findByVerificationToken(token)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Link xác minh không hợp lệ hoặc đã được sử dụng!"));

        if (Boolean.TRUE.equals(user.getEmailVerified())) {
            throw new IllegalStateException("Email đã được xác minh trước đó!");
        }

        user.setEmailVerified(true);
        user.setVerificationToken(null);
        userRepository.save(user);

        // Gửi email chào mừng sau khi xác minh thành công
        try { emailService.sendWelcome(user.getUsername(), user.getEmail()); }
        catch (Exception e) { log.warn("Failed to send welcome email: {}", e.getMessage()); }
        log.info("Email verified for userId={}", user.getId());
    }

    /** Gửi lại email xác minh (nếu user chưa verify và request resend) */
    public void resendVerification(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy tài khoản!"));

        if (Boolean.TRUE.equals(user.getEmailVerified())) {
            throw new IllegalStateException("Email đã được xác minh rồi!");
        }

        // Tạo token mới
        user.setVerificationToken(UUID.randomUUID().toString());
        userRepository.save(user);

        String link = frontendUrl + "/verify-email?token=" + user.getVerificationToken();
        emailService.sendVerificationEmail(user.getUsername(), user.getEmail(), link);
        log.info("Resent verification email for userId={}", user.getId());
    }
}