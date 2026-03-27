package com.example.course.coursemanagement.controller;

import com.example.course.coursemanagement.dto.AuthResponse;
import com.example.course.coursemanagement.dto.LoginRequest;
import com.example.course.coursemanagement.dto.RegisterRequest;
import com.example.course.coursemanagement.entity.User;
import com.example.course.coursemanagement.security.JwtUtil;
import com.example.course.coursemanagement.service.UserService;
import jakarta.validation.Valid;
import com.example.course.coursemanagement.repository.UserRepository;
import com.example.course.coursemanagement.service.RefreshTokenService;
import com.example.course.coursemanagement.entity.RefreshToken;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.InternalAuthenticationServiceException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final UserService userService;
    private final AuthenticationManager authenticationManager;
    private final JwtUtil jwtUtil;
    private final UserDetailsService userDetailsService;
    private final UserRepository     userRepository;
    private final RefreshTokenService  refreshTokenService;

    // ====== ĐĂNG KÝ ======
    @PostMapping("/register")
    public ResponseEntity<AuthResponse> register(@Valid @RequestBody RegisterRequest request) {

        User newUser = User.builder()
                .username(request.getUsername())
                .email(request.getEmail())
                .password(request.getPassword()) // UserService sẽ hash
                .build();

        User savedUser = userService.createUser(newUser);

        // Không tạo JWT ngay — user cần xác minh email trước
        return ResponseEntity.ok(AuthResponse.builder()
                .id(savedUser.getId())
                .email(savedUser.getEmail())
                .username(savedUser.getUsername())
                .role(savedUser.getRole().name())
                .message("Đăng ký thành công! Vui lòng kiểm tra email để xác minh tài khoản.")
                .build());
    }

    // ====== ĐĂNG NHẬP BẰNG USERNAME ======
    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        try {
            // Xác thực username + password
            authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(
                            request.getUsername(),   // ← username, không phải email
                            request.getPassword()
                    )
            );
        } catch (DisabledException e) {
            if ("EMAIL_NOT_VERIFIED".equals(e.getMessage())) {
                return ResponseEntity.status(403).body(
                        AuthResponse.builder()
                                .error("EMAIL_NOT_VERIFIED")
                                .message("Email chưa được xác minh! Vui lòng kiểm tra hộp thư.")
                                .build()
                );
            }
            return ResponseEntity.status(403).body(
                    AuthResponse.builder()
                            .error("Account is banned")
                            .message("Tài khoản của bạn đã bị khóa bởi quản trị viên!")
                            .build()
            );
        } catch (InternalAuthenticationServiceException e) {
            // AuthenticationManager wrap DisabledException thành InternalAuthenticationServiceException
            Throwable cause = e.getCause();
            if (cause instanceof DisabledException && "EMAIL_NOT_VERIFIED".equals(cause.getMessage())) {
                return ResponseEntity.status(403).body(
                        AuthResponse.builder()
                                .error("EMAIL_NOT_VERIFIED")
                                .message("Email chưa được xác minh! Vui lòng kiểm tra hộp thư.")
                                .build()
                );
            }
            if (cause instanceof DisabledException) {
                return ResponseEntity.status(403).body(
                        AuthResponse.builder()
                                .error("Account is banned")
                                .message("Tài khoản của bạn đã bị khóa bởi quản trị viên!")
                                .build()
                );
            }
            return ResponseEntity.status(401).body(
                    AuthResponse.builder().message("Tên đăng nhập hoặc mật khẩu không đúng!").build()
            );
        } catch (BadCredentialsException e) {
            return ResponseEntity.status(401).body(
                    AuthResponse.builder().message("Tên đăng nhập hoặc mật khẩu không đúng!").build()
            );
        }

        // Load user và tạo JWT token
        UserDetails userDetails = userDetailsService.loadUserByUsername(request.getUsername());
        String token = jwtUtil.generateToken(userDetails);
        User user = userService.getUserByUsername(request.getUsername());

        // Lấy avatar từ profile nếu có
        String avatar = userRepository.findByIdWithProfile(user.getId())
                .map(u -> u.getProfile() != null ? u.getProfile().getAvatar() : null)
                .orElse(null);

        return ResponseEntity.ok(AuthResponse.builder()
                .token(token)
                .id(user.getId())
                .email(user.getEmail())
                .username(user.getUsername())
                .role(user.getRole().name())
                .avatar(avatar)
                .message("Đăng nhập thành công!")
                .build());
    }
    // ── Quên mật khẩu ────────────────────────────────────────────────────

    // POST /api/auth/forgot-password  body: { email }
    @PostMapping("/forgot-password")
    public ResponseEntity<?> forgotPassword(@RequestBody java.util.Map<String, String> body) {
        String email = body.getOrDefault("email", "").trim();
        if (email.isBlank()) {
            return ResponseEntity.badRequest().body(
                    java.util.Map.of("error", "Vui lòng nhập email!"));
        }
        try {
            userService.forgotPassword(email);
            return ResponseEntity.ok(java.util.Map.of(
                    "message", "Email hướng dẫn đặt lại mật khẩu đã được gửi!"));
        } catch (IllegalArgumentException | IllegalStateException e) {
            return ResponseEntity.badRequest().body(java.util.Map.of("error", e.getMessage()));
        }
    }

    // POST /api/auth/reset-password  body: { token, newPassword }
    @PostMapping("/reset-password")
    public ResponseEntity<?> resetPassword(@RequestBody java.util.Map<String, String> body) {
        String token       = body.getOrDefault("token", "");
        String newPassword = body.getOrDefault("newPassword", "");
        if (token.isBlank() || newPassword.isBlank()) {
            return ResponseEntity.badRequest().body(
                    java.util.Map.of("error", "Thiếu token hoặc mật khẩu mới!"));
        }
        try {
            userService.resetPassword(token, newPassword);
            return ResponseEntity.ok(java.util.Map.of("message", "Đặt lại mật khẩu thành công! Vui lòng đăng nhập."));
        } catch (IllegalArgumentException | IllegalStateException e) {
            return ResponseEntity.badRequest().body(java.util.Map.of("error", e.getMessage()));
        }
    }
    // POST /api/auth/verify-email  body: { token }
    @PostMapping("/verify-email")
    public ResponseEntity<?> verifyEmail(@RequestBody java.util.Map<String, String> body) {
        String token = body.getOrDefault("token", "").trim();
        if (token.isBlank()) {
            return ResponseEntity.badRequest()
                    .body(java.util.Map.of("error", "Thiếu token xác minh!"));
        }
        try {
            userService.verifyEmail(token);
            return ResponseEntity.ok(java.util.Map.of(
                    "message", "Xác minh email thành công! Bạn có thể đăng nhập ngay bây giờ."));
        } catch (IllegalArgumentException | IllegalStateException e) {
            return ResponseEntity.badRequest().body(java.util.Map.of("error", e.getMessage()));
        }
    }

    // POST /api/auth/resend-verification  body: { email }
    @PostMapping("/resend-verification")
    public ResponseEntity<?> resendVerification(@RequestBody java.util.Map<String, String> body) {
        String email = body.getOrDefault("email", "").trim();
        if (email.isBlank()) {
            return ResponseEntity.badRequest()
                    .body(java.util.Map.of("error", "Vui lòng nhập email!"));
        }
        try {
            userService.resendVerification(email);
            return ResponseEntity.ok(java.util.Map.of(
                    "message", "Email xác minh đã được gửi lại!"));
        } catch (IllegalArgumentException | IllegalStateException e) {
            return ResponseEntity.badRequest().body(java.util.Map.of("error", e.getMessage()));
        }
    }
    // POST /api/auth/refresh  body: { refreshToken }
    @PostMapping("/refresh")
    public ResponseEntity<?> refresh(@RequestBody java.util.Map<String, String> body) {
        String rt = body.getOrDefault("refreshToken", "");
        if (rt.isBlank()) {
            return ResponseEntity.badRequest()
                    .body(java.util.Map.of("error", "Thiếu refresh token!"));
        }
        try {
            com.example.course.coursemanagement.entity.User user =
                    refreshTokenService.validateAndGetUser(rt);
            UserDetails userDetails = userDetailsService.loadUserByUsername(user.getUsername());
            String newToken = jwtUtil.generateToken(userDetails);
            // Tạo refresh token mới (rotation)
            RefreshToken newRt = refreshTokenService.createForUser(user.getId());
            return ResponseEntity.ok(AuthResponse.builder()
                    .token(newToken)
                    .refreshToken(newRt.getToken())
                    .id(user.getId())
                    .email(user.getEmail())
                    .username(user.getUsername())
                    .role(user.getRole().name())
                    .message("Token đã được làm mới!")
                    .build());
        } catch (IllegalArgumentException | IllegalStateException e) {
            return ResponseEntity.status(401).body(java.util.Map.of("error", e.getMessage()));
        }
    }

    // POST /api/auth/logout — thu hồi refresh token
    @PostMapping("/logout")
    public ResponseEntity<?> logout(
            @org.springframework.security.core.annotation.AuthenticationPrincipal
            org.springframework.security.core.userdetails.UserDetails principal) {
        if (principal != null) {
            com.example.course.coursemanagement.entity.User user =
                    userRepository.findByUsername(principal.getUsername()).orElse(null);
            if (user != null) refreshTokenService.revokeByUserId(user.getId());
        }
        return ResponseEntity.ok(java.util.Map.of("message", "Đăng xuất thành công!"));
    }

}