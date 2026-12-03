package com.money.moneytrack_be.entity;

import com.money.moneytrack_be.enums.WidgetWidth;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

/** One widget placed on a dashboard layout (template or user). */
@Getter
@Setter
@MappedSuperclass
public abstract class DashboardWidgetPlacement {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "widget_code", nullable = false, length = 40)
    private String widgetCode;

    /** Custom title; null = the catalog name. */
    @Column(length = 100)
    private String title;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private WidgetWidth width;

    /** Number of months covered, only for widgets with a month range. */
    @Column(name = "month_range")
    private Integer months;

    @Column(name = "sort_order", nullable = false)
    private int sortOrder;
}
