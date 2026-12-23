package com.posbakery.util;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.util.Locale;

public final class CurrencyFormatter {
    private static final Locale ID_LOCALE = Locale.of("id", "ID");

    private CurrencyFormatter() {
    }

    public static String formatIdr(BigDecimal amount) {
        if (amount == null) {
            return "Rp 0";
        }
        NumberFormat nf = NumberFormat.getCurrencyInstance(ID_LOCALE);
        nf.setMaximumFractionDigits(0);
        return nf.format(amount);
    }
}
