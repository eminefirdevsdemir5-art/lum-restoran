package com.lume.common.utility;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * Türkiye para birimi (TL), tarih-saat ve yıldız değerlendirme biçimlendiricileri.
 */
public final class TurkishFormatters {

    public static final Locale TR_LOCALE = Locale.forLanguageTag("tr-TR");
    public static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd.MM.yyyy");
    public static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm");
    public static final DateTimeFormatter DATE_TIME_FMT = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");

    private TurkishFormatters() {}

    public static String formatCurrency(BigDecimal amount) {
        BigDecimal safe = amount == null ? BigDecimal.ZERO : amount.setScale(2, RoundingMode.HALF_UP);
        DecimalFormatSymbols symbols = new DecimalFormatSymbols(TR_LOCALE);
        symbols.setGroupingSeparator('.');
        symbols.setDecimalSeparator(',');
        DecimalFormat df = new DecimalFormat("#,##0.00", symbols);
        return df.format(safe) + " TL";
    }

    public static String formatCurrencyCompact(BigDecimal amount) {
        BigDecimal safe = amount == null ? BigDecimal.ZERO : amount.setScale(0, RoundingMode.HALF_UP);
        DecimalFormatSymbols symbols = new DecimalFormatSymbols(TR_LOCALE);
        symbols.setGroupingSeparator('.');
        DecimalFormat df = new DecimalFormat("#,##0", symbols);
        return df.format(safe) + " TL";
    }

    public static String formatDate(LocalDate date) {
        return date == null ? "-" : date.format(DATE_FMT);
    }

    public static String formatTime(LocalTime time) {
        return time == null ? "-" : time.format(TIME_FMT);
    }

    public static String formatDateTime(LocalDateTime dateTime) {
        return dateTime == null ? "-" : dateTime.format(DATE_TIME_FMT);
    }

    public static String ratingLabel(int stars) {
        return switch (stars) {
            case 1 -> "Çok kötü";
            case 2 -> "Kötü";
            case 3 -> "Orta";
            case 4 -> "İyi";
            case 5 -> "Mükemmel";
            default -> "Değerlendirilmedi";
        };
    }

    public static BigDecimal scale(BigDecimal val) {
        return val == null ? BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP) : val.setScale(2, RoundingMode.HALF_UP);
    }

    public static BigDecimal nonNegative(BigDecimal val) {
        BigDecimal s = scale(val);
        return s.compareTo(BigDecimal.ZERO) < 0 ? BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP) : s;
    }
}
