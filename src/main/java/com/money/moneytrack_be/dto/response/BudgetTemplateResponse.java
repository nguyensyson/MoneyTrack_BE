package com.money.moneytrack_be.dto.response;

import com.money.moneytrack_be.entity.BudgetTemplate;
import com.money.moneytrack_be.entity.BudgetTemplateItem;
import com.money.moneytrack_be.entity.Category;
import com.money.moneytrack_be.enums.BudgetPeriod;
import com.money.moneytrack_be.enums.DeleteFlag;
import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;

@Getter
@Builder
public class BudgetTemplateResponse {
    private Long id;
    private String name;
    private String description;
    private boolean active;
    /** Sum of item percentages (share of monthly income allocated by the template). */
    private BigDecimal totalPercent;
    private List<Item> items;

    @Getter
    @Builder
    public static class Item {
        private Long id;
        private String name;
        private BigDecimal percent;
        private BudgetPeriod period;
        private boolean total;
        private List<BudgetResponse.CategoryRef> categories;
    }

    public static BudgetTemplateResponse from(BudgetTemplate t) {
        List<Item> items = t.getItems().stream().map(BudgetTemplateResponse::fromItem).toList();
        BigDecimal totalPercent = t.getItems().stream()
                .map(BudgetTemplateItem::getPercent)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return BudgetTemplateResponse.builder()
                .id(t.getId())
                .name(t.getName())
                .description(t.getDescription())
                .active(t.isActive())
                .totalPercent(totalPercent)
                .items(items)
                .build();
    }

    private static Item fromItem(BudgetTemplateItem item) {
        List<BudgetResponse.CategoryRef> categories = item.getCategories().stream()
                .sorted(Comparator.comparing(Category::getId))
                .map(c -> BudgetResponse.CategoryRef.builder()
                        .id(c.getId())
                        .name(c.getName())
                        .parentId(c.getParent() != null ? c.getParent().getId() : null)
                        .active(c.getDeleteFlag() == DeleteFlag.ACTIVE)
                        .build())
                .toList();
        return Item.builder()
                .id(item.getId())
                .name(item.getName())
                .percent(item.getPercent())
                .period(item.getPeriod())
                .total(item.getCategories().isEmpty())
                .categories(categories)
                .build();
    }
}
