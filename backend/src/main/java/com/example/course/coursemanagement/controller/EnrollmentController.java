package com.example.course.coursemanagement.controller;

import com.example.course.coursemanagement.dto.EnrollmentDTO;
import com.example.course.coursemanagement.entity.Enrollment;
import com.example.course.coursemanagement.entity.Role;
import com.example.course.coursemanagement.entity.User;
import com.example.course.coursemanagement.repository.UserRepository;
import com.example.course.coursemanagement.service.EnrollmentService;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/enrollments")
@RequiredArgsConstructor
public class EnrollmentController {

    private final EnrollmentService enrollmentService;
    private final UserRepository    userRepository;

    // POST /api/enrollments/enroll?courseId=2
    @PostMapping("/enroll")
    public ResponseEntity<?> enroll(@RequestParam Long courseId,
                                    @AuthenticationPrincipal UserDetails principal) {
        try {
            Long userId = resolveUserId(principal);
            Enrollment e = enrollmentService.enrollCourse(userId, courseId);
            return ResponseEntity.ok(EnrollmentDTO.from(e));
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest().body(Map.of("error", ex.getMessage()));
        }
    }

    // DELETE /api/enrollments/unenroll?courseId=2
    @DeleteMapping("/unenroll")
    public ResponseEntity<?> unenroll(@RequestParam Long courseId,
                                      @AuthenticationPrincipal UserDetails principal) {
        try {
            Long userId = resolveUserId(principal);
            enrollmentService.unenrollCourse(userId, courseId);
            return ResponseEntity.ok(Map.of("message", "Hủy đăng ký thành công"));
        } catch (Exception ex) {
            return ResponseEntity.badRequest().body(Map.of("error", ex.getMessage()));
        }
    }

    /**
     * GET /api/enrollments/user/{userId}
     *
     * FIX SECURITY: User chỉ được xem enrollment của chính mình.
     * Admin được xem của bất kỳ ai.
     * Trước đây: không check gì → user A xem được data của user B.
     */
    @GetMapping("/user/{userId}")
    public ResponseEntity<?> getUserEnrollments(
            @PathVariable Long userId,
            @AuthenticationPrincipal UserDetails principal) {

        User caller = resolveUser(principal);

        // Chỉ admin hoặc chính chủ mới được xem
        boolean isAdmin = caller.getRole() == Role.ADMIN;
        boolean isSelf  = caller.getId().equals(userId);

        if (!isAdmin && !isSelf) {
            return ResponseEntity.status(403)
                    .body(Map.of("error", "Bạn không có quyền xem thông tin này!"));
        }

        List<EnrollmentDTO> result = enrollmentService.getUserEnrollments(userId)
                .stream().map(EnrollmentDTO::from).collect(Collectors.toList());
        return ResponseEntity.ok(result);
    }

    /**
     * GET /api/enrollments/course/{courseId}
     * Chỉ admin và instructor mới được xem danh sách học viên của course.
     * Đã được bảo vệ bởi SecurityConfig (anyRequest().authenticated()),
     * nhưng thêm role check tường minh cho rõ ràng.
     */
    @GetMapping("/course/{courseId}")
    public ResponseEntity<?> getCourseEnrollments(
            @PathVariable Long courseId,
            @AuthenticationPrincipal UserDetails principal) {

        User caller = resolveUser(principal);
        boolean isAdminOrInstructor = caller.getRole() == Role.ADMIN
                || caller.getRole() == Role.INSTRUCTOR;

        if (!isAdminOrInstructor) {
            return ResponseEntity.status(403)
                    .body(Map.of("error", "Chỉ admin hoặc giảng viên mới có quyền xem!"));
        }

        List<EnrollmentDTO> result = enrollmentService.getCourseEnrollments(courseId)
                .stream().map(EnrollmentDTO::from).collect(Collectors.toList());
        return ResponseEntity.ok(result);
    }

    // ── Helpers ──────────────────────────────────────────────────────────────

    private Long resolveUserId(UserDetails principal) {
        return resolveUser(principal).getId();
    }

    private User resolveUser(UserDetails principal) {
        return userRepository.findByUsername(principal.getUsername())
                .orElseThrow(() -> new EntityNotFoundException("User not found"));
    }
}