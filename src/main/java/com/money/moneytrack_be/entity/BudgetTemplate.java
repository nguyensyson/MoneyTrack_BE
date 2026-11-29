package com.money.moneytrack_be.entity;

import com.money.moneytrack_be.enums.DeleteFlag;
import jakarta.persistence.*;
import lombok.*;

import java.util.ArrayList;
import java.util.List;

/**
 * Admin-managed budget template (e.g. "Sinh viên", "Quy tắc 50/30/20"). Users apply a template to create
 * several budgets at once, with amounts computed as a percentage of their monthly income.
 */
@Entity
@Table(name = "budget_templates")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BudgetTemplate extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(length = 500)
    private String description;

    /** Inactive templates are hidden from users but kept for admins. */
    @Column(nullable = false)
    @Builder.Default
    private boolean active = true;

    @OneToMany(mappedBy = "template", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("sortOrder ASC, id ASC")
    @Builder.Default
    private List<BudgetTemplateItem> items = new ArrayList<>();

    @Enumerated(EnumType.ORDINAL)
    @Column(name = "delete_flag", nullable = false)
    @Builder.Default
    private DeleteFlag deleteFlag = DeleteFlag.ACTIVE;

    public void replaceItems(List<BudgetTemplateItem> newItems) {
        items.clear();
        for (int i = 0; i < newItems.size(); i++) {
            BudgetTemplateItem item = newItems.get(i);
            item.setTemplate(this);
            item.setSortOrder(i);
            items.add(item);
        }
    }
}
