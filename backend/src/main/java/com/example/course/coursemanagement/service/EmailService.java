package com.example.course.coursemanagement.service;

import com.example.course.coursemanagement.entity.EmailQueue;
import com.example.course.coursemanagement.entity.EmailQueue.EmailType;
import com.example.course.coursemanagement.repository.EmailQueueRepository;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * EmailService — enqueue emails vào DB, gửi qua Gmail SMTP.
 * Không gửi trực tiếp — luôn đi qua queue để đảm bảo retry.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class EmailService {

    private final EmailQueueRepository emailQueueRepo;
    private final JavaMailSender       mailSender;

    @Value("${spring.mail.username}")
    private String fromEmail;

    @Value("${app.admin.email}")
    private String adminEmail;

    @Value("${app.admin.name:EduFlow Admin}")
    private String adminName;

    // ══════════════════════════════════════════════════════════
    //  ENQUEUE — thêm vào hàng đợi
    // ══════════════════════════════════════════════════════════

    @Transactional
    public void enqueue(String toEmail, String toName, String subject,
                        String htmlBody, EmailType type) {
        enqueue(toEmail, toName, subject, htmlBody, type, null);
    }

    @Transactional
    public void enqueue(String toEmail, String toName, String subject,
                        String htmlBody, EmailType type, LocalDateTime scheduledAt) {
        EmailQueue q = EmailQueue.builder()
                .toEmail(toEmail)
                .toName(toName)
                .subject(subject)
                .htmlBody(htmlBody)
                .emailType(type)
                .scheduledAt(scheduledAt)
                .build();
        emailQueueRepo.save(q);
        log.debug("Enqueued email [{}] to {}", type, toEmail);
    }

    // ══════════════════════════════════════════════════════════
    //  TRIGGERS — các event tạo email
    // ══════════════════════════════════════════════════════════

    /** Học viên đăng ký tài khoản */
    @Transactional
    public void sendWelcome(String username, String email) {
        enqueue(email, username,
                "🎉 Chào mừng " + username + " đến với EduFlow!",
                EmailTemplateBuilder.welcome(username, email),
                EmailType.WELCOME);

        // Notify admin
        enqueue(adminEmail, adminName,
                "👤 Học viên mới: " + username,
                EmailTemplateBuilder.adminNewUser(username, email,
                        emailQueueRepo.countByStatus(EmailQueue.Status.SENT)),
                EmailType.ADMIN_NEW_USER);
    }

    /** Học viên đăng ký khóa học */
    @Transactional
    public void sendEnrollment(String username, String email,
                               String courseTitle, String instructor) {
        enqueue(email, username,
                "📚 Đăng ký thành công: " + courseTitle,
                EmailTemplateBuilder.enrollment(username, courseTitle, instructor),
                EmailType.ENROLLMENT);
    }

    /** Chứng chỉ được cấp */
    @Transactional
    public void sendCertificate(String username, String email,
                                String courseTitle, String certCode,
                                int totalLessons, double avgScore) {
        String issuedDate = LocalDateTime.now()
                .format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));

        // Gửi cho học viên
        enqueue(email, username,
                "🏆 Chứng chỉ hoàn thành: " + courseTitle,
                EmailTemplateBuilder.certificate(
                        username, courseTitle, certCode,
                        totalLessons, avgScore, issuedDate),
                EmailType.CERTIFICATE);

        // Notify admin
        long totalCerts = emailQueueRepo.countByStatus(EmailQueue.Status.SENT);
        enqueue(adminEmail, adminName,
                "🏆 Chứng chỉ mới cấp cho: " + username,
                EmailTemplateBuilder.adminNewCert(username, courseTitle, certCode, totalCerts),
                EmailType.ADMIN_NEW_CERT);
    }

    /** Học viên hoàn thành khóa học (100% progress) */
    @Transactional
    public void sendCourseCompleted(String username, String email, String courseTitle) {
        // Notify admin
        enqueue(adminEmail, adminName,
                "✅ Hoàn thành khóa học: " + username + " - " + courseTitle,
                EmailTemplateBuilder.adminCourseCompleted(username, courseTitle),
                EmailType.ADMIN_COMPLETION);
    }

    /** Nhắc nhở học tập (gọi bởi Scheduler lúc 19:00) */
    @Transactional
    public void enqueueReminder(String username, String email,
                                String courseTitle, int progressPct) {
        LocalDateTime startOfDay = LocalDateTime.now().toLocalDate().atStartOfDay();
        // Tránh gửi 2 lần cùng ngày
        if (emailQueueRepo.hasReminderTodayFor(email, startOfDay)) {
            log.debug("Reminder already queued today for {}", email);
            return;
        }
        enqueue(email, username,
                "📖 Đừng quên học tập hôm nay, " + username + "!",
                EmailTemplateBuilder.reminder(username, courseTitle, progressPct),
                EmailType.REMINDER);
    }

    // ══════════════════════════════════════════════════════════
    //  SEND — gửi thực sự (gọi bởi Scheduler)
    // ══════════════════════════════════════════════════════════

    /**
     * Gửi 1 email từ queue.
     * Nếu thất bại → tăng retryCount, nếu hết retry → FAILED.
     */
    @Transactional
    public void sendOne(EmailQueue eq) {
        try {
            MimeMessage msg = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(msg, true, "UTF-8");

            helper.setFrom(fromEmail, "EduFlow Academy");
            helper.setTo(eq.getToEmail());
            helper.setSubject(eq.getSubject());
            helper.setText(eq.getHtmlBody(), true); // true = HTML

            mailSender.send(msg);

            // Thành công
            eq.setStatus(EmailQueue.Status.SENT);
            eq.setSentAt(LocalDateTime.now());
            eq.setLastError(null);
            emailQueueRepo.save(eq);

            log.info("✅ Email sent [{}] → {}", eq.getEmailType(), eq.getToEmail());

        } catch (Exception e) {
            int newRetry = eq.getRetryCount() + 1;
            eq.setRetryCount(newRetry);
            eq.setLastError(e.getMessage());

            if (eq.canRetry()) {
                // Retry sau: 2^retryCount phút (1, 2, 4, 8 phút)
                long backoffMinutes = (long) Math.pow(2, newRetry - 1);
                eq.setStatus(EmailQueue.Status.PENDING);
                eq.setScheduledAt(LocalDateTime.now().plusMinutes(backoffMinutes));
                log.warn("⚠️ Email failed [retry {}/{}] to {} — retry in {}m: {}",
                        newRetry, eq.getMaxRetries(), eq.getToEmail(),
                        backoffMinutes, e.getMessage());
            } else {
                eq.setStatus(EmailQueue.Status.FAILED);
                eq.setFailedAt(LocalDateTime.now());
                log.error("❌ Email permanently failed to {}: {}", eq.getToEmail(), e.getMessage());
            }
            emailQueueRepo.save(eq);
        }
    }
    @Transactional
    public void sendPasswordReset(String username, String email, String resetLink) {
        String html = String.format("""
            <div style="font-family:sans-serif;max-width:560px;margin:0 auto;padding:2rem">
              <h2 style="color:#2563eb">&#128272; &#272;&#7863;t l&#7841;i m&#7853;t kh&#7849;u EduFlow</h2>
              <p>Xin ch&#224;o <b>%s</b>,</p>
              <p>Ch&#250;ng t&#244;i nh&#7853;n &#273;&#432;&#7907;c y&#234;u c&#7847;u reset m&#7853;t kh&#7849;u cho t&#224;i kho&#7843;n c&#7911;a b&#7841;n.</p>
              <div style="margin:1.5rem 0">
                <a href="%s"
                   style="background:#2563eb;color:#fff;padding:.75rem 1.5rem;border-radius:8px;text-decoration:none;font-weight:700">
                  &#272;&#7863;t l&#7841;i m&#7853;t kh&#7849;u
                </a>
              </div>
              <p style="color:#64748b;font-size:.85rem">Link c&#243; hi&#7879;u l&#7921;c trong <b>1 gi&#7901;</b>.<br/>
              N&#7871;u b&#7841;n kh&#244;ng y&#234;u c&#7847;u, h&#227;y b&#7887; qua email n&#224;y.</p>
            </div>""", username, resetLink);
        enqueue(email, username, "Dat lai mat khau EduFlow", html, EmailType.GENERAL);
    }
    @Transactional
    public void sendVerificationEmail(String username, String email, String verifyLink) {
        String html = String.format("""
            <div style="font-family:sans-serif;max-width:560px;margin:0 auto;padding:2rem">
              <h2 style="color:#2563eb">&#9993;&#65039; X&#225;c minh email EduFlow</h2>
              <p>Xin ch&#224;o <b>%s</b>,</p>
              <p>C&#7843;m &#417;n b&#7841;n &#273;&#227; &#273;&#259;ng k&#253;! Vui l&#242;ng x&#225;c minh email &#273;&#7875; k&#237;ch ho&#7841;t t&#224;i kho&#7843;n.</p>
              <div style="margin:1.5rem 0">
                <a href="%s"
                   style="background:#2563eb;color:#fff;padding:.75rem 1.5rem;border-radius:8px;text-decoration:none;font-weight:700">
                  Xac minh email
                </a>
              </div>
              <p style="color:#64748b;font-size:.85rem">
                Link c&#243; hi&#7879;u l&#7921;c trong <b>24 gi&#7901;</b>.<br/>
                N&#7871;u b&#7841;n kh&#244;ng &#273;&#259;ng k&#253;, h&#227;y b&#7887; qua email n&#224;y.
              </p>
            </div>""", username, verifyLink);
        enqueue(email, username,
                "Xac minh email tai khoan EduFlow", html, EmailType.WELCOME);
    }

}