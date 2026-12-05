package com.meditrack.util;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;

/**
 * Shared utility providing application-wide consistent date and time calculations
 * pinned to the standard MediTrack timezone (Asia/Kolkata, UTC+05:30).
 */
public final class DateTimeUtil {

    /**
     * Application-wide timezone for all health records, medicine reminders, and appointment scheduling.
     */
    public static final ZoneId APP_ZONE = ZoneId.of("Asia/Kolkata");

    private DateTimeUtil() {
        // Prevent instantiation
    }

    /**
     * Returns the current date in the application timezone (Asia/Kolkata).
     */
    public static LocalDate today() {
        return LocalDate.now(APP_ZONE);
    }

    /**
     * Returns the current time in the application timezone (Asia/Kolkata).
     */
    public static LocalTime nowTime() {
        return LocalTime.now(APP_ZONE);
    }

    /**
     * Returns the current date-time in the application timezone (Asia/Kolkata).
     */
    public static LocalDateTime nowDateTime() {
        return LocalDateTime.now(APP_ZONE);
    }

    /**
     * Returns the current zoned date-time in the application timezone (Asia/Kolkata).
     */
    public static ZonedDateTime nowZoned() {
        return ZonedDateTime.now(APP_ZONE);
    }
}
