package com.money.moneytrack_be.dto.request;

import com.money.moneytrack_be.enums.WidgetWidth;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class WidgetTypeRequest {

    @NotBlank(message = "Tên biểu đồ không được để trống")
    @Size(max = 100, message = "Tên biểu đồ tối đa 100 ký tự")
    private String name;

    @Size(max = 500, message = "Mô tả tối đa 500 ký tự")
    private String description;

    @NotNull(message = "Độ rộng mặc định là bắt buộc")
    private WidgetWidth defaultWidth;

    @NotNull(message = "Trạng thái hiển thị là bắt buộc")
    private Boolean active;
}
