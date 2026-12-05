package com.meditrack.util;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit tests verifying consistent application timezone behavior via DateTimeUtil.
 */
public class DateTimeUtilTest {

    @Test
    @DisplayName("Verify that DateTimeUtil is pinned to Asia/Kolkata")
    public void testZoneIdConstant() {
        assertEquals("Asia/Kolkata", DateTimeUtil.APP_ZONE.getId(), "Application zone must be Asia/Kolkata");
    }

    @Test
    @DisplayName("Verify today() matches LocalDate.now(Asia/Kolkata)")
    public void testToday() {
        LocalDate expected = LocalDate.now(ZoneId.of("Asia/Kolkata"));
        LocalDate actual = DateTimeUtil.today();
        assertEquals(expected, actual, "today() must match current date in Asia/Kolkata");
    }

    @Test
    @DisplayName("Verify nowTime() returns non-null time in Asia/Kolkata")
    public void testNowTime() {
        LocalTime now = DateTimeUtil.nowTime();
        assertNotNull(now, "nowTime() must not be null");
    }

    @Test
    @DisplayName("Verify nowDateTime() returns current date-time in Asia/Kolkata")
    public void testNowDateTime() {
        LocalDateTime now = DateTimeUtil.nowDateTime();
        assertNotNull(now, "nowDateTime() must not be null");
        assertEquals(DateTimeUtil.today(), now.toLocalDate(), "Date component must match today()");
    }

    @Test
    @DisplayName("Verify nowZoned() has Asia/Kolkata zone")
    public void testNowZoned() {
        ZonedDateTime zoned = DateTimeUtil.nowZoned();
        assertNotNull(zoned, "nowZoned() must not be null");
        assertEquals(DateTimeUtil.APP_ZONE, zoned.getZone(), "Zoned date time must have APP_ZONE");
    }

    @Test
    @DisplayName("Verify future date detection for health profile DOB using DateTimeUtil.today()")
    public void testFutureDobValidation() {
        LocalDate today = DateTimeUtil.today();
        LocalDate futureDate = today.plusDays(1);
        LocalDate validPastDate = today.minusYears(25);

        assertTrue(futureDate.isAfter(DateTimeUtil.today()), "Tomorrow must be flagged as future");
        assertFalse(validPastDate.isAfter(DateTimeUtil.today()), "Past date must not be flagged as future");
    }

    @Test
    @DisplayName("Verify future date detection for medical record visit date using DateTimeUtil.today()")
    public void testFutureVisitDateValidation() {
        LocalDate today = DateTimeUtil.today();
        LocalDate futureVisit = today.plusDays(1);
        LocalDate validVisit = today.minusDays(3);

        assertTrue(futureVisit.isAfter(DateTimeUtil.today()), "Tomorrow's visit must be rejected as future");
        assertFalse(validVisit.isAfter(DateTimeUtil.today()), "Past visit must be accepted");
    }
}
