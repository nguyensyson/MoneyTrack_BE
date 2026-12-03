package com.money.moneytrack_be.seed;

import com.money.moneytrack_be.entity.DashboardTemplate;
import com.money.moneytrack_be.entity.DashboardTemplateWidget;
import com.money.moneytrack_be.entity.DashboardWidgetType;
import com.money.moneytrack_be.enums.DashboardWidget;
import com.money.moneytrack_be.enums.WidgetWidth;
import com.money.moneytrack_be.repository.DashboardTemplateRepository;
import com.money.moneytrack_be.repository.DashboardWidgetTypeRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;

/**
 * Adds catalog entries for widgets that are not in the database yet (so new widgets appear after an upgrade)
 * and creates the starter templates on the first run. Existing rows are never overwritten.
 */
@Component
@Order(30)
@RequiredArgsConstructor
public class DashboardDataSeeder implements ApplicationRunner {

    private final DashboardWidgetTypeRepository widgetTypeRepository;
    private final DashboardTemplateRepository templateRepository;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        for (DashboardWidget w : DashboardWidget.values()) {
            if (!widgetTypeRepository.existsByCode(w.name())) {
                widgetTypeRepository.save(DashboardWidgetType.builder()
                        .code(w.name())
                        .name(w.getDefaultName())
                        .description(w.getDefaultDescription())
                        .defaultWidth(w.getDefaultWidth())
                        .build());
            }
        }
        if (templateRepository.count() > 0) {
            return;
        }
        save("Cơ bản", "Tổng thu chi, cơ cấu chi tiêu và giao dịch gần đây.", true,
                full(DashboardWidget.SUMMARY_CARDS),
                half(DashboardWidget.EXPENSE_PIE),
                half(DashboardWidget.RECENT_TRANSACTIONS));
        save("Phân tích chi tiêu", "Theo dõi xu hướng thu chi và nơi tiền đi nhiều nhất.", false,
                full(DashboardWidget.SUMMARY_CARDS),
                full(DashboardWidget.INCOME_EXPENSE_BAR),
                half(DashboardWidget.EXPENSE_PIE),
                half(DashboardWidget.TOP_CATEGORIES),
                full(DashboardWidget.DAILY_EXPENSE_AREA));
        save("Theo dõi ngân sách", "Bám sát hạn mức và mức chi hằng ngày.", false,
                full(DashboardWidget.SUMMARY_CARDS),
                half(DashboardWidget.BUDGET_PROGRESS),
                half(DashboardWidget.TOP_CATEGORIES),
                full(DashboardWidget.DAILY_EXPENSE_AREA));
    }

    private void save(String name, String description, boolean isDefault, DashboardTemplateWidget... widgets) {
        DashboardTemplate template = DashboardTemplate.builder()
                .name(name)
                .description(description)
                .defaultTemplate(isDefault)
                .build();
        template.replaceWidgets(Arrays.asList(widgets));
        templateRepository.save(template);
    }

    private static DashboardTemplateWidget full(DashboardWidget widget) {
        return placement(widget, WidgetWidth.FULL);
    }

    private static DashboardTemplateWidget half(DashboardWidget widget) {
        return placement(widget, WidgetWidth.HALF);
    }

    private static DashboardTemplateWidget placement(DashboardWidget widget, WidgetWidth width) {
        DashboardTemplateWidget placement = new DashboardTemplateWidget();
        placement.setWidgetCode(widget.name());
        placement.setWidth(width);
        placement.setMonths(widget.isMonthRange() ? 6 : null);
        return placement;
    }
}
