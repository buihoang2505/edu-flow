package com.example.course.coursemanagement.controller;

import com.example.course.coursemanagement.dto.VideoNoteDTO;
import com.example.course.coursemanagement.repository.UserRepository;
import com.example.course.coursemanagement.service.VideoNoteService;
import jakarta.persistence.EntityNotFoundException;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/video-notes")
@RequiredArgsConstructor
public class VideoNoteController {

    private final VideoNoteService noteService;
    private final UserRepository   userRepository;

    /**
     * GET /api/video-notes?lessonId=X
     * Lấy tất cả ghi chú của user trong 1 lesson, sắp xếp theo timestamp.
     */
    @GetMapping
    public ResponseEntity<List<VideoNoteDTO.Response>> getNotes(
            @RequestParam Long lessonId,
            @AuthenticationPrincipal UserDetails principal) {
        Long userId = resolveUserId(principal);
        return ResponseEntity.ok(noteService.getNotes(userId, lessonId));
    }

    /**
     * POST /api/video-notes
     * Tạo ghi chú mới tại timestamp hiện tại.
     * Body: { "lessonId": 1, "timestampSeconds": 185, "content": "..." }
     */
    @PostMapping
    public ResponseEntity<?> createNote(
            @Valid @RequestBody VideoNoteDTO.SaveRequest req,
            @AuthenticationPrincipal UserDetails principal) {
        try {
            Long userId = resolveUserId(principal);
            return ResponseEntity.ok(noteService.createNote(userId, req));
        } catch (EntityNotFoundException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    /**
     * PUT /api/video-notes/{id}
     * Sửa nội dung ghi chú (chỉ chủ sở hữu).
     */
    @PutMapping("/{id}")
    public ResponseEntity<?> updateNote(
            @PathVariable Long id,
            @Valid @RequestBody VideoNoteDTO.SaveRequest req,
            @AuthenticationPrincipal UserDetails principal) {
        try {
            Long userId = resolveUserId(principal);
            return ResponseEntity.ok(noteService.updateNote(userId, id, req));
        } catch (EntityNotFoundException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    /**
     * DELETE /api/video-notes/{id}
     * Xóa ghi chú (chỉ chủ sở hữu).
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteNote(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetails principal) {
        try {
            Long userId = resolveUserId(principal);
            noteService.deleteNote(userId, id);
            return ResponseEntity.ok(Map.of("message", "Đã xóa ghi chú!"));
        } catch (EntityNotFoundException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    private Long resolveUserId(UserDetails principal) {
        return userRepository.findByUsername(principal.getUsername())
                .orElseThrow(() -> new EntityNotFoundException("User not found"))
                .getId();
    }
}