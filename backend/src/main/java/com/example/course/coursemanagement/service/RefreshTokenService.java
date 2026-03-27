package com.example.course.coursemanagement.service;

import com.example.course.coursemanagement.entity.RefreshToken;
import com.example.course.coursemanagement.entity.User;
import com.example.course.coursemanagement.repository.RefreshTokenRepository;
import com.example.course.coursemanagement.repository.UserRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class RefreshTokenService {

    private final RefreshTokenRepository refreshTokenRepo;
    private final UserRepository         userRepository;

    // Refresh token tồn tại 30 ngày
    private static final long REFRESH_EXPIRY_DAYS = 30;

    /** Tạo refresh token mới cho user, xoá token cũ của user đó */
    @Transactional
    public RefreshToken createForUser(Long userId) {
        // Xoá token cũ để tránh tích lũy
        refreshTokenRepo.deleteByUserId(userId);

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new EntityNotFoundException("User not found"));

        RefreshToken rt = RefreshToken.builder()
                .token(UUID.randomUUID().toString())
                .user(user)
                .expiresAt(LocalDateTime.now().plusDays(REFRESH_EXPIRY_DAYS))
                .revoked(false)
                .build();

        return refreshTokenRepo.save(rt);
    }

    /** Xác thực refresh token, trả về User nếu hợp lệ */
    @Transactional
    public User validateAndGetUser(String token) {
        RefreshToken rt = refreshTokenRepo.findByToken(token)
                .orElseThrow(() -> new IllegalArgumentException("Refresh token không hợp lệ!"));

        if (!rt.isValid()) {
            refreshTokenRepo.delete(rt);
            throw new IllegalStateException("Refresh token đã hết hạn hoặc bị thu hồi!");
        }

        return rt.getUser();
    }

    /** Thu hồi refresh token (khi logout) */
    @Transactional
    public void revokeByUserId(Long userId) {
        refreshTokenRepo.deleteByUserId(userId);
    }

    /** Dọn dẹp token hết hạn mỗi ngày lúc 3 giờ sáng */
    @Scheduled(cron = "0 0 3 * * *")
    @Transactional
    public void cleanupExpired() {
        refreshTokenRepo.deleteExpiredAndRevoked();
    }
}