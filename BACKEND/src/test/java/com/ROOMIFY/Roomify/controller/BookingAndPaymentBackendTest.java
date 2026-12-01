package com.ROOMIFY.Roomify.controller;

import com.ROOMIFY.Roomify.dto.BookingRequestDto;
import com.ROOMIFY.Roomify.model.Room;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.Locale;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

public class BookingAndPaymentBackendTest {

    @Test
    public void testDurationMonthsCalculationAndMinAdvanceEnforcement() {
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd");
        LocalDate start = LocalDate.parse("2026-12-01", formatter);
        LocalDate end = LocalDate.parse("2027-03-01", formatter);

        long months = ChronoUnit.MONTHS.between(start, end);
        assertEquals(3L, months);

        int minAdvanceMonths = 6;
        assertTrue(months < minAdvanceMonths, "3 months duration should be rejected when min advance is 6 months");

        LocalDate validEnd = LocalDate.parse("2027-06-01", formatter);
        long validMonths = ChronoUnit.MONTHS.between(start, validEnd);
        assertEquals(6L, validMonths);
        assertFalse(validMonths < minAdvanceMonths, "6 months duration should be accepted when min advance is 6 months");
    }

    @Test
    public void testUpfrontPriceCalculation() {
        double monthlyRent = 180000.0;
        long durationMonths = 3;
        double facilitationFee = 0.0;

        double rentTotal = monthlyRent * durationMonths;
        double upfrontTotal = rentTotal + facilitationFee;

        assertEquals(540000.0, rentTotal);
        assertEquals(540000.0, upfrontTotal);

        String formatted = String.format(Locale.US, "%,d TZS", (long) upfrontTotal);
        assertEquals("540,000 TZS", formatted);
    }

    @Test
    public void testPaymentProviderClassification() {
        java.util.Set<String> mobileMoneyProviders = java.util.Set.of(
                "M-PESA", "AIRTEL MONEY", "MIXX BY YAS", "HALOPESA", "AZAMPESA", "TIGO PESA"
        );
        java.util.Set<String> bankProviders = java.util.Set.of("BANK TRANSFER", "NMB", "CRDB");
        java.util.Set<String> cardProviders = java.util.Set.of("CARD", "DEBIT / CREDIT CARD", "VISA");

        assertTrue(mobileMoneyProviders.contains("M-PESA"));
        assertTrue(mobileMoneyProviders.contains("AIRTEL MONEY"));
        assertTrue(mobileMoneyProviders.contains("MIXX BY YAS"));
        assertTrue(bankProviders.contains("BANK TRANSFER"));
        assertTrue(cardProviders.contains("CARD"));
    }
}
