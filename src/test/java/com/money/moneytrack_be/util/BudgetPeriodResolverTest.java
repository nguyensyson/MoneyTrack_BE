package com.money.moneytrack_be.util;

import com.money.moneytrack_be.enums.BudgetPeriod;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

class BudgetPeriodResolverTest {

    @Test
    void weeklyRangeIsMondayToSunday() {
        // 2026-11-29 is a Sunday
        LocalDate[] range = BudgetPeriodResolver.range(BudgetPeriod.WEEKLY, LocalDate.of(2026, 11, 29));
        assertThat(range[0]).isEqualTo(LocalDate.of(2026, 11, 23));
        assertThat(range[1]).isEqualTo(LocalDate.of(2026, 11, 29));
    }

    @Test
    void weeklyRangeCanSpanTwoMonths() {
        LocalDate[] range = BudgetPeriodResolver.range(BudgetPeriod.WEEKLY, LocalDate.of(2026, 12, 2));
        assertThat(range[0]).isEqualTo(LocalDate.of(2026, 11, 30));
        assertThat(range[1]).isEqualTo(LocalDate.of(2026, 12, 6));
    }

    @Test
    void monthlyRangeCoversWholeMonth() {
        LocalDate[] range = BudgetPeriodResolver.range(BudgetPeriod.MONTHLY, LocalDate.of(2028, 2, 10));
        assertThat(range[0]).isEqualTo(LocalDate.of(2028, 2, 1));
        assertThat(range[1]).isEqualTo(LocalDate.of(2028, 2, 29));
    }

    @Test
    void keysAreStablePerPeriod() {
        assertThat(BudgetPeriodResolver.key(BudgetPeriod.MONTHLY, LocalDate.of(2026, 11, 5))).isEqualTo("2026-11");
        assertThat(BudgetPeriodResolver.key(BudgetPeriod.WEEKLY, LocalDate.of(2026, 11, 23)))
                .isEqualTo(BudgetPeriodResolver.key(BudgetPeriod.WEEKLY, LocalDate.of(2026, 11, 29)));
        // ISO week-based year: 2027-01-01 (Friday) belongs to 2026-W53
        assertThat(BudgetPeriodResolver.key(BudgetPeriod.WEEKLY, LocalDate.of(2027, 1, 1))).isEqualTo("2026-W53");
    }
}
