package com.money.moneytrack_be.service;

import com.money.moneytrack_be.dto.request.WidgetTypeRequest;
import com.money.moneytrack_be.dto.response.WidgetTypeResponse;
import com.money.moneytrack_be.entity.DashboardWidgetType;
import com.money.moneytrack_be.enums.DashboardWidget;
import com.money.moneytrack_be.exception.ResourceNotFoundException;
import com.money.moneytrack_be.repository.DashboardWidgetTypeRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.List;

@Service
@RequiredArgsConstructor
public class DashboardWidgetTypeService {

    private final DashboardWidgetTypeRepository widgetTypeRepository;

    /** The whole catalog (including inactive entries) in the order widgets are declared. */
    @Transactional(readOnly = true)
    public List<WidgetTypeResponse> getAll() {
        return Arrays.stream(DashboardWidget.values())
                .flatMap(w -> widgetTypeRepository.findByCode(w.name())
                        .map(type -> WidgetTypeResponse.from(type, w))
                        .stream())
                .toList();
    }

    @Transactional
    public WidgetTypeResponse update(String code, WidgetTypeRequest request) {
        DashboardWidget widget = DashboardWidget.find(code).orElseThrow(() -> notFound(code));
        DashboardWidgetType type = widgetTypeRepository.findByCode(code).orElseThrow(() -> notFound(code));
        String description = request.getDescription();
        type.setName(request.getName().trim());
        type.setDescription(description == null || description.isBlank() ? null : description.trim());
        type.setDefaultWidth(request.getDefaultWidth());
        type.setActive(request.getActive());
        return WidgetTypeResponse.from(widgetTypeRepository.save(type), widget);
    }

    private static ResourceNotFoundException notFound(String code) {
        return new ResourceNotFoundException("Không tìm thấy loại biểu đồ: " + code);
    }
}
