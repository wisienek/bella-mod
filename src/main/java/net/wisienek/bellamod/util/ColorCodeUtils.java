package net.wisienek.bellamod.util;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;

/**
 * Parses &-prefixed color codes (e.g. &a, &c) into Minecraft Component with
 * styling.
 */
public final class ColorCodeUtils {

    private static final char AMPERSAND = '&';
    private static final char SECTION = '§';

    private ColorCodeUtils() {
    }

    /**
     * Converts a string containing & color codes to a styled Component.
     * Supports standard Minecraft color codes: &0-9, &a-f, &l, &o, &n, &m, &k, &r.
     */
    public static Component parse(String text) {
        if (text == null || text.isEmpty())
            return Component.empty();
        MutableComponent result = Component.empty();
        Style style = Style.EMPTY;
        StringBuilder current = new StringBuilder();
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == AMPERSAND && i + 1 < text.length()) {
                if (current.length() > 0) {
                    result.append(Component.literal(current.toString()).withStyle(style));
                    current.setLength(0);
                }
                char code = text.charAt(++i);
                ChatFormatting format = ChatFormatting.getByCode(code);
                if (format != null)
                    style = style.applyFormat(format);
                else
                    current.append(AMPERSAND).append(code);
            } else {
                current.append(c);
            }
        }
        if (current.length() > 0)
            result.append(Component.literal(current.toString()).withStyle(style));
        return result;
    }

    /**
     * Converts & to § in the string (for use where plain string with § is
     * expected).
     */
    public static String ampersandToSection(String text) {
        if (text == null)
            return "";
        return text.replace(AMPERSAND, SECTION);
    }
}
