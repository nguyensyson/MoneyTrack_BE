package com.money.moneytrack_be.entity;

import com.money.moneytrack_be.enums.NotificationType;
import jakarta.persistence.*;
import lombok.*;

/**
 * In-app notification. For budget alerts, (budget, periodKey, type) is unique so each alert level is
 * raised at most once per budget period.
 */
@Entity
@Table(
        name = "notifications",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_notification_budget_period_type",
                columnNames = {"budget_id", "period_key", "type"}),
        indexes = @Index(name = "idx_notification_user_read", columnList = "user_id, is_read")
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Notification extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "budget_id")
    private Budget budget;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private NotificationType type;

    @Column(nullable = false)
    private String title;

    @Column(nullable = false, length = 500)
    private String message;

    /** Budget period the alert belongs to, e.g. "2026-11" or "2026-W48". */
    @Column(name = "period_key", length = 20)
    private String periodKey;

    @Column(name = "is_read", nullable = false)
    @Builder.Default
    private boolean read = false;
}
