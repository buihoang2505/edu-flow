package com.example.course.coursemanagement.controller;

import com.example.course.coursemanagement.entity.Coupon;
import com.example.course.coursemanagement.service.CouponService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.Map;

@RestController
@RequestMapping("/api/coupons")
@RequiredArgsConstructor
public class CouponController {

    private final CouponService couponService;

    // POST /api/coupons/apply  body: { code, price }  — user áp dụng coupon
    @PostMapping("/apply")
    public ResponseEntity<?> apply(@RequestBody Map<String, Object> body) {
        try {
            String code  = body.getOrDefault("code", "").toString().trim();
            long   price = Long.parseLong(body.getOrDefault("price", "0").toString());
            if (code.isBlank()) return ResponseEntity.badRequest()
                    .body(Map.of("error", "Vui lòng nhập mã coupon!"));
            return ResponseEntity.ok(couponService.applyCoupon(code, price));
        } catch (IllegalArgumentException | IllegalStateException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    // ── ADMIN endpoints ──────────────────────────────────────────────────

    @GetMapping("/admin")
    public ResponseEntity<?> adminList() {
        return ResponseEntity.ok(couponService.getAll());
    }

    @PostMapping("/admin")
    public ResponseEntity<?> adminCreate(@RequestBody Coupon coupon) {
        try {
            return ResponseEntity.ok(couponService.create(coupon));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @DeleteMapping("/admin/{id}")
    public ResponseEntity<?> adminDelete(@PathVariable Long id) {
        couponService.delete(id);
        return ResponseEntity.ok(Map.of("success", true));
    }

    @PatchMapping("/admin/{id}/toggle")
    public ResponseEntity<?> adminToggle(@PathVariable Long id) {
        return ResponseEntity.ok(couponService.toggleActive(id));
    }
}