package com.example.course.coursemanagement.controller;

import com.example.course.coursemanagement.dto.AuthResponse;
import com.example.course.coursemanagement.dto.GoogleLoginRequest;
import com.example.course.coursemanagement.entity.User;
import com.example.course.coursemanagement.repository.UserRepository;
import com.example.course.coursemanagement.security.JwtUtil;
import com.example.course.coursemanagement.service.UserService;
import com.google.api.client.googleapis.auth.oauth2.GoogleIdToken;
import com.google.api.client.googleapis.auth.oauth2.GoogleIdToken.Payload;
import com.google.api.client.googleapis.auth.oauth2.GoogleIdTokenVerifier;
import com.google.api.client.http.javanet.NetHttpTransport;
import com.google.api.client.json.gson.GsonFactory;
import jakarta.annotation.PostConstruct;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.web.bind.annotation.*;

import java.util.Collections;
import java.util.Optional;

/**
 * Xử lý đăng nhập / đăng ký bằng Google OAuth2.
 *
 * Strategy: Frontend-driven (Implicit flow)
 *   1. FE dùng Google Identity Services (GSI) lấy ID Token.
 *   2. FE gửi idToken lên endpoint này.
 *   3. BE verify token với Google, tìm hoặc tạo user.
 *   4. BE trả JWT theo format giống login thường → FE dùng authStore.login() như bình thường.
 *
 * Không thay đổi bất kỳ code nào trong AuthController, UserService cũ.
 */
@Slf4j
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class GoogleAuthController {

    private final UserService         userService;
    private final UserRepository      userRepository;
    private final JwtUtil             jwtUtil;
    private final UserDetailsService  userDetailsService;

    @Value("${google.client-id}")
    private String googleClientId;

    private GoogleIdTokenVerifier verifier;

    @PostConstruct
    public void initVerifier() {
        verifier = new GoogleIdTokenVerifier.Builder(
                new NetHttpTransport(),
                GsonFactory.getDefaultInstance()
        )
                .setAudience(Collections.singletonList(googleClientId))
                .build();
    }

    /**
     * POST /api/auth/google
     * Body: { "idToken": "<Google ID Token từ GSI>" }
     *
     * Đã được permitAll() vì nằm trong /api/auth/** — không cần sửa SecurityConfig.
     */
    @PostMapping("/google")
    public ResponseEntity<AuthResponse> googleLogin(@Valid @RequestBody GoogleLoginRequest request) {

        // ── 1. Verify ID Token với Google ──────────────────────────────────────
        GoogleIdToken idToken;
        try {
            idToken = verifier.verify(request.getIdToken());
        } catch (Exception e) {
            log.warn("Google token verification failed: {}", e.getMessage());
            return ResponseEntity.status(401).body(
                    AuthResponse.builder().message("Token Google không hợp lệ!").build()
            );
        }

        if (idToken == null) {
            return ResponseEntity.status(401).body(
                    AuthResponse.builder().message("Không thể xác minh token Google!").build()
            );
        }

        // ── 2. Lấy thông tin từ Google payload ────────────────────────────────
        Payload payload    = idToken.getPayload();
        String  googleId   = payload.getSubject();             // unique Google user ID
        String  email      = payload.getEmail();
        String  name       = (String) payload.get("name");     // display name
        String  picture    = (String) payload.get("picture");  // avatar URL

        log.info("Google OAuth: googleId={} email={}", googleId, email);

        // ── 3. Tìm user theo googleId, hoặc email (user đã đăng ký thường) ───
        User user = findExistingUser(googleId, email);

        // ── 3b. Chưa đăng ký → báo lỗi, không tự tạo ────────────────────────
        if (user == null) {
            return ResponseEntity.status(404).body(
                    AuthResponse.builder()
                            .error("ACCOUNT_NOT_FOUND")
                            .message("Tài khoản Google này chưa được đăng ký. Vui lòng đăng ký trước!")
                            .build()
            );
        }

        // ── 4. Nếu user bị ban ────────────────────────────────────────────────
        if (user.getRole().name().equals("BANNED")) {
            return ResponseEntity.status(403).body(
                    AuthResponse.builder()
                            .error("Account is banned")
                            .message("Tài khoản của bạn đã bị khóa!")
                            .build()
            );
        }

        // ── 5. Tạo JWT giống hệt flow login thường ───────────────────────────
        UserDetails userDetails = userDetailsService.loadUserByUsername(user.getUsername());
        String jwt = jwtUtil.generateToken(userDetails);

        // Lấy avatar: ưu tiên từ profile DB, fallback về Google picture
        String avatar = userRepository.findByIdWithProfile(user.getId())
                .map(u -> {
                    if (u.getProfile() != null && u.getProfile().getAvatar() != null) {
                        return u.getProfile().getAvatar();
                    }
                    return picture;
                })
                .orElse(picture);

        return ResponseEntity.ok(AuthResponse.builder()
                .token(jwt)
                .id(user.getId())
                .email(user.getEmail())
                .username(user.getUsername())
                .role(user.getRole().name())
                .avatar(avatar)
                .message("Đăng nhập thành công!")
                .build());
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Private helpers
    // ─────────────────────────────────────────────────────────────────────────

    /**
     * Chỉ tìm user hiện có theo googleId hoặc email.
     * Không tự tạo user mới — trả null nếu chưa đăng ký.
     */
    private User findExistingUser(String googleId, String email) {

        // a) Tìm theo googleId
        Optional<User> byGoogleId = userRepository.findByGoogleId(googleId);
        if (byGoogleId.isPresent()) {
            return byGoogleId.get();
        }

        // b) Tìm theo email — user đã đăng ký bằng form thường
        Optional<User> byEmail = userRepository.findByEmail(email);
        if (byEmail.isPresent()) {
            User existing = byEmail.get();
            // Liên kết googleId vào tài khoản cũ (chỉ làm 1 lần)
            existing.setGoogleId(googleId);
            userRepository.save(existing);
            log.info("Linked googleId to existing user: username={}", existing.getUsername());
            return existing;
        }

        // Chưa đăng ký → trả null
        return null;
    }
}