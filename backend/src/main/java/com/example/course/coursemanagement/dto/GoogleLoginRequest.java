package com.example.course.coursemanagement.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * DTO nhận Google ID Token từ frontend.
 * Frontend lấy token này từ Google Identity Services (GSI) sau khi user xác thực.
 */
@Data
public class GoogleLoginRequest {

    @NotBlank(message = "ID Token không được để trống")
    private String idToken;
}