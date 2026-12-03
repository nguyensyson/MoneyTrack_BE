package com.money.moneytrack_be.dto.response;

import lombok.Builder;
import lombok.Getter;

import java.util.List;

@Getter
@Builder
public class DashboardTemplateResponse {
    private Long id;
    private String name;
    private String description;
    private boolean active;
    private boolean defaultTemplate;
    private List<DashboardWidgetResponse> widgets;
}
