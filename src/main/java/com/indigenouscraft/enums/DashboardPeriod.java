package com.indigenouscraft.enums;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.TemporalAdjusters;

public enum DashboardPeriod {
    DAY, WEEK, MONTH;

    public Window window(Instant now, ZoneId zone) {
        LocalDate date = now.atZone(zone).toLocalDate();
        LocalDate start = switch (this) {
            case DAY -> date;
            case WEEK -> date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
            case MONTH -> date.withDayOfMonth(1);
        };
        LocalDate end = switch (this) {
            case DAY -> start.plusDays(1);
            case WEEK -> start.plusWeeks(1);
            case MONTH -> start.plusMonths(1);
        };
        return new Window(start.atStartOfDay(zone).toInstant(), end.atStartOfDay(zone).toInstant());
    }

    public record Window(Instant start, Instant end) {
    }
}
