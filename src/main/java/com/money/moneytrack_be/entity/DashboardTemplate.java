package com.money.moneytrack_be.entity;

import com.money.moneytrack_be.enums.DeleteFlag;
import jakarta.persistence.*;
import lombok.*;

import java.util.ArrayList;
import java.util.List;

/** Admin-managed dashboard layout that users can copy into their own dashboard. */
@Entity
@Table(name = "dashboard_templates")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DashboardTemplate extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(length = 500)
    private String description;

    @Column(nullable = false)
    @Builder.Default
    private boolean active = true;

    /** Shown to users who have not saved their own layout. At most one template has this set. */
    @Column(name = "is_default", nullable = false)
    @Builder.Default
    private boolean defaultTemplate = false;

    @OneToMany(mappedBy = "template", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("sortOrder ASC, id ASC")
    @Builder.Default
    private List<DashboardTemplateWidget> widgets = new ArrayList<>();

    @Enumerated(EnumType.ORDINAL)
    @Column(name = "delete_flag", nullable = false)
    @Builder.Default
    private DeleteFlag deleteFlag = DeleteFlag.ACTIVE;

    public void replaceWidgets(List<DashboardTemplateWidget> newWidgets) {
        widgets.clear();
        for (int i = 0; i < newWidgets.size(); i++) {
            DashboardTemplateWidget widget = newWidgets.get(i);
            widget.setTemplate(this);
            widget.setSortOrder(i);
            widgets.add(widget);
        }
    }
}
