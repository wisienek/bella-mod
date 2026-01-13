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
import net.wisienek.bellamod.data.RaceSpecialization;

import javax.annotation.Nonnull;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Page for managing race specializations.
 */
public class RaceSpecializationsPage {

    private static final int FIELD_HEIGHT = 18;
    private static final int ROW_SPACING = 30;
    private static final int LIST_START_OFFSET = 40; // Space for add button + spacing
    private static final int LIST_BOTTOM_MARGIN = 60; // Space for action buttons at bottom

    private final RaceCreationScreen parent;
    private final RaceCreationData data;
    private final int x;
    private final int y;
    private final int width;
    private final int availableHeight;

    private final List<SpecializationEntry> entries = new ArrayList<>();
    private final List<Renderable> listWidgets = new ArrayList<>();
    private Consumer<Renderable> addWidgetConsumer;

    public RaceSpecializationsPage(RaceCreationScreen parent, RaceCreationData data, Font font,
            int x, int y, int width, int availableHeight) {
        this.parent = parent;
        this.data = data;
        this.x = x;
        this.y = y;
        this.width = width;
        this.availableHeight = Math.max(0, availableHeight - LIST_BOTTOM_MARGIN);
    }

    private IconButton addButton;

    public void init(Consumer<Renderable> addWidget) {
        this.addWidgetConsumer = addWidget;
        addButton = new IconButton(x + width - 200, y, 200, FIELD_HEIGHT,
                Component.translatable("bellamod.admin.race.create.add_specialization"),
                () -> addSpecialization(), null);
        addWidget.accept(addButton);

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

    private void addSpecialization() {
        RaceSpecialization spec = new RaceSpecialization();
        data.getSpecializations().add(spec);
        parent.setSpecializationsScrollOffset(0); // Reset scroll when adding
        refreshListOnly();
    }

    private void refreshList(Consumer<Renderable> addWidget) {
        entries.clear();
        int listStartY = y + LIST_START_OFFSET;
        int totalContentHeight = data.getSpecializations().size() * (ROW_SPACING + 5);
        int maxScroll = Math.max(0, totalContentHeight - availableHeight);

        // Get and clamp scroll offset from parent
        int scrollOffset = parent.getSpecializationsScrollOffset();
        scrollOffset = Math.max(0, Math.min(maxScroll, scrollOffset));
        parent.setSpecializationsScrollOffset(scrollOffset);

        int currentY = listStartY - scrollOffset;

        for (int i = 0; i < data.getSpecializations().size(); i++) {
            RaceSpecialization spec = data.getSpecializations().get(i);
            final int index = i;

            // Only create and show entries that are visible
            int entryBottom = currentY + FIELD_HEIGHT;
            if (entryBottom >= listStartY - 5 && currentY <= listStartY + availableHeight) {
                SpecializationEntry entry = new SpecializationEntry(
                        spec, x, currentY, width, FIELD_HEIGHT,
                        () -> deleteSpecialization(index),
                        () -> editSpecialization(index));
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
            int totalContentHeight = data.getSpecializations().size() * (ROW_SPACING + 5);
            int maxScroll = Math.max(0, totalContentHeight - availableHeight);

            int scrollOffset = parent.getSpecializationsScrollOffset();
            int newScroll = (int) (scrollOffset - delta * 10);
            newScroll = Math.max(0, Math.min(maxScroll, newScroll));
            parent.setSpecializationsScrollOffset(newScroll);
            refreshListOnly();
            return true;
        }
        return false;
    }

    private void deleteSpecialization(int index) {
        if (index >= 0 && index < data.getSpecializations().size()) {
            data.getSpecializations().remove(index);
            // Adjust scroll offset if needed
            int totalContentHeight = data.getSpecializations().size() * (ROW_SPACING + 5);
            int maxScroll = Math.max(0, totalContentHeight - availableHeight);
            int currentScroll = parent.getSpecializationsScrollOffset();
            parent.setSpecializationsScrollOffset(Math.min(currentScroll, maxScroll));
            refreshListOnly();
        }
    }

    private void editSpecialization(int index) {
        if (index >= 0 && index < data.getSpecializations().size()) {
            RaceSpecialization spec = data.getSpecializations().get(index);
            Minecraft.getInstance().setScreen(new SpecializationEditScreen(parent, spec));
        }
    }

    public void render(@Nonnull GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        if (addButton != null)
            addButton.render(g, mouseX, mouseY, partialTick);
        for (Renderable widget : listWidgets) {
            widget.render(g, mouseX, mouseY, partialTick);
        }
    }

    private class SpecializationEntry {
        final RaceSpecialization spec;
        final int x, y;
        final IconButton nameButton;
        final IconButton editButton;
        final IconButton deleteButton;

        SpecializationEntry(RaceSpecialization spec, int x, int y, int width, int height,
                Runnable onDelete, Runnable onEdit) {
            this.spec = spec;
            this.x = x;
            this.y = y;

            String name = spec.getName();
            if (name == null || name.isEmpty()) {
                name = Component.translatable("bellamod.admin.race.create.specialization.unnamed").getString();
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