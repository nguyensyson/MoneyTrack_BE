package com.money.moneytrack_be.util;

import com.money.moneytrack_be.enums.BudgetPeriod;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.temporal.IsoFields;
import java.time.temporal.TemporalAdjusters;

/** Computes the date window and a stable key of the budget period that contains a given date. */
public final class BudgetPeriodResolver {

    private BudgetPeriodResolver() {
    }

    public static LocalDate[] range(BudgetPeriod period, LocalDate date) {
        if (period == BudgetPeriod.WEEKLY) {
            return new LocalDate[]{
                    date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)),
                    date.with(TemporalAdjusters.nextOrSame(DayOfWeek.SUNDAY))
            };
        }
        YearMonth ym = YearMonth.from(date);
        return new LocalDate[]{ym.atDay(1), ym.atEndOfMonth()};
    }

    public static String key(BudgetPeriod period, LocalDate date) {
        if (period == BudgetPeriod.WEEKLY) {
            return String.format("%d-W%02d",
                    date.get(IsoFields.WEEK_BASED_YEAR), date.get(IsoFields.WEEK_OF_WEEK_BASED_YEAR));
        }
        return YearMonth.from(date).toString();
    }
}
