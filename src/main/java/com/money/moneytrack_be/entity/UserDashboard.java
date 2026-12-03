package com.money.moneytrack_be.entity;

import jakarta.persistence.*;
import lombok.*;

import java.util.ArrayList;
import java.util.List;

/** A user's saved layout. No row = the user sees the default template. */
@Entity
@Table(name = "user_dashboards")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UserDashboard extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    private User user;

    @OneToMany(mappedBy = "dashboard", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("sortOrder ASC, id ASC")
    @Builder.Default
    private List<UserDashboardWidget> widgets = new ArrayList<>();

    public void replaceWidgets(List<UserDashboardWidget> newWidgets) {
        widgets.clear();
        for (int i = 0; i < newWidgets.size(); i++) {
            UserDashboardWidget widget = newWidgets.get(i);
            widget.setDashboard(this);
            widget.setSortOrder(i);
            widgets.add(widget);
        }
    }
}
