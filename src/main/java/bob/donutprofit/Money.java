package bob.donutprofit;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Amount parsing and formatting with K, M, B, T suffixes. */
final class Money {
    private Money() {}

    private static final Pattern BARE = Pattern.compile("^\\$?\\s?(\\d[\\d,]*(?:\\.\\d+)?)\\s?([KkMmBbTt]?)$");

    static long mult(String unit) {
        if (unit == null) return 1L;
        switch (unit.toUpperCase(Locale.ROOT)) {
            case "K": return 1_000L;
            case "M": return 1_000_000L;
            case "B": return 1_000_000_000L;
            case "T": return 1_000_000_000_000L;
            default: return 1L;
        }
    }

    static long toNumber(String num, String unit) {
        try {
            return Math.round(Double.parseDouble(num.replace(",", "")) * mult(unit));
        } catch (NumberFormatException e) {
            return -1L;
        }
    }

    /** "5m", "$1.5b", "2,000" -> number, or -1 when it is not an amount. */
    static long parse(String token) {
        if (token == null) return -1L;
        Matcher m = BARE.matcher(token.strip());
        return m.matches() ? toNumber(m.group(1), m.group(2)) : -1L;
    }

    private static String trim(double d) {
        String s = String.format(Locale.ROOT, "%.2f", d);
        if (s.contains(".")) s = s.replaceAll("0+$", "").replaceAll("\\.$", "");
        return s;
    }

    static String fmt(long v) {
        long a = Math.abs(v);
        if (a >= 1_000_000_000_000L) return trim(a / 1e12) + "T";
        if (a >= 1_000_000_000L) return trim(a / 1e9) + "B";
        if (a >= 1_000_000L) return trim(a / 1e6) + "M";
        if (a >= 1_000L) return trim(a / 1e3) + "K";
        return Long.toString(a);
    }

    static String signed(long v) {
        return (v > 0 ? "+" : v < 0 ? "-" : "") + "$" + fmt(v);
    }
}
