package com.money.moneytrack_be.dto.response;

import com.money.moneytrack_be.enums.DashboardSource;
import lombok.Builder;
import lombok.Getter;

import java.util.List;

@Getter
@Builder
public class UserDashboardResponse {
    private DashboardSource source;
    private List<DashboardWidgetResponse> widgets;
}
