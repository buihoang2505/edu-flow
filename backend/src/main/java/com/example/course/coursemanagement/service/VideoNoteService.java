package com.example.course.coursemanagement.service;

import com.example.course.coursemanagement.dto.VideoNoteDTO;
import com.example.course.coursemanagement.entity.Lesson;
import com.example.course.coursemanagement.entity.User;
import com.example.course.coursemanagement.entity.VideoNote;
import com.example.course.coursemanagement.repository.LessonRepository;
import com.example.course.coursemanagement.repository.UserRepository;
import com.example.course.coursemanagement.repository.VideoNoteRepository;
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
public class VideoNoteService {

    private final VideoNoteRepository noteRepo;
    private final UserRepository      userRepo;
    private final LessonRepository    lessonRepo;

    // ── Lấy tất cả ghi chú của user trong 1 lesson ────────────────────────
    @Transactional(readOnly = true)
    public List<VideoNoteDTO.Response> getNotes(Long userId, Long lessonId) {
        return noteRepo.findByUserAndLesson(userId, lessonId)
                .stream()
                .map(VideoNoteDTO.Response::from)
                .toList();
    }

    // ── Tạo ghi chú mới ───────────────────────────────────────────────────
    public VideoNoteDTO.Response createNote(Long userId, VideoNoteDTO.SaveRequest req) {
        User   user   = userRepo.findById(userId)
                .orElseThrow(() -> new EntityNotFoundException("Không tìm thấy user!"));
        Lesson lesson = lessonRepo.findById(req.getLessonId())
                .orElseThrow(() -> new EntityNotFoundException("Không tìm thấy bài học!"));

        VideoNote note = VideoNote.builder()
                .user(user)
                .lesson(lesson)
                .timestampSeconds(req.getTimestampSeconds())
                .content(req.getContent().trim())
                .build();

        VideoNote saved = noteRepo.save(note);
        log.info("VideoNote created: id={} userId={} lessonId={} ts={}s",
                saved.getId(), userId, req.getLessonId(), req.getTimestampSeconds());
        return VideoNoteDTO.Response.from(saved);
    }

    // ── Sửa ghi chú ───────────────────────────────────────────────────────
    public VideoNoteDTO.Response updateNote(Long userId, Long noteId, VideoNoteDTO.SaveRequest req) {
        VideoNote note = noteRepo.findByIdAndUserId(noteId, userId)
                .orElseThrow(() -> new EntityNotFoundException("Không tìm thấy ghi chú hoặc bạn không có quyền sửa!"));

        note.setContent(req.getContent().trim());
        note.setTimestampSeconds(req.getTimestampSeconds());
        return VideoNoteDTO.Response.from(noteRepo.save(note));
    }

    // ── Xóa ghi chú ───────────────────────────────────────────────────────
    public void deleteNote(Long userId, Long noteId) {
        VideoNote note = noteRepo.findByIdAndUserId(noteId, userId)
                .orElseThrow(() -> new EntityNotFoundException("Không tìm thấy ghi chú hoặc bạn không có quyền xóa!"));
        noteRepo.delete(note);
        log.info("VideoNote deleted: id={} userId={}", noteId, userId);
    }
}