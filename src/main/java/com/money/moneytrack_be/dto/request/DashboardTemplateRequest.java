package com.money.moneytrack_be.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
public class DashboardTemplateRequest {

    @NotBlank(message = "Tên mẫu không được để trống")
    @Size(max = 100, message = "Tên mẫu tối đa 100 ký tự")
    private String name;

    @Size(max = 500, message = "Mô tả tối đa 500 ký tự")
    private String description;

    /** Defaults to true when omitted on create. */
    private Boolean active;

    @NotEmpty(message = "Mẫu phải có ít nhất 1 biểu đồ")
    @Size(max = 12, message = "Mẫu có tối đa 12 biểu đồ")
    private List<@NotNull @Valid DashboardWidgetRequest> widgets = new ArrayList<>();
}
