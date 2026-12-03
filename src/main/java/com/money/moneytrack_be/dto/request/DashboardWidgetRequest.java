package com.money.moneytrack_be.dto.request;

import com.money.moneytrack_be.enums.WidgetWidth;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class DashboardWidgetRequest {

    @NotBlank(message = "Thiếu loại biểu đồ")
    private String widgetCode;

    @Size(max = 100, message = "Tiêu đề biểu đồ tối đa 100 ký tự")
    private String title;

    @NotNull(message = "Độ rộng là bắt buộc (HALF hoặc FULL)")
    private WidgetWidth width;

    /** 6 or 12; ignored by widgets without a month range. */
    private Integer months;
}
