package com.example.course.coursemanagement.controller;

import com.example.course.coursemanagement.entity.Profile;
import com.example.course.coursemanagement.entity.User;
import com.example.course.coursemanagement.entity.Course;
import com.example.course.coursemanagement.repository.LessonRepository;
import com.example.course.coursemanagement.repository.UserRepository;
import com.example.course.coursemanagement.repository.CourseRepository;
import com.example.course.coursemanagement.service.FileUploadService;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;

@RestController
@RequestMapping("/api/upload")
@RequiredArgsConstructor
@Slf4j
public class FileUploadController {

    private final FileUploadService fileUploadService;
    private final UserRepository    userRepository;
    private final LessonRepository  lessonRepository;
    private final CourseRepository  courseRepository;

    /**
     * POST /api/upload/avatar
     * userId đọc từ JWT — không tin query param.
     * Chỉ chính chủ hoặc ADMIN mới upload được.
     */
    @PostMapping("/avatar")
    public ResponseEntity<?> uploadAvatar(
            @RequestParam("file") MultipartFile file,
            @AuthenticationPrincipal UserDetails principal) {
        try {
            User requester = userRepository.findByUsername(principal.getUsername())
                    .orElseThrow(() -> new EntityNotFoundException("User not found"));

            Long userId = requester.getId();

            User user = userRepository.findByIdWithProfile(userId)
                    .orElseThrow(() -> new EntityNotFoundException("User not found"));

            Profile profile = user.getProfile();
            if (profile == null) {
                profile = new Profile();
                profile.setUser(user);
                user.setProfile(profile);
            }

            if (profile.getAvatar() != null && profile.getAvatar().contains("cloudinary")) {
                fileUploadService.deleteFile(profile.getAvatar(), "image");
            }

            String avatarUrl = fileUploadService.uploadAvatar(file);
            profile.setAvatar(avatarUrl);
            userRepository.save(user);

            return ResponseEntity.ok(Map.of(
                    "message",   "Upload avatar thành công!",
                    "avatarUrl", avatarUrl
            ));

        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        } catch (Exception e) {
            log.error("Avatar upload failed: {}", e.getMessage());
            return ResponseEntity.internalServerError()
                    .body(Map.of("error", "Upload thất bại, vui lòng thử lại!"));
        }
    }

    /**
     * POST /api/upload/video?lessonId=5
     * Chỉ INSTRUCTOR/ADMIN dùng được (bảo vệ ở SecurityConfig).
     */
    @PostMapping("/video")
    public ResponseEntity<?> uploadVideo(
            @RequestParam Long lessonId,
            @RequestParam("file") MultipartFile file) {
        try {
            var lesson = lessonRepository.findById(lessonId)
                    .orElseThrow(() -> new EntityNotFoundException("Lesson not found"));

            if (lesson.getVideoUrl() != null && lesson.getVideoUrl().contains("cloudinary")) {
                fileUploadService.deleteFile(lesson.getVideoUrl(), "video");
            }

            String videoUrl = fileUploadService.uploadVideo(file);
            lesson.setVideoUrl(videoUrl);
            lessonRepository.save(lesson);

            return ResponseEntity.ok(Map.of(
                    "message",  "Upload video thành công!",
                    "videoUrl", videoUrl
            ));

        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        } catch (Exception e) {
            log.error("Video upload failed for lessonId={}: {}", lessonId, e.getMessage());
            return ResponseEntity.internalServerError()
                    .body(Map.of("error", "Upload thất bại, vui lòng thử lại!"));
        }
    }

    /**
     * POST /api/upload/thumbnail?courseId=5
     * INSTRUCTOR/ADMIN upload thumbnail cho khóa học.
     */
    @PostMapping("/thumbnail")
    public ResponseEntity<?> uploadThumbnail(
            @RequestParam Long courseId,
            @RequestParam("file") MultipartFile file,
            @AuthenticationPrincipal UserDetails principal) {
        try {
            Course course = courseRepository.findById(courseId)
                    .orElseThrow(() -> new EntityNotFoundException("Course not found"));

            if (course.getThumbnail() != null && course.getThumbnail().contains("cloudinary")) {
                fileUploadService.deleteFile(course.getThumbnail(), "image");
            }

            String thumbnailUrl = fileUploadService.uploadThumbnail(file);
            course.setThumbnail(thumbnailUrl);
            courseRepository.save(course);

            return ResponseEntity.ok(Map.of(
                    "message",      "Upload thumbnail thành công!",
                    "thumbnailUrl", thumbnailUrl
            ));

        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        } catch (Exception e) {
            log.error("Thumbnail upload for courseId={}: {}", courseId, e.getMessage());
            return ResponseEntity.internalServerError()
                    .body(Map.of("error", "Upload thất bại, vui lòng thử lại!"));
        }
    }

    /**
     * POST /api/upload/document
     * INSTRUCTOR / ADMIN — upload tài liệu đính kèm (PDF, DOCX, XLSX, ZIP...).
     * Trả về { url, documentUrl, fileName, message }
     */
    @PostMapping("/document")
    public ResponseEntity<?> uploadDocument(
            @RequestParam("file") MultipartFile file,
            @AuthenticationPrincipal UserDetails principal) {
        try {
            String documentUrl = fileUploadService.uploadDocument(file);
            String fileName = file.getOriginalFilename() != null
                    ? file.getOriginalFilename() : "document";
            return ResponseEntity.ok(Map.of(
                    "message",     "Upload tài liệu thành công!",
                    "documentUrl", documentUrl,
                    "url",         documentUrl,
                    "fileName",    fileName
            ));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        } catch (Exception e) {
            log.error("Document upload failed: {}", e.getMessage());
            return ResponseEntity.internalServerError()
                    .body(Map.of("error", "Upload tài liệu thất bại, vui lòng thử lại!"));
        }
    }
}