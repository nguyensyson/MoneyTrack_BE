package com.money.moneytrack_be.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.Arrays;
import java.util.Optional;

/**
 * Widgets the client knows how to render. A new widget needs an entry here and a matching component in the
 * frontend registry; admins can only edit its name, description, default width and visibility.
 */
@Getter
@RequiredArgsConstructor
public enum DashboardWidget {
    SUMMARY_CARDS("Tổng quan thu chi", "Ba thẻ thu nhập, chi tiêu và số dư của tháng", WidgetWidth.FULL, false),
    EXPENSE_PIE("Chi tiêu theo danh mục", "Tỷ trọng chi tiêu của từng danh mục", WidgetWidth.HALF, false),
    INCOME_PIE("Thu nhập theo danh mục", "Tỷ trọng thu nhập của từng danh mục", WidgetWidth.HALF, false),
    TOP_CATEGORIES("Top danh mục chi", "Các danh mục chi nhiều nhất trong tháng", WidgetWidth.HALF, false),
    INCOME_EXPENSE_BAR("Thu và chi theo tháng", "So sánh thu nhập và chi tiêu nhiều tháng", WidgetWidth.FULL, true),
    BALANCE_LINE("Xu hướng số dư", "Chênh lệch thu trừ chi của từng tháng", WidgetWidth.HALF, true),
    DAILY_EXPENSE_AREA("Chi tiêu theo ngày", "Số tiền chi mỗi ngày trong tháng", WidgetWidth.FULL, false),
    BUDGET_PROGRESS("Tiến độ ngân sách", "Mức sử dụng của từng ngân sách", WidgetWidth.HALF, false),
    RECENT_TRANSACTIONS("Giao dịch gần đây", "Các giao dịch mới nhất trong tháng", WidgetWidth.HALF, false);

    private final String defaultName;
    private final String defaultDescription;
    private final WidgetWidth defaultWidth;
    /** Whether the widget lets the user pick how many months it covers. */
    private final boolean monthRange;

    public static Optional<DashboardWidget> find(String code) {
        return Arrays.stream(values()).filter(w -> w.name().equals(code)).findFirst();
    }
}
