package bob.donutprofit;

import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

/** Reads payment lines from chat and rebuilds them with colours. */
final class Pay {
    private Pay() {}

    private static final String AMT = "(\\$\\s?(\\d[\\d,]*(?:\\.\\d+)?)\\s?([KkMmBbTt]?)(?![A-Za-z]))";
    private static final Pattern RECEIVED = Pattern.compile("^([.\\w]{1,32}) paid you " + AMT + "\\s*$");
    private static final Pattern SENT = Pattern.compile("^You paid ([.\\w]{1,32}) " + AMT + "(.*)$");
    private static final Pattern TAX = Pattern.compile("\\+\\s*\\$\\s?(\\d[\\d,]*(?:\\.\\d+)?)\\s?([KkMmBbTt]?)(?![A-Za-z])");

    record Payment(boolean received, String name, String amountText, long amount, long tax, String rest) {}

    static Payment parse(String raw) {
        String msg = raw.strip();
        Matcher m = RECEIVED.matcher(msg);
        if (m.matches()) {
            return new Payment(true, m.group(1), m.group(2), Money.toNumber(m.group(3), m.group(4)), 0L, "");
        }
        m = SENT.matcher(msg);
        if (m.matches()) {
            String rest = m.group(5).strip();
            long tax = 0L;
            Matcher t = TAX.matcher(rest);
            if (t.find()) tax = Money.toNumber(t.group(1), t.group(2));
            return new Payment(false, m.group(1), m.group(2), Money.toNumber(m.group(3), m.group(4)), tax, rest);
        }
        return null;
    }

    private static MutableComponent colored(String text, int rgb, boolean bold) {
        return Component.literal(text).withStyle(s -> s.withColor(rgb).withBold(Boolean.valueOf(bold)));
    }

    private static String cleanAmount(String amountText) {
        return "$" + amountText.replace("$", "").strip();
    }

    /** The recoloured version of a payment line. */
    static Component recolor(Payment p) {
        Prefs c = Prefs.get();
        String amount = cleanAmount(p.amountText());
        if (p.received()) {
            return Component.literal("")
                .append(colored(p.name(), c.nameColor, c.nameBold))
                .append(Component.literal(" paid you "))
                .append(colored(amount, c.receivedColor, c.amountBold));
        }
        MutableComponent line = Component.literal("You paid ")
            .append(colored(p.name(), c.nameColor, c.nameBold))
            .append(Component.literal(" "))
            .append(colored(amount, c.sentColor, c.amountBold));
        if (p.rest() != null && !p.rest().isBlank()) {
            line.append(Component.literal(" "));
            line.append(c.colorTax ? colored(p.rest().strip(), c.taxColor, false) : Component.literal(p.rest().strip()));
        }
        return line;
    }
}
