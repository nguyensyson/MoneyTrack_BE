package com.money.moneytrack_be.service;

import com.money.moneytrack_be.dto.request.UserDashboardRequest;
import com.money.moneytrack_be.dto.response.DashboardWidgetResponse;
import com.money.moneytrack_be.dto.response.UserDashboardResponse;
import com.money.moneytrack_be.entity.DashboardWidgetPlacement;
import com.money.moneytrack_be.entity.User;
import com.money.moneytrack_be.entity.UserDashboard;
import com.money.moneytrack_be.entity.UserDashboardWidget;
import com.money.moneytrack_be.enums.DashboardSource;
import com.money.moneytrack_be.enums.DashboardWidget;
import com.money.moneytrack_be.enums.DeleteFlag;
import com.money.moneytrack_be.enums.WidgetWidth;
import com.money.moneytrack_be.exception.ResourceNotFoundException;
import com.money.moneytrack_be.repository.DashboardTemplateRepository;
import com.money.moneytrack_be.repository.UserDashboardRepository;
import com.money.moneytrack_be.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class UserDashboardService {

    private final UserDashboardRepository dashboardRepository;
    private final DashboardTemplateRepository templateRepository;
    private final UserRepository userRepository;
    private final DashboardLayoutSupport layoutSupport;

    /** The user's saved layout, else the default template, else the built-in layout. */
    @Transactional(readOnly = true)
    public UserDashboardResponse get(String userEmail) {
        return dashboardRepository.findByUser(getUser(userEmail))
                .map(d -> toResponse(DashboardSource.CUSTOM, d.getWidgets()))
                .orElseGet(this::unsavedLayout);
    }

    @Transactional
    public UserDashboardResponse save(String userEmail, UserDashboardRequest request) {
        User user = getUser(userEmail);
        UserDashboard dashboard = dashboardRepository.findByUser(user)
                .orElseGet(() -> UserDashboard.builder().user(user).build());
        dashboard.replaceWidgets(layoutSupport.toPlacements(request.getWidgets(), UserDashboardWidget::new));
        return toResponse(DashboardSource.CUSTOM, dashboardRepository.save(dashboard).getWidgets());
    }

    /** Drops the saved layout so the user follows the default again. */
    @Transactional
    public UserDashboardResponse reset(String userEmail) {
        dashboardRepository.findByUser(getUser(userEmail)).ifPresent(dashboardRepository::delete);
        return unsavedLayout();
    }

    private UserDashboardResponse unsavedLayout() {
        return templateRepository.findByDefaultTemplateTrueAndDeleteFlagOrderByIdAsc(DeleteFlag.ACTIVE).stream()
                .findFirst()
                .map(t -> toResponse(DashboardSource.DEFAULT, t.getWidgets()))
                .orElseGet(() -> toResponse(DashboardSource.FALLBACK, List.of(
                        builtIn(DashboardWidget.SUMMARY_CARDS),
                        builtIn(DashboardWidget.EXPENSE_PIE))));
    }

    private static UserDashboardWidget builtIn(DashboardWidget widget) {
        UserDashboardWidget placement = new UserDashboardWidget();
        placement.setWidgetCode(widget.name());
        placement.setWidth(WidgetWidth.FULL);
        return placement;
    }

    private UserDashboardResponse toResponse(DashboardSource source,
                                             List<? extends DashboardWidgetPlacement> placements) {
        Set<String> active = layoutSupport.activeCodes();
        return UserDashboardResponse.builder()
                .source(source)
                .widgets(placements.stream()
                        .map(p -> DashboardWidgetResponse.from(p, active.contains(p.getWidgetCode())))
                        .toList())
                .build();
    }

    private User getUser(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + email));
    }
}
