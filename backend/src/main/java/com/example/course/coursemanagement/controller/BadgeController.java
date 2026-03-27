package com.example.course.coursemanagement.controller;

import com.example.course.coursemanagement.repository.UserRepository;
import com.example.course.coursemanagement.service.BadgeService;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/badges")
@RequiredArgsConstructor
public class BadgeController {

    private final BadgeService   badgeService;
    private final UserRepository userRepository;

    /**
     * GET /api/badges/me
     * Lấy XP, level, và danh sách badge của user đang login.
     */
    @GetMapping("/me")
    public ResponseEntity<?> getMyBadges(@AuthenticationPrincipal UserDetails principal) {
        Long userId = resolveUserId(principal);
        return ResponseEntity.ok(badgeService.getUserXpInfo(userId));
    }

    /**
     * GET /api/badges/user/{userId}
     * Xem badge của user bất kỳ (public — hiển thị trên profile).
     */
    @GetMapping("/user/{userId}")
    public ResponseEntity<?> getUserBadges(@PathVariable Long userId) {
        return ResponseEntity.ok(Map.of(
                "badges", badgeService.getUserBadges(userId)
        ));
    }

    private Long resolveUserId(UserDetails principal) {
        return userRepository.findByUsername(principal.getUsername())
                .orElseThrow(() -> new EntityNotFoundException("User not found"))
                .getId();
    }
}