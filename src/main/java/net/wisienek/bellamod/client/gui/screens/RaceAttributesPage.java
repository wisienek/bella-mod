package net.wisienek.bellamod.client.gui.screens;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Renderable;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.wisienek.bellamod.client.RaceCreationData;
import net.wisienek.bellamod.client.gui.components.IconButton;
import net.wisienek.bellamod.data.RaceAttribute;

import javax.annotation.Nonnull;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Page for managing race attributes (positive and negative).
 */
public class RaceAttributesPage {

    private static final int FIELD_HEIGHT = 18;
    private static final int ROW_SPACING = 30;
    private static final int LIST_START_OFFSET = 40; // Space for add buttons + spacing
    private static final int LIST_BOTTOM_MARGIN = 60; // Space for action buttons at bottom

    private final RaceCreationScreen parent;
    private final RaceCreationData data;
    private final Font font;
    private final int x;
    private final int y;
    private final int width;
    private final int availableHeight;

    private final List<AttributeEntry> entries = new ArrayList<>();
    private final List<Renderable> listWidgets = new ArrayList<>();
    private Consumer<Renderable> addWidgetConsumer;

    public RaceAttributesPage(RaceCreationScreen parent, RaceCreationData data, Font font,
            int x, int y, int width, int availableHeight) {
        this.parent = parent;
        this.data = data;
        this.font = font;
        this.x = x;
        this.y = y;
        this.width = width;
        this.availableHeight = Math.max(0, availableHeight - LIST_BOTTOM_MARGIN);
    }

    private IconButton addPositiveButton;
    private IconButton addNegativeButton;

    public void init(Consumer<Renderable> addWidget) {
        this.addWidgetConsumer = addWidget;
        addPositiveButton = new IconButton(x, y, width / 2 - 4, FIELD_HEIGHT,
                Component.translatable("bellamod.admin.race.create.add_positive_attribute"),
                () -> addAttribute(true), null);
        addWidget.accept(addPositiveButton);

        addNegativeButton = new IconButton(x + width / 2 + 4, y, width / 2 - 4, FIELD_HEIGHT,
                Component.translatable("bellamod.admin.race.create.add_negative_attribute"),
                () -> addAttribute(false), null);
        addWidget.accept(addNegativeButton);

        refreshList(addWidget);
    }

    public void refreshListOnly() {
        if (addWidgetConsumer != null && parent != null) {
            for (Renderable widget : listWidgets) {
                if (widget instanceof GuiEventListener) {
                    parent.removeListWidget((GuiEventListener) widget);
                }
            }
            listWidgets.clear();
            entries.clear();

            refreshList(addWidgetConsumer);
        }
    }

    private void addAttribute(boolean isPositive) {
        RaceAttribute attr = new RaceAttribute();
        attr.setPositive(isPositive);
        if (isPositive) {
            data.getPositiveAttributes().add(attr);
        } else {
            data.getNegativeAttributes().add(attr);
        }
        parent.setAttributesScrollOffset(0); // Reset scroll when adding
        refreshListOnly();
    }

    private void refreshList(Consumer<Renderable> addWidget) {
        entries.clear();
        int listStartY = y + LIST_START_OFFSET;

        // Calculate total content height
        int totalItems = data.getPositiveAttributes().size() + data.getNegativeAttributes().size();
        int totalContentHeight = totalItems * (ROW_SPACING + 5);
        int maxScroll = Math.max(0, totalContentHeight - availableHeight);

        // Get and clamp scroll offset from parent
        int scrollOffset = parent.getAttributesScrollOffset();
        scrollOffset = Math.max(0, Math.min(maxScroll, scrollOffset));
        parent.setAttributesScrollOffset(scrollOffset);

        int currentY = listStartY - scrollOffset;

        // Positive attributes
        for (int i = 0; i < data.getPositiveAttributes().size(); i++) {
            RaceAttribute attr = data.getPositiveAttributes().get(i);
            final int index = i;

            // Only create and show entries that are visible
            int entryBottom = currentY + FIELD_HEIGHT;
            if (entryBottom >= listStartY - 5 && currentY <= listStartY + availableHeight) {
                AttributeEntry entry = new AttributeEntry(
                        attr, x, currentY, width, FIELD_HEIGHT, true,
                        () -> deleteAttribute(index, true),
                        () -> editAttribute(index, true));
                entries.add(entry);

                addWidget.accept(entry.nameButton);
                addWidget.accept(entry.editButton);
                addWidget.accept(entry.deleteButton);

                listWidgets.add(entry.nameButton);
                listWidgets.add(entry.editButton);
                listWidgets.add(entry.deleteButton);
            }

            currentY += ROW_SPACING + 5;
        }

        // Negative attributes
        for (int i = 0; i < data.getNegativeAttributes().size(); i++) {
            RaceAttribute attr = data.getNegativeAttributes().get(i);
            final int index = i;

            // Only create and show entries that are visible
            int entryBottom = currentY + FIELD_HEIGHT;
            if (entryBottom >= listStartY - 5 && currentY <= listStartY + availableHeight) {
                AttributeEntry entry = new AttributeEntry(
                        attr, x, currentY, width, FIELD_HEIGHT, false,
                        () -> deleteAttribute(index, false),
                        () -> editAttribute(index, false));
                entries.add(entry);

                addWidget.accept(entry.nameButton);
                addWidget.accept(entry.editButton);
                addWidget.accept(entry.deleteButton);

                listWidgets.add(entry.nameButton);
                listWidgets.add(entry.editButton);
                listWidgets.add(entry.deleteButton);
            }

            currentY += ROW_SPACING + 5;
        }
    }

    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        int listStartY = y + LIST_START_OFFSET;
        int listEndY = listStartY + availableHeight;

        if (mouseX >= x && mouseX <= x + width &&
                mouseY >= listStartY && mouseY <= listEndY) {
            int totalItems = data.getPositiveAttributes().size() + data.getNegativeAttributes().size();
            int totalContentHeight = totalItems * (ROW_SPACING + 5);
            int maxScroll = Math.max(0, totalContentHeight - availableHeight);

            int scrollOffset = parent.getAttributesScrollOffset();
            int newScroll = (int) (scrollOffset - delta * 10);
            newScroll = Math.max(0, Math.min(maxScroll, newScroll));
            parent.setAttributesScrollOffset(newScroll);
            refreshListOnly();
            return true;
        }
        return false;
    }

    private void deleteAttribute(int index, boolean isPositive) {
        List<RaceAttribute> attributes = isPositive ? data.getPositiveAttributes() : data.getNegativeAttributes();
        if (index >= 0 && index < attributes.size()) {
            attributes.remove(index);
            // Adjust scroll offset if needed
            int totalItems = data.getPositiveAttributes().size() + data.getNegativeAttributes().size();
            int totalContentHeight = totalItems * (ROW_SPACING + 5);
            int maxScroll = Math.max(0, totalContentHeight - availableHeight);
            int currentScroll = parent.getAttributesScrollOffset();
            parent.setAttributesScrollOffset(Math.min(currentScroll, maxScroll));
            refreshListOnly();
        }
    }

    private void editAttribute(int index, boolean isPositive) {
        List<RaceAttribute> attributes = isPositive ? data.getPositiveAttributes() : data.getNegativeAttributes();
        if (index >= 0 && index < attributes.size()) {
            RaceAttribute attr = attributes.get(index);
            Minecraft.getInstance().setScreen(new AttributeEditScreen(parent, attr, isPositive));
        }
    }

    public void render(@Nonnull GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        if (addPositiveButton != null)
            addPositiveButton.render(g, mouseX, mouseY, partialTick);
        if (addNegativeButton != null)
            addNegativeButton.render(g, mouseX, mouseY, partialTick);
        for (AttributeEntry entry : entries) {
            String name = entry.attr.getName();
            if (name == null || name.isEmpty()) {
                name = Component.translatable("bellamod.admin.race.create.attribute.unnamed").getString();
            }
            int color = entry.isPositive ? 0x55FF55 : 0xFF5555;
            g.drawString(font, name, entry.x + 5, entry.y + 5, color, false);
        }
        for (Renderable widget : listWidgets) {
            widget.render(g, mouseX, mouseY, partialTick);
        }
    }

    private class AttributeEntry {
        final RaceAttribute attr;
        final int x, y;
        final boolean isPositive;
        final IconButton nameButton;
        final IconButton editButton;
        final IconButton deleteButton;

        AttributeEntry(RaceAttribute attr, int x, int y, int width, int height,
                boolean isPositive, Runnable onDelete, Runnable onEdit) {
            this.attr = attr;
            this.x = x;
            this.y = y;
            this.isPositive = isPositive;

            String name = attr.getName();
            if (name == null || name.isEmpty()) {
                name = Component.translatable("bellamod.admin.race.create.attribute.unnamed").getString();
            }

            this.nameButton = new IconButton(x, y, width - 60, height,
                    Component.literal(name), () -> onEdit.run(), null);

            this.editButton = new IconButton(x + width - 55, y, 25, height,
                    Component.translatable("bellamod.gui.edit"), () -> onEdit.run(),
                    new ItemStack(Items.WRITABLE_BOOK));

            this.deleteButton = new IconButton(x + width - 28, y, 25, height,
                    Component.translatable("bellamod.gui.delete"), () -> onDelete.run(),
                    new ItemStack(Items.BARRIER));
        }
    }
}