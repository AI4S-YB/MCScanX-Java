package org.mcscanx.output;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.util.Locale;

/**
 * Formatting helpers that mirror the C stdio patterns used by the original MCScanX output.
 */
public final class CStyleFormatter {

    private CStyleFormatter() {
    }

    public static String formatGeneral(double value) {
        return formatGeneral(value, 6);
    }

    public static String formatGeneral(double value, int precision) {
        if (Double.isNaN(value) || Double.isInfinite(value)) {
            return Double.toString(value);
        }

        if (precision <= 0) {
            precision = 1;
        }

        if (value == 0.0d) {
            return "0";
        }

        double absValue = Math.abs(value);
        int exponent = (int) Math.floor(Math.log10(absValue));
        boolean scientific = exponent < -4 || exponent >= precision;

        return scientific
                ? formatScientific(value, precision, exponent)
                : formatFixed(value, precision, exponent);
    }

    public static String formatPaddedGeneral(double value, int width, int precision) {
        String text = formatGeneral(value, precision);
        if (text.length() >= width) {
            return text;
        }
        return " ".repeat(width - text.length()) + text;
    }

    public static String formatFixedOneDecimal(double value) {
        return String.format(Locale.US, "%.1f", value);
    }

    private static String formatScientific(double value, int precision, int exponent) {
        String sign = value < 0 ? "-" : "";
        BigDecimal mantissa = new BigDecimal(Math.abs(value)).movePointLeft(exponent);
        mantissa = mantissa.round(new MathContext(precision, RoundingMode.HALF_UP));

        if (mantissa.compareTo(BigDecimal.TEN) >= 0) {
            mantissa = mantissa.movePointLeft(1);
            exponent++;
        }

        return sign + trimTrailingZeros(mantissa.toPlainString()) + "e" + formatExponent(exponent);
    }

    private static String formatFixed(double value, int precision, int exponent) {
        int digitsAfterDecimal = Math.max(0, precision - exponent - 1);
        BigDecimal rounded = new BigDecimal(value).setScale(digitsAfterDecimal, RoundingMode.HALF_UP);
        return trimTrailingZeros(rounded.toPlainString());
    }

    private static String trimTrailingZeros(String text) {
        if (text.indexOf('.') < 0) {
            return text;
        }

        int end = text.length();
        while (end > 0 && text.charAt(end - 1) == '0') {
            end--;
        }
        if (end > 0 && text.charAt(end - 1) == '.') {
            end--;
        }
        return text.substring(0, end);
    }

    private static String formatExponent(int exponent) {
        String sign = exponent < 0 ? "-" : "+";
        int abs = Math.abs(exponent);
        if (abs < 10) {
            return sign + "0" + abs;
        }
        return sign + abs;
    }
}
