package com.posbakery.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class CurrencyFormatterTest {
    @Test
    void formatsZeroWhenNull() {
        assertEquals("Rp 0", CurrencyFormatter.formatIdr(null));
    }

    @Test
    void formatsRupiahAmount() {
        String formatted = CurrencyFormatter.formatIdr(new BigDecimal("25000"));
        assertTrue(formatted.contains("25.000") || formatted.contains("25,000"));
    }
}
