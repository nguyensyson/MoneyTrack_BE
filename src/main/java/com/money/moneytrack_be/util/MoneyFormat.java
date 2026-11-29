package com.money.moneytrack_be.util;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.NumberFormat;
import java.util.Locale;

/** Vietnamese money/percent formatting for user-facing messages. */
public final class MoneyFormat {

    private static final Locale VI = Locale.forLanguageTag("vi-VN");

    private MoneyFormat() {
    }

    public static String vnd(BigDecimal amount) {
        NumberFormat nf = NumberFormat.getNumberInstance(VI);
        nf.setMaximumFractionDigits(0);
        return nf.format(amount.setScale(0, RoundingMode.HALF_UP)) + "₫";
    }

    public static String percent(BigDecimal percent) {
        return percent.setScale(0, RoundingMode.HALF_UP).toPlainString() + "%";
    }
}
