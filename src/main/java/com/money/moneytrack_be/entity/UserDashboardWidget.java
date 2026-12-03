package com.money.moneytrack_be.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "user_dashboard_widgets")
@Getter
@Setter
public class UserDashboardWidget extends DashboardWidgetPlacement {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "dashboard_id", nullable = false)
    private UserDashboard dashboard;
}
