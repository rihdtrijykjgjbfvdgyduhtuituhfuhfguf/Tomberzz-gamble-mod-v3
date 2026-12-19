package bob.donutprofit;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Adds /sell income and shop purchases to the profit. */
final class Trackers {
    private Trackers() {}

    private static final Pattern SOLD = Pattern.compile("(?i)\\bsold\\b.*?\\$\\s?(\\d[\\d,]*(?:\\.\\d+)?)\\s?([KMBT]?)(?![A-Za-z])");
    private static final Pattern BOUGHT = Pattern.compile("(?i)^\\W{0,3}you\\s+bought\\s+(.+?)\\s+for\\s+\\$\\s?(\\d[\\d,]*(?:\\.\\d+)?)\\s?([KMBT]?)(?![A-Za-z])");

    private static long windowEnd = 0L, closeAt = 0L;
    private static final List<Long> lines = new ArrayList<>();
    private static String lastBuyText = "";
    private static long lastBuyMs = 0L;

    // ---- selling

    static void onCommand(String lower) {
        if (!Prefs.get().sellCount) return;
        if (lower.equals("sell") || lower.startsWith("sell ")) {
            lines.clear();
            windowEnd = System.currentTimeMillis() + 3500L;
            closeAt = windowEnd;
        }
    }

    static void onMessage(String text) {
        Prefs c = Prefs.get();
        long now = System.currentTimeMillis();
        if (c.buyCount) checkBuy(text.strip(), now);
        if (!c.sellCount) return;
        boolean inWindow = now < windowEnd;
        String t = text.strip();
        long amt = -1L;
        boolean viaSold = false;
        Matcher m = SOLD.matcher(t);
        if (m.find()) {
            amt = Money.toNumber(m.group(1), m.group(2));
            viaSold = true;
        } else if (inWindow) {
            amt = Money.parse(t.startsWith("+") ? t.substring(1).strip() : t);
        }
        if (amt <= 0) return;
        if (!inWindow) {
            if (viaSold && c.sellAnyTime) commitSell(amt);
            return;
        }
        lines.add(amt);
        closeAt = Math.max(closeAt, now + 1200L);
        windowEnd = Math.max(windowEnd, now + 800L);
    }

    static void tick() {
        if (lines.isEmpty() || System.currentTimeMillis() < closeAt) return;
        long v = 0L;
        switch (Prefs.get().sellMode) {
            case "last" -> v = lines.get(lines.size() - 1);
            case "sum" -> { for (long l : lines) v += l; }
            default -> { for (long l : lines) v = Math.max(v, l); }
        }
        lines.clear();
        commitSell(v);
    }

    private static void commitSell(long v) {
        if (v <= 0) return;
        if (Stats.tracking) {
            Stats.add(v);
            Notices.push("Sell +$" + Money.fmt(v) + " added to profit", 0x7CFF3A);
        } else {
            Notices.push("Sell $" + Money.fmt(v) + " (profit counting is paused)", 0xAAAAAA);
        }
    }

    // ---- buying

    private static void checkBuy(String t, long now) {
        Matcher m = BOUGHT.matcher(t);
        if (!m.find()) return;
        if (t.equals(lastBuyText) && now - lastBuyMs < 400L) return;
        lastBuyText = t;
        lastBuyMs = now;
        long amt = Money.toNumber(m.group(2), m.group(3));
        if (amt <= 0) return;
        String item = m.group(1).strip();
        if (item.length() > 40) item = item.substring(0, 40) + "...";
        if (Stats.tracking) {
            Stats.add(-amt);
            Notices.push("Bought " + item + ": -$" + Money.fmt(amt) + " from profit", 0xFF6B6B);
        } else {
            Notices.push("Bought " + item + " for $" + Money.fmt(amt) + " (profit counting is paused)", 0xAAAAAA);
        }
    }
}
