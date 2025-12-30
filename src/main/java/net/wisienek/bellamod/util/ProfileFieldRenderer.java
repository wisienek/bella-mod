package net.wisienek.bellamod.util;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.ChatFormatting;

import java.util.List;

/**
 * Renders profile fields in read mode with proper text wrapping and formatting.
 * Provides consistent rendering for labels, values, and links.
 */
public class ProfileFieldRenderer {

    private final Font font;
    private final List<LinkArea> linkAreas;

    public ProfileFieldRenderer(Font font, List<LinkArea> linkAreas) {
        this.font = font;
        this.linkAreas = linkAreas;
    }

    /**
     * Renders a labeled field with automatic text wrapping.
     * 
     * @param g        Graphics context
     * @param x        X position
     * @param y        Y position
     * @param label    Field label (grayed out)
     * @param value    Field value (white or formatted)
     * @param maxWidth Maximum width for text wrapping
     * @return Height used by this field (label + wrapped text + spacing)
     */
    public int renderField(GuiGraphics g, int x, int y, Component label, String value, int maxWidth) {
        return renderField(g, x, y, label, value, maxWidth, false);
    }

    /**
     * Renders a labeled field with automatic text wrapping and optional link
     * styling.
     * 
     * @param g         Graphics context
     * @param x         X position
     * @param y         Y position
     * @param label     Field label (grayed out)
     * @param value     Field value (white or formatted)
     * @param maxWidth  Maximum width for text wrapping
     * @param forceLink Force link styling (underline + blue color + icon)
     * @return Height used by this field (label + wrapped text + spacing)
     */
    public int renderField(GuiGraphics g, int x, int y, Component label, String value, int maxWidth,
            boolean forceLink) {
        int lineHeight = font.lineHeight;

        // Render label
        g.drawString(font, label, x, y, 0xA0A0A0, false);

        // Format and wrap value text
        String formatted = TextSanitizer.applyFormattingCodes(value != null ? value : "");
        String[] paragraphs = formatted.split("\n", -1);
        boolean isLink = forceLink || TextSanitizer.isLikelyUrl(value);

        int textY = y + lineHeight + 2;
        int drawnLines = 0;

        for (String para : paragraphs) {
            Component comp = isLink
                    ? Component.literal(para).withStyle(Style.EMPTY.withUnderlined(true).withColor(ChatFormatting.BLUE))
                    : Component.literal(para);

            List<FormattedCharSequence> lines = font.split(comp, maxWidth);
            if (lines.isEmpty()) {
                lines = List.of(FormattedCharSequence.forward("", Style.EMPTY));
            }

            for (FormattedCharSequence seq : lines) {
                int lineY = textY + drawnLines * lineHeight;
                int lineWidth = font.width(seq);
                int textColor = isLink ? 0xFF0088FF : 0xFFFFFF;

                // Render text
                g.drawString(font, seq, x, lineY, textColor, false);

                if (isLink) {
                    // Add link icon (paper icon)
                    int iconSize = 16;
                    int iconX = x + lineWidth + 4;
                    int iconY = lineY + (lineHeight - iconSize) / 2;
                    ItemStack linkIcon = new ItemStack(Items.PAPER);
                    g.renderItem(linkIcon, iconX, iconY);
                    g.renderItemDecorations(font, linkIcon, iconX, iconY);

                    // Register clickable area
                    String urlValue = (value != null ? value : "").trim();
                    linkAreas.add(
                            new LinkArea(x, lineY, x + lineWidth + iconSize + 6, lineY + lineHeight, urlValue));
                }
                drawnLines++;
            }
        }

        // Return total height used (label + gap + text lines + bottom spacing)
        return lineHeight + 2 + drawnLines * lineHeight + 14;
    }

    /**
     * Measures the height a field would use without rendering it.
     * Used for scroll calculations.
     */
    public int measureFieldHeight(String value, int maxWidth) {
        int lineHeight = font.lineHeight;
        String formatted = TextSanitizer.applyFormattingCodes(value != null ? value : "");
        String[] paragraphs = formatted.split("\n", -1);

        int linesCount = 0;
        for (String para : paragraphs) {
            List<FormattedCharSequence> lines = font.split(Component.literal(para), maxWidth);
            if (lines.isEmpty()) {
                lines = List.of(FormattedCharSequence.forward("", Style.EMPTY));
            }
            linesCount += lines.size();
        }

        return lineHeight + 2 + linesCount * lineHeight + 14;
    }

    /**
     * Represents a clickable link area in the UI.
     */
    public static class LinkArea {
        public final int x1, y1, x2, y2;
        public final String url;

        public LinkArea(int x1, int y1, int x2, int y2, String url) {
            this.x1 = x1;
            this.y1 = y1;
            this.x2 = x2;
            this.y2 = y2;
            this.url = url;
        }
    }
}