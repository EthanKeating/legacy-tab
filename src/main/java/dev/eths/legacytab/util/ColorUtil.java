package dev.eths.legacytab.util;

import org.bukkit.ChatColor;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class ColorUtil {

    /** The longest team prefix or suffix a 1.7 client accepts. */
    public static final int MAX_AFFIX_LENGTH = 16;

    private ColorUtil() {
    }

    /** Turns {@code &} color codes into {@code §} codes, returning the original string when nothing changes. */
    public static String translate(String text) {
        int len = text.length();
        int idx = text.indexOf('&');
        if (idx == -1 || idx == len - 1) {
            return text;
        }

        char[] chars = null;
        for (int i = idx; i < len - 1; i++) {
            if (text.charAt(i) == '&') {
                char code = text.charAt(i + 1);
                if (isColorCode(code)) {
                    if (chars == null) {
                        chars = text.toCharArray();
                    }
                    chars[i] = ChatColor.COLOR_CHAR;
                    chars[i + 1] = toLowerAscii(code);
                    i++;
                }
            }
        }
        return chars == null ? text : new String(chars);
    }

    /** @return a new list with every line translated */
    public static List<String> translate(List<String> lines) {
        int size = lines.size();
        if (size == 0) {
            return Collections.emptyList();
        }
        List<String> result = new ArrayList<>(size);
        for (int i = 0; i < size; i++) {
            result.add(translate(lines.get(i)));
        }
        return result;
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

        int splitAt = line.charAt(MAX_AFFIX_LENGTH - 1) == ChatColor.COLOR_CHAR
                ? MAX_AFFIX_LENGTH - 1
                : MAX_AFFIX_LENGTH;
        String prefix = line.substring(0, splitAt);
        String suffix = buildSuffix(line, splitAt);
        return new Pair<>(prefix, suffix);
    }

    /**
     * Builds the 1.7 team suffix from the active colors at {@code splitAt} plus the remainder of {@code line},
     * truncated cleanly to {@value #MAX_AFFIX_LENGTH} characters without leaving a dangling color prefix.
     */
    private static String buildSuffix(String line, int splitAt) {
        // Active formatting state at the split point: at most 1 color + 5 formats (k, l, m, n, o) = 12 chars.
        char color = 0;
        boolean magic = false;
        boolean bold = false;
        boolean strike = false;
        boolean underline = false;
        boolean italic = false;

        for (int i = 0; i < splitAt - 1; i++) {
            if (line.charAt(i) == ChatColor.COLOR_CHAR) {
                char code = toLowerAscii(line.charAt(i + 1));
                if (isColor(code)) {
                    color = code;
                    magic = bold = strike = underline = italic = false;
                    i++;
                } else if (code == 'r') {
                    color = 'r';
                    magic = bold = strike = underline = italic = false;
                    i++;
                } else if (code == 'k') {
                    magic = true;
                    i++;
                } else if (code == 'l') {
                    bold = true;
                    i++;
                } else if (code == 'm') {
                    strike = true;
                    i++;
                } else if (code == 'n') {
                    underline = true;
                    i++;
                } else if (code == 'o') {
                    italic = true;
                    i++;
                }
            }
        }

        char[] buf = new char[MAX_AFFIX_LENGTH];
        int pos = 0;

        if (color != 0 && color != 'r') {
            buf[pos++] = ChatColor.COLOR_CHAR;
            buf[pos++] = color;
        }
        if (magic && pos + 2 <= MAX_AFFIX_LENGTH) {
            buf[pos++] = ChatColor.COLOR_CHAR;
            buf[pos++] = 'k';
        }
        if (bold && pos + 2 <= MAX_AFFIX_LENGTH) {
            buf[pos++] = ChatColor.COLOR_CHAR;
            buf[pos++] = 'l';
        }
        if (strike && pos + 2 <= MAX_AFFIX_LENGTH) {
            buf[pos++] = ChatColor.COLOR_CHAR;
            buf[pos++] = 'm';
        }
        if (underline && pos + 2 <= MAX_AFFIX_LENGTH) {
            buf[pos++] = ChatColor.COLOR_CHAR;
            buf[pos++] = 'n';
        }
        if (italic && pos + 2 <= MAX_AFFIX_LENGTH) {
            buf[pos++] = ChatColor.COLOR_CHAR;
            buf[pos++] = 'o';
        }

        int remaining = line.length() - splitAt;
        int copyLen = Math.min(remaining, MAX_AFFIX_LENGTH - pos);
        if (copyLen > 0) {
            line.getChars(splitAt, splitAt + copyLen, buf, pos);
            pos += copyLen;
        }

        if (pos == MAX_AFFIX_LENGTH && buf[MAX_AFFIX_LENGTH - 1] == ChatColor.COLOR_CHAR) {
            pos--;
        }
        return new String(buf, 0, pos);
    }

    private static boolean isColor(char c) {
        return (c >= '0' && c <= '9') || (c >= 'a' && c <= 'f');
    }

    private static boolean isColorCode(char c) {
        char lower = toLowerAscii(c);
        return (lower >= '0' && lower <= '9')
                || (lower >= 'a' && lower <= 'f')
                || (lower >= 'k' && lower <= 'o')
                || lower == 'r';
    }

    private static char toLowerAscii(char c) {
        return (c >= 'A' && c <= 'Z') ? (char) (c + 32) : c;
    }
}
