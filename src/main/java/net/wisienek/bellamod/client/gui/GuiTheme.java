package net.wisienek.bellamod.client.gui;

import net.minecraft.client.gui.GuiGraphics;

/**
 * Shared color palette and drawing helpers for all trader / NPC screens.
 * Tweak values here to re-skin every panel at once.
 */
public final class GuiTheme {

    // ── Panel backgrounds ──────────────────────────────────────────
    public static final int PANEL_BG = 0xFF1E1E1E;
    public static final int TITLE_BAR_BG = 0xFF2E2E2E;
    public static final int INV_PANEL_BG = 0xFF262626;

    // ── Borders ────────────────────────────────────────────────────
    public static final int PANEL_BORDER = 0xFF555555;
    public static final int INV_BORDER = 0xFF4A4A4A;
    public static final int DIVIDER = 0xFF444444;
    public static final int SEPARATOR = 0xFF383838;

    // ── Slot visuals ───────────────────────────────────────────────
    public static final int SLOT_BG = 0xFF2C2C2C;
    public static final int SLOT_BORDER = 0xFF555555;
    public static final int FIELD_BG = 0xFF181818;
    public static final int FIELD_BORDER = 0xFF444444;

    // ── Offer rows ─────────────────────────────────────────────────
    public static final int OFFER_ROW_EVEN = 0xFF282828;
    public static final int OFFER_ROW_ODD = 0xFF232323;

    // ── Text colours ───────────────────────────────────────────────
    public static final int TITLE_TEXT = 0xFFD4AF37;
    public static final int LABEL_TEXT = 0xFFAAAAAA;
    public static final int MUTED_TEXT = 0xFF666666;
    public static final int SECONDARY_TEXT = 0xFF888888;
    public static final int REGULAR_TEXT = 0xFFCCCCCC;
    public static final int BRIGHT_TEXT = 0xFFFFFFFF;
    public static final int INV_LABEL_TEXT = 0xFF505050;
    public static final int ARROW_TEXT = 0xFF888888;
    public static final int EMPTY_TEXT = 0xFF888888;

    private GuiTheme() {
    }

    public static void drawSlotBox(GuiGraphics g, int sx, int sy) {
        g.fill(sx, sy, sx + 18, sy + 18, SLOT_BG);
        g.fill(sx, sy, sx + 18, sy + 1, SLOT_BORDER);
        g.fill(sx, sy + 17, sx + 18, sy + 18, SLOT_BORDER);
        g.fill(sx, sy, sx + 1, sy + 18, SLOT_BORDER);
        g.fill(sx + 17, sy, sx + 18, sy + 18, SLOT_BORDER);
    }

    public static void drawPanelBackground(GuiGraphics g, int x, int y, int w, int h) {
        g.fill(x, y, x + w, y + h, PANEL_BG);
        g.fill(x, y, x + w, y + 1, PANEL_BORDER);
        g.fill(x, y + h - 1, x + w, y + h, PANEL_BORDER);
        g.fill(x, y, x + 1, y + h, PANEL_BORDER);
        g.fill(x + w - 1, y, x + w, y + h, PANEL_BORDER);
    }

    public static void drawInvPanel(GuiGraphics g, int x, int y, int w, int h) {
        g.fill(x, y, x + w, y + h, INV_PANEL_BG);
        g.fill(x, y, x + w, y + 1, INV_BORDER);
        g.fill(x, y + h - 1, x + w, y + h, INV_BORDER);
        g.fill(x, y, x + 1, y + h, INV_BORDER);
        g.fill(x + w - 1, y, x + w, y + h, INV_BORDER);
    }

    public static void drawTitleBar(GuiGraphics g, int x, int y, int w) {
        g.fill(x, y, x + w, y + 22, TITLE_BAR_BG);
        g.fill(x + 4, y + 22, x + w - 4, y + 23, DIVIDER);
    }
}
