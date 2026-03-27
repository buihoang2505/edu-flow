package com.example.course.coursemanagement.controller;

import com.example.course.coursemanagement.dto.SectionDTO;
import com.example.course.coursemanagement.service.SectionService;
import jakarta.persistence.EntityNotFoundException;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/sections")
@RequiredArgsConstructor
public class SectionController {

    private final SectionService sectionService;

    /**
     * GET /api/sections/course/{courseId}
     * Public — FE CourseDetailView dùng để render sidebar phân chương.
     * Trả về danh sách chương kèm lessonCount.
     */
    @GetMapping("/course/{courseId}")
    public ResponseEntity<List<SectionDTO.Response>> getByCourse(@PathVariable Long courseId) {
        return ResponseEntity.ok(sectionService.getSectionsByCourse(courseId));
    }

    /**
     * POST /api/sections?courseId=1
     * Instructor / Admin — tạo chương mới.
     * Body: { "title": "Giới thiệu", "orderNum": 1 }
     */
    @PostMapping
    public ResponseEntity<?> create(
            @RequestParam Long courseId,
            @Valid @RequestBody SectionDTO.SaveRequest req) {
        try {
            return ResponseEntity.status(201).body(sectionService.createSection(courseId, req));
        } catch (EntityNotFoundException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    /**
     * PUT /api/sections/{id}
     * Instructor / Admin — sửa tên hoặc thứ tự chương.
     */
    @PutMapping("/{id}")
    public ResponseEntity<?> update(
            @PathVariable Long id,
            @Valid @RequestBody SectionDTO.SaveRequest req) {
        try {
            return ResponseEntity.ok(sectionService.updateSection(id, req));
        } catch (EntityNotFoundException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    /**
     * DELETE /api/sections/{id}
     * Instructor / Admin — xóa chương (lesson không bị xóa, chỉ bị bỏ khỏi chương).
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<?> delete(@PathVariable Long id) {
        try {
            sectionService.deleteSection(id);
            return ResponseEntity.ok(Map.of("message", "Đã xóa chương!"));
        } catch (EntityNotFoundException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }
}