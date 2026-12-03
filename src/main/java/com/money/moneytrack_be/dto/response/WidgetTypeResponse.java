package com.money.moneytrack_be.dto.response;

import com.money.moneytrack_be.entity.DashboardWidgetType;
import com.money.moneytrack_be.enums.DashboardWidget;
import com.money.moneytrack_be.enums.WidgetWidth;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class WidgetTypeResponse {
    private String code;
    private String name;
    private String description;
    private WidgetWidth defaultWidth;
    private boolean active;
    private boolean monthRange;

    public static WidgetTypeResponse from(DashboardWidgetType type, DashboardWidget widget) {
        return WidgetTypeResponse.builder()
                .code(type.getCode())
                .name(type.getName())
                .description(type.getDescription())
                .defaultWidth(type.getDefaultWidth())
                .active(type.isActive())
                .monthRange(widget.isMonthRange())
                .build();
    }
}
