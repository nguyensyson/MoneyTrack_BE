package com.money.moneytrack_be.dto.response;

import com.money.moneytrack_be.entity.Notification;
import com.money.moneytrack_be.enums.NotificationType;
import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
@Builder
public class NotificationResponse {
    private Long id;
    private NotificationType type;
    private String title;
    private String message;
    private Long budgetId;
    private String periodKey;
    private boolean read;
    private LocalDateTime createdAt;

    public static NotificationResponse from(Notification n) {
        return NotificationResponse.builder()
                .id(n.getId())
                .type(n.getType())
                .title(n.getTitle())
                .message(n.getMessage())
                .budgetId(n.getBudget() != null ? n.getBudget().getId() : null)
                .periodKey(n.getPeriodKey())
                .read(n.isRead())
                .createdAt(n.getCreatedAt())
                .build();
    }
}
