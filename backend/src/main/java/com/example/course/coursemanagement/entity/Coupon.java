package com.example.course.coursemanagement.entity;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "coupons")
@Getter @Setter
@NoArgsConstructor @AllArgsConstructor
@Builder
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
@ToString(onlyExplicitlyIncluded = true)
public class Coupon {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    @EqualsAndHashCode.Include @ToString.Include
    private Long id;

    @Column(unique = true, nullable = false, length = 50)
    private String code;            // Mã coupon, VD: "SALE50"

    public enum DiscountType { PERCENT, FIXED }

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Builder.Default
    private DiscountType discountType = DiscountType.PERCENT;

    @Column(nullable = false)
    private Double discountValue;   // % hoặc số tiền cố định (VND)

    @Column
    private Long minOrderAmount;    // Giá trị đơn hàng tối thiểu để áp dụng

    @Column
    private Long maxDiscount;       // Giảm tối đa (áp dụng cho PERCENT)

    @Column(nullable = false)
    @Builder.Default
    private Integer usageLimit = 100;   // Số lần sử dụng tối đa

    @Column(nullable = false)
    @Builder.Default
    private Integer usedCount = 0;

    @Column
    private LocalDateTime startsAt;

    @Column
    private LocalDateTime expiresAt;

    @Column(nullable = false)
    @Builder.Default
    private Boolean active = true;

    @Column(updatable = false)
    @Builder.Default
    private LocalDateTime createdAt = LocalDateTime.now();

    public boolean isValid() {
        if (!active) return false;
        if (usedCount >= usageLimit) return false;
        LocalDateTime now = LocalDateTime.now();
        if (startsAt  != null && now.isBefore(startsAt))  return false;
        if (expiresAt != null && now.isAfter(expiresAt))  return false;
        return true;
    }

    /** Tính số tiền được giảm cho một đơn hàng */
    public long calculateDiscount(long originalPrice) {
        if (discountType == DiscountType.PERCENT) {
            long disc = (long)(originalPrice * discountValue / 100.0);
            return maxDiscount != null ? Math.min(disc, maxDiscount) : disc;
        }
        return Math.min(discountValue.longValue(), originalPrice);
    }
}