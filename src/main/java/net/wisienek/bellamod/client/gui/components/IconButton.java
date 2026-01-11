package net.wisienek.bellamod.client.gui.components;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

public class IconButton extends AbstractWidget {

    private final Runnable onClick;
    @Nullable
    private ItemStack iconStack;
    @Nonnull
    private final Component textComponent;
    private boolean isPressed = false;

    public IconButton(int x, int y, int width, int height, @Nonnull Component tooltip,
            @Nonnull Runnable onClick, @Nullable ItemStack iconStack) {
        super(x, y, width, height, Component.empty());
        this.onClick = onClick;
        this.iconStack = iconStack;
        this.textComponent = tooltip;
        this.setTooltip(net.minecraft.client.gui.components.Tooltip.create(tooltip));
    }

    @Override
    protected void renderWidget(@Nonnull GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        int x = getX();
        int y = getY();
        int w = width;
        int h = height;

        boolean hovered = isHoveredOrFocused();
        boolean pressed = isPressed;

        int bgTop, bgBottom;
        if (!active) {
            bgTop = 0xFF404040;
            bgBottom = 0xFF303030;
        } else if (pressed) {
            bgTop = 0xFF404040;
            bgBottom = 0xFF303030;
        } else if (hovered) {
            bgTop = 0xFF707070;
            bgBottom = 0xFF606060;
        } else {
            bgTop = 0xFF606060;
            bgBottom = 0xFF505050;
        }

        for (int i = 0; i < h; i++) {
            float ratio = (float) i / h;
            int r = (int) (((bgTop >> 16) & 0xFF) * (1 - ratio) + ((bgBottom >> 16) & 0xFF) * ratio);
            int gr = (int) (((bgTop >> 8) & 0xFF) * (1 - ratio) + ((bgBottom >> 8) & 0xFF) * ratio);
            int b = (int) ((bgTop & 0xFF) * (1 - ratio) + (bgBottom & 0xFF) * ratio);
            int color = 0xFF000000 | (r << 16) | (gr << 8) | b;
            g.fill(x, y + i, x + w, y + i + 1, color);
        }

        int borderLight, borderDark;
        if (pressed) {
            borderLight = 0xFF303030;
            borderDark = 0xFF707070;
        } else {
            borderLight = 0xFF8A8A8A;
            borderDark = 0xFF2A2A2A;
        }

        g.fill(x, y, x + w, y + 1, pressed ? borderDark : borderLight);
        g.fill(x, y + h - 1, x + w, y + h, pressed ? borderLight : borderDark);
        g.fill(x, y, x + 1, y + h, pressed ? borderDark : borderLight);
        g.fill(x + w - 1, y, x + w, y + h, pressed ? borderLight : borderDark);

        int offsetX = isPressed ? 1 : 0;
        int offsetY = isPressed ? 1 : 0;

        ItemStack stack = this.iconStack;
        if (stack != null && !stack.isEmpty()) {
            int iconX = getX() + (width - 16) / 2 + offsetX;
            int iconY = getY() + (height - 16) / 2 + offsetY;
            g.renderItem(stack, iconX, iconY);
            g.renderItemDecorations(Minecraft.getInstance().font, stack, iconX, iconY);
        } else {
            Font font = Minecraft.getInstance().font;
            int textColor = active ? 0xFFFFFF : 0xA0A0A0;
            int textWidth = font.width(textComponent);
            int textX = getX() + (width - textWidth) / 2 + offsetX;
            int textY = getY() + (height - font.lineHeight) / 2 + offsetY;
            g.drawString(font, textComponent, textX, textY, textColor, false);
        }
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (!active || !visible)
            return false;
        if (button == 0 && isHoveredOrFocused()) {
            isPressed = true;
            onClick.run();
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        if (button == 0) {
            isPressed = false;
        }
        return super.mouseReleased(mx, my, button);
    }

    @Override
    protected void updateWidgetNarration(@Nonnull NarrationElementOutput narration) {
    }
}
