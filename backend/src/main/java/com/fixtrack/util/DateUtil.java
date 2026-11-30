package com.fixtrack.util;

import java.time.LocalDate;
import java.time.Period;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

/**
 * Date and time helpers using java.time (LocalDate, Period, ChronoUnit).
 */
public final class DateUtil {

    private DateUtil() {}

    public static long daysBetween(LocalDate from, LocalDate to) {
        return ChronoUnit.DAYS.between(from, to);
    }

    /**
     * Formats remaining time between today and expiryDate using Period
     * (for example: "1 year, 2 months, 5 days").
     */
    public static String formatRemainingPeriod(LocalDate today, LocalDate expiryDate) {
        if (expiryDate == null) {
            return "No warranty";
        }
        if (expiryDate.isBefore(today)) {
            return "Expired";
        }
        if (expiryDate.isEqual(today)) {
            return "Expires today";
        }
        Period period = Period.between(today, expiryDate);
        List<String> parts = new ArrayList<>();
        if (period.getYears() > 0) {
            parts.add(period.getYears() + (period.getYears() == 1 ? " year" : " years"));
        }
        if (period.getMonths() > 0) {
            parts.add(period.getMonths() + (period.getMonths() == 1 ? " month" : " months"));
        }
        if (period.getDays() > 0) {
            parts.add(period.getDays() + (period.getDays() == 1 ? " day" : " days"));
        }
        return parts.isEmpty() ? "0 days" : String.join(", ", parts);
    }
}
