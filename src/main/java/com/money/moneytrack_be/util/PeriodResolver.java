package com.money.moneytrack_be.util;

import com.money.moneytrack_be.exception.BadRequestException;

import java.time.Clock;
import java.time.LocalDate;
import java.time.YearMonth;

/**
 * Resolves the month/year query parameters used by transaction and statistics endpoints.
 * <ul>
 *     <li>month = null | "current" → current month</li>
 *     <li>month = "previous" → previous month</li>
 *     <li>month = 1..12 → that month of {@code year} (defaults to current year)</li>
 * </ul>
 */
public final class PeriodResolver {

    private static final int MIN_YEAR = 1970;
    private static final int MAX_YEAR = 2100;

    private PeriodResolver() {
    }

    public static YearMonth resolve(String month, Integer year) {
        return resolve(month, year, Clock.systemDefaultZone());
    }

    public static YearMonth resolve(String month, Integer year, Clock clock) {
        YearMonth now = YearMonth.now(clock);

        if (year != null && (year < MIN_YEAR || year > MAX_YEAR)) {
            throw new BadRequestException("Year must be between " + MIN_YEAR + " and " + MAX_YEAR);
        }

        if (month == null || month.isBlank() || "current".equalsIgnoreCase(month)) {
            return year != null ? YearMonth.of(year, now.getMonth()) : now;
        }

        if ("previous".equalsIgnoreCase(month)) {
            return now.minusMonths(1);
        }

        if (month.matches("0?[1-9]|1[0-2]")) {
            int targetYear = year != null ? year : now.getYear();
            return YearMonth.of(targetYear, Integer.parseInt(month));
        }

        throw new BadRequestException("Invalid month: " + month + " (expected 1-12, 'current' or 'previous')");
    }

    public static LocalDate[] toRange(YearMonth ym) {
        return new LocalDate[]{ym.atDay(1), ym.atEndOfMonth()};
    }
}
