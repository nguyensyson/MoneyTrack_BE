package com.money.moneytrack_be.util;

import com.money.moneytrack_be.exception.BadRequestException;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.YearMonth;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PeriodResolverTest {

    // 2026-01-15 → "previous" must roll back into the previous year
    private final Clock clock = Clock.fixed(Instant.parse("2026-01-15T10:00:00Z"), ZoneOffset.UTC);

    @Test
    void defaultsToCurrentMonth() {
        assertThat(PeriodResolver.resolve(null, null, clock)).isEqualTo(YearMonth.of(2026, 1));
        assertThat(PeriodResolver.resolve("current", null, clock)).isEqualTo(YearMonth.of(2026, 1));
    }

    @Test
    void previousCrossesYearBoundary() {
        assertThat(PeriodResolver.resolve("previous", null, clock)).isEqualTo(YearMonth.of(2025, 12));
    }

    @Test
    void numericMonthUsesGivenYear() {
        assertThat(PeriodResolver.resolve("11", 2024, clock)).isEqualTo(YearMonth.of(2024, 11));
        assertThat(PeriodResolver.resolve("03", null, clock)).isEqualTo(YearMonth.of(2026, 3));
    }

    @Test
    void rejectsInvalidInput() {
        assertThatThrownBy(() -> PeriodResolver.resolve("13", null, clock)).isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> PeriodResolver.resolve("abc", null, clock)).isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> PeriodResolver.resolve("5", 1800, clock)).isInstanceOf(BadRequestException.class);
    }
}
