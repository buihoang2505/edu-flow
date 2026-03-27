package com.example.course.coursemanagement.service;

import com.example.course.coursemanagement.entity.Coupon;
import com.example.course.coursemanagement.repository.CouponRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class CouponService {

    private final CouponRepository couponRepo;

    /** Validate coupon và tính tiền sau giảm */
    @Transactional
    public Map<String, Object> applyCoupon(String code, long originalPrice) {
        Coupon coupon = couponRepo.findByCodeIgnoreCase(code)
                .orElseThrow(() -> new IllegalArgumentException("Mã coupon không tồn tại!"));

        if (!coupon.isValid())
            throw new IllegalStateException("Mã coupon đã hết hạn hoặc đã hết lượt sử dụng!");

        if (coupon.getMinOrderAmount() != null && originalPrice < coupon.getMinOrderAmount())
            throw new IllegalStateException(
                    "Đơn hàng tối thiểu " + coupon.getMinOrderAmount() + "₫ để dùng mã này!");

        long discount    = coupon.calculateDiscount(originalPrice);
        long finalPrice  = Math.max(0, originalPrice - discount);

        return Map.of(
                "couponId",     coupon.getId(),
                "code",         coupon.getCode(),
                "discountType", coupon.getDiscountType().name(),
                "discountValue",coupon.getDiscountValue(),
                "discountAmount", discount,
                "originalPrice",  originalPrice,
                "finalPrice",     finalPrice
        );
    }

    /** Ghi nhận đã dùng coupon (gọi sau khi payment confirm) */
    @Transactional
    public void markUsed(Long couponId) {
        Coupon coupon = couponRepo.findById(couponId)
                .orElseThrow(() -> new IllegalArgumentException("Coupon not found"));
        coupon.setUsedCount(coupon.getUsedCount() + 1);
        couponRepo.save(coupon);
    }

    public List<Coupon> getAll() { return couponRepo.findAll(); }

    @Transactional
    public Coupon create(Coupon coupon) {
        if (couponRepo.existsByCodeIgnoreCase(coupon.getCode()))
            throw new IllegalArgumentException("Mã coupon đã tồn tại!");
        coupon.setCode(coupon.getCode().toUpperCase());
        return couponRepo.save(coupon);
    }

    @Transactional
    public void delete(Long id) { couponRepo.deleteById(id); }

    @Transactional
    public Coupon toggleActive(Long id) {
        Coupon c = couponRepo.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Coupon not found"));
        c.setActive(!c.getActive());
        return couponRepo.save(c);
    }
}