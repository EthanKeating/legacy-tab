package dev.eths.legacytab.util;

import org.bukkit.ChatColor;

import java.util.List;
import java.util.stream.Collectors;

public final class ColorUtil {

    /** The longest team prefix or suffix a 1.7 client accepts. */
    private static final int MAX_AFFIX_LENGTH = 16;

    private ColorUtil() {
    }

    /** Turns {@code &} color codes into real ones. */
    public static String translate(String text) {
        return ChatColor.translateAlternateColorCodes('&', text);
    }

    /** @return a new list with every line translated */
    public static List<String> translate(List<String> lines) {
        return lines.stream().map(ColorUtil::translate).collect(Collectors.toList());
    }

    /**
     * Splits {@code text} into a team prefix and suffix of up to 16 characters each, carrying the active colors over
     * to the suffix. Anything longer is cut off.
     */
    public static Pair<String, String> splitLine(String text) {
        String line = translate(text);
        if (line.length() <= MAX_AFFIX_LENGTH) {
            return new Pair<>(line, "");
        }

        String prefix = truncate(line, MAX_AFFIX_LENGTH);
        String suffix = truncate(ChatColor.getLastColors(prefix) + line.substring(prefix.length()), MAX_AFFIX_LENGTH);
        return new Pair<>(prefix, suffix);
    }

    /** Cuts {@code text} to {@code maxLength} without leaving half a color code at the end. */
    private static String truncate(String text, int maxLength) {
        if (text.length() <= maxLength) {
            return text;
        }

        boolean endsMidCode = text.charAt(maxLength - 1) == ChatColor.COLOR_CHAR;
        return text.substring(0, endsMidCode ? maxLength - 1 : maxLength);
    }
}
