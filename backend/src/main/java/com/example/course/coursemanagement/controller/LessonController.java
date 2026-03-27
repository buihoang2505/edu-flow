package com.example.course.coursemanagement.controller;

import com.example.course.coursemanagement.entity.Course;
import com.example.course.coursemanagement.entity.Lesson;
import com.example.course.coursemanagement.entity.Section;
import com.example.course.coursemanagement.repository.LessonRepository;
import com.example.course.coursemanagement.repository.SectionRepository;
import com.example.course.coursemanagement.service.CourseService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/lessons")
@RequiredArgsConstructor
public class LessonController {

    private final LessonRepository lessonRepository;
    private final SectionRepository sectionRepository;
    private final CourseService courseService;

    // GET /api/lessons/course/{courseId} – lấy bài học theo khóa học
    // Bao gồm sectionId để FE có thể nhóm theo chương
    @GetMapping("/course/{courseId}")
    public ResponseEntity<List<Map<String, Object>>> getLessonsByCourse(@PathVariable Long courseId) {
        List<Map<String, Object>> dtos = lessonRepository.findByCourseIdOrderByOrderNum(courseId)
                .stream()
                .map(l -> {
                    Map<String, Object> m = new java.util.LinkedHashMap<>();
                    m.put("id",                l.getId());
                    m.put("title",             l.getTitle());
                    m.put("content",           l.getContent()            != null ? l.getContent()            : "");
                    m.put("orderNum",          l.getOrderNum());
                    m.put("videoUrl",          l.getVideoUrl()           != null ? l.getVideoUrl()           : "");
                    m.put("durationSeconds",   l.getDurationSeconds()    != null ? l.getDurationSeconds()    : 0);
                    m.put("lessonType",        l.getLessonType()         != null ? l.getLessonType()         : "VIDEO");
                    m.put("assignmentContent", l.getAssignmentContent()  != null ? l.getAssignmentContent()  : "");
                    m.put("timeLimitMinutes",  l.getTimeLimitMinutes()   != null ? l.getTimeLimitMinutes()   : null);
                    m.put("codingLanguage",    l.getCodingLanguage()     != null ? l.getCodingLanguage()     : "");
                    m.put("starterCode",       l.getStarterCode()        != null ? l.getStarterCode()        : "");
                    m.put("createdAt",         l.getCreatedAt()          != null ? l.getCreatedAt().toString() : "");
                    // Section FK
                    m.put("sectionId",         l.getSection() != null ? l.getSection().getId() : null);
                    // Attachments — parse JSON string → list; return empty list if null
                    try {
                        String attJson = l.getAttachments();
                        if (attJson != null && !attJson.isBlank()) {
                            com.fasterxml.jackson.databind.ObjectMapper om = new com.fasterxml.jackson.databind.ObjectMapper();
                            m.put("attachments", om.readValue(attJson, java.util.List.class));
                        } else {
                            m.put("attachments", java.util.List.of());
                        }
                    } catch (Exception ex) {
                        m.put("attachments", java.util.List.of());
                    }
                    return m;
                })
                .collect(java.util.stream.Collectors.toList());
        return ResponseEntity.ok(dtos);
    }

    // GET /api/lessons/{id}
    @GetMapping("/{id}")
    public ResponseEntity<Lesson> getLessonById(@PathVariable Long id) {
        return ResponseEntity.ok(lessonRepository.findById(id)
                .orElseThrow(() -> new jakarta.persistence.EntityNotFoundException(
                        "Không tìm thấy bài học với id: " + id)));
    }

    // POST /api/lessons?courseId=1[&sectionId=2] – tạo bài học mới
    @PostMapping
    public ResponseEntity<Lesson> createLesson(
            @RequestParam Long courseId,
            @RequestParam(required = false) Long sectionId,
            @Valid @RequestBody Lesson lesson) {

        Course course = courseService.getCourseById(courseId);
        lesson.setCourse(course);

        if (sectionId != null) {
            Section section = sectionRepository.findById(sectionId)
                    .orElseThrow(() -> new jakarta.persistence.EntityNotFoundException(
                            "Không tìm thấy chương với id: " + sectionId));
            lesson.setSection(section);
        }

        return ResponseEntity.status(201).body(lessonRepository.save(lesson));
    }

    // PUT /api/lessons/{id}
    @PutMapping("/{id}")
    public ResponseEntity<Lesson> updateLesson(
            @PathVariable Long id,
            @RequestParam(required = false) Long sectionId,
            @RequestBody Lesson updated) {

        Lesson existing = lessonRepository.findById(id)
                .orElseThrow(() -> new jakarta.persistence.EntityNotFoundException(
                        "Không tìm thấy bài học với id: " + id));

        existing.setTitle(updated.getTitle());
        existing.setContent(updated.getContent());
        existing.setOrderNum(updated.getOrderNum());
        existing.setVideoUrl(updated.getVideoUrl());
        if (updated.getDurationSeconds()   != null) existing.setDurationSeconds(updated.getDurationSeconds());
        if (updated.getLessonType()        != null) existing.setLessonType(updated.getLessonType());
        if (updated.getAssignmentContent() != null) existing.setAssignmentContent(updated.getAssignmentContent());
        if (updated.getTimeLimitMinutes()  != null) existing.setTimeLimitMinutes(updated.getTimeLimitMinutes());
        if (updated.getCodingLanguage()    != null) existing.setCodingLanguage(updated.getCodingLanguage());
        if (updated.getStarterCode()       != null) existing.setStarterCode(updated.getStarterCode());
        if (updated.getAttachments()       != null) existing.setAttachments(updated.getAttachments());

        // Gán / bỏ section
        if (sectionId != null) {
            Section section = sectionRepository.findById(sectionId)
                    .orElseThrow(() -> new jakarta.persistence.EntityNotFoundException(
                            "Không tìm thấy chương với id: " + sectionId));
            existing.setSection(section);
        } else if (updated.getSection() == null) {
            // Nếu FE gửi sectionId=null rõ ràng → bỏ gán
            existing.setSection(null);
        }

        return ResponseEntity.ok(lessonRepository.save(existing));
    }

    // DELETE /api/lessons/{id}
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteLesson(@PathVariable Long id) {
        lessonRepository.deleteById(id);
        return ResponseEntity.noContent().build();
    }
}