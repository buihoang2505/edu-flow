package com.example.course.coursemanagement.controller;

import com.example.course.coursemanagement.dto.ReviewDTO;
import com.example.course.coursemanagement.repository.UserRepository;
import com.example.course.coursemanagement.service.ReviewService;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/reviews")
@RequiredArgsConstructor
public class ReviewController {

    private final ReviewService  reviewService;
    private final UserRepository userRepository;

    private Long resolveUserId(UserDetails principal) {
        return userRepository.findByUsername(principal.getUsername())
                .orElseThrow(() -> new EntityNotFoundException("User not found"))
                .getId();
    }

    // GET /api/reviews/course/{courseId} — public
    @GetMapping("/course/{courseId}")
    public ResponseEntity<List<ReviewDTO>> getByCourse(@PathVariable Long courseId) {
        return ResponseEntity.ok(reviewService.getByCourse(courseId));
    }

    // GET /api/reviews/course/{courseId}/stats — public
    @GetMapping("/course/{courseId}/stats")
    public ResponseEntity<Map<String, Object>> getStats(@PathVariable Long courseId) {
        return ResponseEntity.ok(reviewService.getStats(courseId));
    }

    // GET /api/reviews/my?courseId= — review của mình (JWT)
    @GetMapping("/my")
    public ResponseEntity<ReviewDTO> getMyReview(
            @RequestParam Long courseId,
            @AuthenticationPrincipal UserDetails principal) {
        Long userId = resolveUserId(principal);
        return ResponseEntity.ok(reviewService.getMyReview(userId, courseId));
    }

    // POST /api/reviews — tạo/cập nhật review (JWT)
    @PostMapping
    public ResponseEntity<?> upsert(
            @RequestBody Map<String, Object> body,
            @AuthenticationPrincipal UserDetails principal) {
        try {
            Long   userId   = resolveUserId(principal);
            Long   courseId = Long.parseLong(body.get("courseId").toString());
            int    rating   = Integer.parseInt(body.get("rating").toString());
            String comment  = body.get("comment") != null ? body.get("comment").toString() : null;
            return ResponseEntity.ok(reviewService.upsert(userId, courseId, rating, comment));
        } catch (IllegalArgumentException | IllegalStateException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    // DELETE /api/reviews/{id} — xóa review (JWT, chỉ chính chủ hoặc admin)
    @DeleteMapping("/{id}")
    public ResponseEntity<?> delete(
            @PathVariable Long id,
            @RequestParam(defaultValue = "false") boolean admin,
            @AuthenticationPrincipal UserDetails principal) {
        try {
            Long userId = resolveUserId(principal);
            reviewService.delete(id, userId, admin);
            return ResponseEntity.ok(Map.of("message", "Đã xóa review!"));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    // GET /api/reviews/admin/all
    @GetMapping("/admin/all")
    public ResponseEntity<List<ReviewDTO>> getAll() {
        return ResponseEntity.ok(reviewService.getAll());
    }
}