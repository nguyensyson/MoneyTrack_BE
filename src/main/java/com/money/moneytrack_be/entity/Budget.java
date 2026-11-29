package com.money.moneytrack_be.entity;

import com.money.moneytrack_be.enums.BudgetPeriod;
import com.money.moneytrack_be.enums.DeleteFlag;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.util.HashSet;
import java.util.Set;

/**
 * A spending limit defined by the user. A budget with no categories is a "total" budget that covers
 * every expense; otherwise it covers the listed categories and all of their sub-categories.
 */
@Entity
@Table(name = "budgets")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Budget extends BaseEntity {

    public static final int DEFAULT_WARNING_THRESHOLD = 80;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal amount;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private BudgetPeriod period;

    /** Percentage (50-99) at which a warning notification is raised. */
    @Column(name = "warning_threshold", nullable = false)
    @Builder.Default
    private Integer warningThreshold = DEFAULT_WARNING_THRESHOLD;

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
            name = "budget_categories",
            joinColumns = @JoinColumn(name = "budget_id"),
            inverseJoinColumns = @JoinColumn(name = "category_id")
    )
    @Builder.Default
    private Set<Category> categories = new HashSet<>();

    @Enumerated(EnumType.ORDINAL)
    @Column(name = "delete_flag", nullable = false)
    @Builder.Default
    private DeleteFlag deleteFlag = DeleteFlag.ACTIVE;

    public boolean isTotal() {
        return categories == null || categories.isEmpty();
    }
}
