package com.example.course.coursemanagement.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

// ===== RESPONSE: Trả về sau login/register =====
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AuthResponse {
    private Long   id;        // ← cần thiết để frontend gọi API theo userId
    private String token;
    private String email;
    private String username;
    private String role;
    private String message;
    private String error;   // dùng cho các trường hợp lỗi (ban, invalid token...)
    private String avatar;  // URL avatar từ profile
    private String refreshToken; // Refresh token (30 ngày)
}