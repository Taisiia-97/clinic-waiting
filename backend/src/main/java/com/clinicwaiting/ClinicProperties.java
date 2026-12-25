package com.clinicwaiting;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.TextStyle;
import java.util.Locale;
import org.springframework.boot.context.properties.ConfigurationProperties;

/** Opening hours of the clinic, from application.yml. */
@ConfigurationProperties("clinic")
public record ClinicProperties(
        ZoneId zone, DayOfWeek firstDay, DayOfWeek lastDay, LocalTime opens, LocalTime closes) {

    public boolean isOpenAt(Instant moment) {
        ZonedDateTime local = moment.atZone(zone);
        DayOfWeek day = local.getDayOfWeek();
        LocalTime time = local.toLocalTime();
        return day.compareTo(firstDay) >= 0 && day.compareTo(lastDay) <= 0
                && !time.isBefore(opens) && time.isBefore(closes);
    }

    /** The date on the clinic's calendar at this moment. */
    public LocalDate dateOf(Instant moment) {
        return LocalDate.ofInstant(moment, zone);
    }

    /** For example "Monday to Friday, 08:00-18:00". */
    public String openingHours() {
        return "%s to %s, %s-%s".formatted(dayName(firstDay), dayName(lastDay), opens, closes);
    }

    private static String dayName(DayOfWeek day) {
        return day.getDisplayName(TextStyle.FULL, Locale.ENGLISH);
    }
}
