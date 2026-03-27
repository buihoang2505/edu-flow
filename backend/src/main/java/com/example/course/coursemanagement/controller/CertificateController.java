package com.example.course.coursemanagement.controller;

import com.example.course.coursemanagement.dto.CertificateDTO;
import com.example.course.coursemanagement.service.CertificateService;
import jakarta.persistence.EntityNotFoundException;
import com.example.course.coursemanagement.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/certificates")
@RequiredArgsConstructor
public class CertificateController {

    private final CertificateService certService;
    private final UserRepository     userRepository;

    private Long resolveUserId(UserDetails principal) {
        return userRepository.findByUsername(principal.getUsername())
                .orElseThrow(() -> new EntityNotFoundException("User not found"))
                .getId();
    }

    // GET /api/certificates/my — JWT
    @GetMapping("/my")
    public ResponseEntity<List<CertificateDTO>> getMyCertificates(
            @AuthenticationPrincipal UserDetails principal) {
        Long userId = resolveUserId(principal);
        return ResponseEntity.ok(certService.getMyCertificates(userId));
    }

    // GET /api/certificates/course/{courseId} — JWT
    @GetMapping("/course/{courseId}")
    public ResponseEntity<CertificateDTO> getCertificateForCourse(
            @PathVariable Long courseId,
            @AuthenticationPrincipal UserDetails principal) {
        Long userId = resolveUserId(principal);
        CertificateDTO dto = certService.getCertificateForCourse(userId, courseId);
        if (dto == null) return ResponseEntity.noContent().build();
        return ResponseEntity.ok(dto);
    }

    // GET /api/certificates/eligibility?courseId= — JWT
    @GetMapping("/eligibility")
    public ResponseEntity<Map<String, Object>> checkEligibility(
            @RequestParam Long courseId,
            @AuthenticationPrincipal UserDetails principal) {
        Long userId = resolveUserId(principal);
        return ResponseEntity.ok(certService.checkEligibilityDetail(userId, courseId));
    }

    // POST /api/certificates/claim?courseId= — JWT
    @PostMapping("/claim")
    public ResponseEntity<?> claimCertificate(
            @RequestParam Long courseId,
            @AuthenticationPrincipal UserDetails principal) {
        try {
            Long userId = resolveUserId(principal);
            CertificateDTO dto = certService.tryIssueCertificate(userId, courseId);
            if (dto == null) {
                Map<String, Object> detail = certService.checkEligibilityDetail(userId, courseId);
                boolean allLessonsDone = Boolean.TRUE.equals(detail.get("allLessonsDone"));
                boolean allQuizPassed  = Boolean.TRUE.equals(detail.get("allQuizPassed"));
                String reason = !allLessonsDone
                        ? "Chua hoan thanh het bai hoc (" + detail.get("completedLessons")
                        + "/" + detail.get("totalLessons") + ")"
                        : !allQuizPassed
                        ? "Chua pass het quiz (" + detail.get("passedQuizzes")
                        + "/" + detail.get("totalQuizzes") + ")"
                        : "Diem trung binh quiz chua dat 50%";
                return ResponseEntity.badRequest().body(Map.of("error", reason));
            }
            return ResponseEntity.ok(dto);
        } catch (EntityNotFoundException e) {
            return ResponseEntity.notFound().build();
        }
    }

    // GET /api/certificates/verify/{code} — PUBLIC
    @GetMapping("/verify/{code}")
    public ResponseEntity<?> verifyCertificate(@PathVariable String code) {
        try {
            return ResponseEntity.ok(certService.getCertificateByCode(code));
        } catch (EntityNotFoundException e) {
            return ResponseEntity.notFound().build();
        }
    }

    // ── ADMIN endpoints ──────────────────────────────────────────────────────

    @GetMapping("/admin/all")
    public ResponseEntity<List<CertificateDTO>> getAllCertificates(
            @RequestParam(required = false) Long courseId) {
        return ResponseEntity.ok(certService.getAllCertificates(courseId));
    }

    @GetMapping("/admin/stats")
    public ResponseEntity<Map<String, Object>> getAdminStats() {
        return ResponseEntity.ok(certService.getAdminStats());
    }

    @DeleteMapping("/admin/{id}")
    public ResponseEntity<?> revokeCertificate(@PathVariable Long id) {
        try {
            certService.revokeCertificate(id);
            return ResponseEntity.ok(Map.of("message", "Đã thu hồi chứng chỉ"));
        } catch (EntityNotFoundException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("error", e.getMessage()));
        }
    }
}