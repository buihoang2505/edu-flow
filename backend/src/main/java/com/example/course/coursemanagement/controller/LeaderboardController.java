package com.example.course.coursemanagement.controller;

import com.example.course.coursemanagement.dto.LeaderboardDTO;
import com.example.course.coursemanagement.repository.UserRepository;
import com.example.course.coursemanagement.service.LeaderboardService;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/leaderboard")
@RequiredArgsConstructor
public class LeaderboardController {

    private final LeaderboardService leaderboardService;
    private final UserRepository     userRepository;

    private Long resolveUserId(UserDetails principal) {
        return userRepository.findByUsername(principal.getUsername())
                .orElseThrow(() -> new EntityNotFoundException("User not found"))
                .getId();
    }

    // GET /api/leaderboard — public, toàn bộ bảng xếp hạng
    @GetMapping
    public ResponseEntity<List<LeaderboardDTO>> getLeaderboard() {
        return ResponseEntity.ok(leaderboardService.getLeaderboard());
    }

    // GET /api/leaderboard/me — vị trí của user hiện tại (JWT)
    @GetMapping("/me")
    public ResponseEntity<?> getMyRank(@AuthenticationPrincipal UserDetails principal) {
        Long userId = resolveUserId(principal);
        return leaderboardService.getLeaderboard().stream()
                .filter(d -> d.getUserId().equals(userId))
                .findFirst()
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }
}