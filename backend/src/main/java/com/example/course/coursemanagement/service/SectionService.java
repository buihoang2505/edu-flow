package com.example.course.coursemanagement.service;

import com.example.course.coursemanagement.dto.SectionDTO;
import com.example.course.coursemanagement.entity.Course;
import com.example.course.coursemanagement.entity.Section;
import com.example.course.coursemanagement.repository.CourseRepository;
import com.example.course.coursemanagement.repository.SectionRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class SectionService {

    private final SectionRepository sectionRepository;
    private final CourseRepository  courseRepository;

    // ── Lấy tất cả chương của khóa học ────────────────────────────────────
    @Transactional(readOnly = true)
    public List<SectionDTO.Response> getSectionsByCourse(Long courseId) {
        return sectionRepository.findByCourseIdWithLessons(courseId)
                .stream()
                .map(SectionDTO.Response::from)
                .toList();
    }

    // ── Tạo chương mới ─────────────────────────────────────────────────────
    public SectionDTO.Response createSection(Long courseId, SectionDTO.SaveRequest req) {
        Course course = courseRepository.findById(courseId)
                .orElseThrow(() -> new EntityNotFoundException("Không tìm thấy khóa học: " + courseId));

        Section section = Section.builder()
                .course(course)
                .title(req.getTitle().trim())
                .orderNum(req.getOrderNum() != null ? req.getOrderNum() : nextOrderNum(courseId))
                .build();

        Section saved = sectionRepository.save(section);
        log.info("Section created: id={} courseId={} title={}", saved.getId(), courseId, saved.getTitle());
        return SectionDTO.Response.from(saved);
    }

    // ── Sửa chương ────────────────────────────────────────────────────────
    public SectionDTO.Response updateSection(Long sectionId, SectionDTO.SaveRequest req) {
        Section section = sectionRepository.findById(sectionId)
                .orElseThrow(() -> new EntityNotFoundException("Không tìm thấy chương: " + sectionId));

        if (req.getTitle()    != null) section.setTitle(req.getTitle().trim());
        if (req.getOrderNum() != null) section.setOrderNum(req.getOrderNum());

        return SectionDTO.Response.from(sectionRepository.save(section));
    }

    // ── Xóa chương ────────────────────────────────────────────────────────
    // Lesson.section FK = ON DELETE SET NULL → bài học không bị xóa theo
    public void deleteSection(Long sectionId) {
        if (!sectionRepository.existsById(sectionId))
            throw new EntityNotFoundException("Không tìm thấy chương: " + sectionId);
        sectionRepository.deleteById(sectionId);
        log.info("Section deleted: id={}", sectionId);
    }

    // ── Helper: tự động lấy orderNum tiếp theo ────────────────────────────
    private int nextOrderNum(Long courseId) {
        List<Section> existing = sectionRepository.findByCourseIdOrderByOrderNum(courseId);
        return existing.isEmpty() ? 1 : existing.get(existing.size() - 1).getOrderNum() + 1;
    }
}