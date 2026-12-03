package com.money.moneytrack_be.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
public class UserDashboardRequest {

    /** May be empty: the user removed every widget. */
    @NotNull(message = "Danh sách biểu đồ là bắt buộc")
    @Size(max = 12, message = "Dashboard có tối đa 12 biểu đồ")
    private List<@NotNull @Valid DashboardWidgetRequest> widgets;
}
