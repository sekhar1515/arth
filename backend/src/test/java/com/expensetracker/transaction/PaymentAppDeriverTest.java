package com.expensetracker.transaction;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PaymentAppDeriverTest {

    @Test
    void derivesAppFromDescriptionAndNotes() {
        assertEquals("super.money", PaymentAppDeriver.derive("UPI via super.money").orElseThrow());
        assertEquals("PhonePe", PaymentAppDeriver.derive(null, "Paid using PhonePe").orElseThrow());
        assertEquals("Google Pay", PaymentAppDeriver.derive("GPay payment to shop").orElseThrow());
        assertEquals("Paytm", PaymentAppDeriver.derive("UPI/123/merchant@ptyes").orElseThrow());
    }

    @Test
    void storedProviderWinsAndUnknownStaysUnknown() {
        assertEquals("CRED", PaymentAppDeriver.effectiveProvider("CRED", "UPI via super.money"));
        assertNull(PaymentAppDeriver.effectiveProvider(null, "UPI/DR/123/SWIGGY"));
        assertTrue(PaymentAppDeriver.derive((String) null).isEmpty());
    }
}
