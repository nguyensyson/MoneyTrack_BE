package com.money.moneytrack_be.service;

import com.money.moneytrack_be.dto.request.DashboardWidgetRequest;
import com.money.moneytrack_be.entity.DashboardWidgetPlacement;
import com.money.moneytrack_be.entity.DashboardWidgetType;
import com.money.moneytrack_be.enums.DashboardWidget;
import com.money.moneytrack_be.exception.BadRequestException;
import com.money.moneytrack_be.repository.DashboardWidgetTypeRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;
import java.util.function.Supplier;
import java.util.stream.Collectors;

/** Rules shared by template layouts and user layouts. */
@Component
@RequiredArgsConstructor
public class DashboardLayoutSupport {

    private static final Set<Integer> MONTH_RANGES = Set.of(6, 12);
    private static final int DEFAULT_MONTH_RANGE = 6;

    private final DashboardWidgetTypeRepository widgetTypeRepository;

    public <T extends DashboardWidgetPlacement> List<T> toPlacements(List<DashboardWidgetRequest> requests,
                                                                     Supplier<T> factory) {
        return requests.stream().map(r -> toPlacement(r, factory.get())).toList();
    }

    public Set<String> activeCodes() {
        return widgetTypeRepository.findAll().stream()
                .filter(DashboardWidgetType::isActive)
                .map(DashboardWidgetType::getCode)
                .collect(Collectors.toSet());
    }

    private <T extends DashboardWidgetPlacement> T toPlacement(DashboardWidgetRequest request, T placement) {
        DashboardWidget widget = DashboardWidget.find(request.getWidgetCode())
                .orElseThrow(() -> new BadRequestException("Loại biểu đồ không hợp lệ: " + request.getWidgetCode()));
        Integer months = null;
        if (widget.isMonthRange()) {
            months = request.getMonths() == null ? Integer.valueOf(DEFAULT_MONTH_RANGE) : request.getMonths();
            if (!MONTH_RANGES.contains(months)) {
                throw new BadRequestException("Số tháng của biểu đồ chỉ có thể là 6 hoặc 12");
            }
        }
        String title = request.getTitle();
        placement.setWidgetCode(widget.name());
        placement.setTitle(title == null || title.isBlank() ? null : title.trim());
        placement.setWidth(request.getWidth());
        placement.setMonths(months);
        return placement;
    }
}
