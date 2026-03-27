package com.example.course.coursemanagement.dto;

import com.example.course.coursemanagement.entity.Section;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.time.LocalDateTime;

public class SectionDTO {

    // ── Request: Tạo / sửa chương học ────────────────────────────────────
    @Data
    public static class SaveRequest {

        @NotBlank(message = "Tên chương không được để trống")
        private String title;

        @Min(value = 1, message = "Thứ tự phải >= 1")
        private Integer orderNum;
    }

    // ── Response: Trả về cho FE ───────────────────────────────────────────
    @Data
    public static class Response {
        private Long          id;
        private String        title;
        private Integer       orderNum;
        private Long          courseId;
        private int           lessonCount;
        private LocalDateTime createdAt;

        public static Response from(Section s) {
            Response r = new Response();
            r.id          = s.getId();
            r.title       = s.getTitle();
            r.orderNum    = s.getOrderNum();
            r.courseId    = s.getCourse().getId();
            r.lessonCount = s.getLessons() != null ? s.getLessons().size() : 0;
            r.createdAt   = s.getCreatedAt();
            return r;
        }
    }
}