package net.wisienek.bellamod.util;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Helpers for text normalization and legacy Minecraft formatting codes.
 */
public final class TextSanitizer {

    private static final Pattern DIACRITICS = Pattern.compile("\\p{M}+");
    private static final Pattern LEGACY_CODES = Pattern.compile("(?i)[&§][0-9A-FK-OR]");
    private static final Pattern NON_SLUG = Pattern.compile("[^a-z0-9]+");
    private static final Pattern MULTI_HYPHEN = Pattern.compile("-{2,}");

    private TextSanitizer() {
    }

    /**
     * Converts ampersand legacy color codes (e.g. &e&l) to section sign codes
     * that the font renderer understands.
     */
    public static String colorizeLegacy(String input) {
        if (input == null || input.isEmpty()) {
            return "";
        }
        return input.replace('&', '§');
    }

    /**
     * Removes legacy formatting codes (& or § based) from text.
     */
    public static String stripLegacyFormatting(String input) {
        if (input == null || input.isEmpty()) {
            return "";
        }
        return LEGACY_CODES.matcher(input).replaceAll("");
    }

    /**
     * Creates a slug suitable for IDs and filenames.
     */
    public static String slugify(String input) {
        if (input == null) {
            return "";
        }
        String stripped = LEGACY_CODES.matcher(input).replaceAll("");
        String normalized = Normalizer.normalize(stripped, Normalizer.Form.NFD)
                .toLowerCase(Locale.ROOT);
        normalized = DIACRITICS.matcher(normalized).replaceAll("");
        String slug = NON_SLUG.matcher(normalized).replaceAll("-");
        slug = MULTI_HYPHEN.matcher(slug).replaceAll("-");
        slug = trimHyphens(slug);
        if (slug.length() > 64) {
            slug = trimHyphens(slug.substring(0, 64));
        }
        return slug;
    }

    private static String trimHyphens(String value) {
        int start = 0;
        int end = value.length();
        while (start < end && value.charAt(start) == '-') {
            start++;
        }
        while (end > start && value.charAt(end - 1) == '-') {
            end--;
        }
        return value.substring(start, end);
    }

    /**
     * Parses UUID strings defensively, skipping invalid entries.
     */
    public static List<UUID> parseUuidList(List<String> values) {
        List<UUID> out = new ArrayList<>();
        if (values == null) {
            return out;
        }
        for (String raw : values) {
            if (raw == null || raw.isBlank()) {
                continue;
            }
            try {
                out.add(UUID.fromString(raw.trim()));
            } catch (IllegalArgumentException ignored) {
                // skip invalid UUIDs
            }
        }
        return out;
    }

    /**
     * Converts ampersand legacy color codes (e.g. &e&l) to section sign codes.
     * Alias for colorizeLegacy for consistency with existing code.
     */
    public static String applyFormattingCodes(String text) {
        return colorizeLegacy(text);
    }

    /**
     * Checks if a string is likely a URL by checking if it starts with http:// or
     * https://.
     */
    public static boolean isLikelyUrl(String value) {
        if (value == null || value.isEmpty()) {
            return false;
        }
        String v = value.trim().toLowerCase();
        return v.startsWith("http://") || v.startsWith("https://");
    }

    /**
     * Processes multiline text, resetting formatting at the start of each new
     * paragraph
     * (after a newline) to prevent formatting from carrying over between
     * paragraphs.
     * Empty lines are preserved.
     * 
     * @param text The text to process
     * @return Array of paragraphs with formatting reset codes inserted where needed
     */
    public static String[] processMultilineText(String text) {
        if (text == null || text.isEmpty()) {
            return new String[0];
        }
        String formatted = applyFormattingCodes(text);
        String[] paragraphs = formatted.split("\n", -1);
        for (int i = 0; i < paragraphs.length; i++) {
            if (i > 0 && !paragraphs[i].isEmpty()) {
                paragraphs[i] = "§r" + paragraphs[i];
            }
        }
        return paragraphs;
    }
}
