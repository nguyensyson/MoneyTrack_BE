package com.money.moneytrack_be.dto.response;

import com.money.moneytrack_be.entity.DashboardWidgetPlacement;
import com.money.moneytrack_be.enums.WidgetWidth;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class DashboardWidgetResponse {
    private String widgetCode;
    private String title;
    private WidgetWidth width;
    private Integer months;
    /** False when an admin has turned this widget off. */
    private boolean available;

    public static DashboardWidgetResponse from(DashboardWidgetPlacement placement, boolean available) {
        return DashboardWidgetResponse.builder()
                .widgetCode(placement.getWidgetCode())
                .title(placement.getTitle())
                .width(placement.getWidth())
                .months(placement.getMonths())
                .available(available)
                .build();
    }
}
