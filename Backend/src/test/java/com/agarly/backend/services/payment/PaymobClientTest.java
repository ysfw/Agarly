package com.agarly.backend.services.payment;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class PaymobClientTest {

    @Test
    void convertsDecimalAmountsToExactPiasters() {
        assertEquals(1999, PaymobClient.toPiasters(new BigDecimal("19.99")));
        assertEquals(1, PaymobClient.toPiasters(new BigDecimal("0.01")));
        assertEquals(10000, PaymobClient.toPiasters(new BigDecimal("100")));
        assertEquals(1235, PaymobClient.toPiasters(new BigDecimal("12.345")));
    }

    @Test
    void rejectsNullAmount() {
        assertThrows(IllegalArgumentException.class, () -> PaymobClient.toPiasters(null));
    }
}
