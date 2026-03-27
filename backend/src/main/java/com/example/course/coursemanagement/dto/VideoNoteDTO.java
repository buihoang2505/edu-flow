package com.example.course.coursemanagement.dto;

import com.example.course.coursemanagement.entity.VideoNote;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDateTime;

public class VideoNoteDTO {

    // ── Request: Tạo hoặc sửa ghi chú ─────────────────────────────────────
    @Data
    public static class SaveRequest {

        @NotNull(message = "Lesson ID không được để trống")
        private Long lessonId;

        @NotNull(message = "Timestamp không được để trống")
        @Min(value = 0, message = "Timestamp phải >= 0")
        private Integer timestampSeconds;

        @NotBlank(message = "Nội dung ghi chú không được để trống")
        private String content;
    }

    // ── Response: Trả về cho FE ────────────────────────────────────────────
    @Data
    public static class Response {
        private Long          id;
        private Integer       timestampSeconds;
        private String        timestampFormatted; // "03:05"
        private String        content;
        private Long          lessonId;
        private String        lessonTitle;
        private LocalDateTime createdAt;
        private LocalDateTime updatedAt;

        public static Response from(VideoNote n) {
            Response r = new Response();
            r.id                 = n.getId();
            r.timestampSeconds   = n.getTimestampSeconds();
            r.timestampFormatted = n.getTimestampFormatted();
            r.content            = n.getContent();
            r.lessonId           = n.getLesson().getId();
            r.lessonTitle        = n.getLesson().getTitle();
            r.createdAt          = n.getCreatedAt();
            r.updatedAt          = n.getUpdatedAt();
            return r;
        }
    }
}