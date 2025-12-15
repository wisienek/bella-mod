package net.wisienek.bellamod.client.gui;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

public class IconButton extends AbstractWidget {

    private final Runnable onClick;
    @Nullable
    private ItemStack iconStack;

    public IconButton(int x, int y, int width, int height, @Nonnull Component tooltip,
            @Nonnull Runnable onClick, @Nullable ItemStack iconStack) {
        super(x, y, width, height, Component.empty());
        this.onClick = onClick;
        this.iconStack = iconStack;
        this.setTooltip(net.minecraft.client.gui.components.Tooltip.create(tooltip));
    }

    @Override
    protected void renderWidget(@Nonnull GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        int bg;
        if (isHoveredOrFocused())
            bg = 0xFF555555;
        else
            bg = 0xFF404040;

        int x = getX();
        int y = getY();
        int w = width;
        int h = height;

        g.fill(x, y, x + w, y + h, bg);
        g.fill(x, y, x + w, y + 1, 0xFF000000);
        g.fill(x, y + h - 1, x + w, y + h, 0xFFFFFFFF);
        g.fill(x, y, x + 1, y + h, 0xFF000000);
        g.fill(x + w - 1, y, x + w, y + h, 0xFFFFFFFF);

        ItemStack stack = this.iconStack;
        if (stack != null && !stack.isEmpty()) {
            int iconX = getX() + (width - 16) / 2;
            int iconY = getY() + (height - 16) / 2;
            g.renderItem(stack, iconX, iconY);
            g.renderItemDecorations(Minecraft.getInstance().font, stack, iconX, iconY);
        }
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (!active || !visible)
            return false;
        if (button == 0 && isHoveredOrFocused()) {
            onClick.run();
            return true;
        }
        return false;
    }

    @Override
    protected void updateWidgetNarration(@Nonnull NarrationElementOutput narration) {
    }
}
