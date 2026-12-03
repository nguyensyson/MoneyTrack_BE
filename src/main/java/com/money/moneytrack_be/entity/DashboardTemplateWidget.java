package com.money.moneytrack_be.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "dashboard_template_widgets")
@Getter
@Setter
public class DashboardTemplateWidget extends DashboardWidgetPlacement {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "template_id", nullable = false)
    private DashboardTemplate template;
}
