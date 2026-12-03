package com.money.moneytrack_be.entity;

import com.money.moneytrack_be.enums.WidgetWidth;
import jakarta.persistence.*;
import lombok.*;

/** Admin-editable catalog entry for a widget defined in {@code DashboardWidget}. */
@Entity
@Table(name = "dashboard_widget_types")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DashboardWidgetType extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 40)
    private String code;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(length = 500)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(name = "default_width", nullable = false, length = 10)
    private WidgetWidth defaultWidth;

    /** Inactive widgets are hidden from users but stay in saved layouts. */
    @Column(nullable = false)
    @Builder.Default
    private boolean active = true;
}
