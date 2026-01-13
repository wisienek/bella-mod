package net.wisienek.bellamod.client.gui.screens;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarratableEntry;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.wisienek.bellamod.client.RaceCreationData;
import net.wisienek.bellamod.client.gui.GuiScaleHelper;
import net.wisienek.bellamod.client.gui.components.IconButton;
import net.wisienek.bellamod.data.RaceTemplate;
import net.wisienek.bellamod.data.RaceTemplateManager;
import net.wisienek.bellamod.network.NetworkHandler;
import net.wisienek.bellamod.network.packets.CreateRacePacket;
import net.wisienek.bellamod.network.packets.UpdateRacePacket;
import net.wisienek.bellamod.util.TextSanitizer;
import net.minecraft.client.gui.components.Renderable;

import javax.annotation.Nonnull;

public class RaceCreationScreen extends Screen {

    private static final int BASE_POPUP_WIDTH = 500;
    private static final int BASE_POPUP_HEIGHT = 500;

    public enum Page {
        MAIN, SPECIALIZATIONS, ATTRIBUTES
    }

    private final Screen parent;
    private final boolean isEdit;
    private final String editRaceId;
    private final RaceCreationData data;

    private int leftPos;
    private int topPos;
    private int popupWidth;
    private int popupHeight;
    private Page currentPage = Page.MAIN;

    private RaceMainPage mainPage;
    private RaceSpecializationsPage specializationsPage;
    private RaceAttributesPage attributesPage;

    private IconButton createButton;
    private IconButton cancelButton;
    private Button prevPageButton;
    private Button nextPageButton;

    private String errorMessage = null;
    private int mainScrollOffset = 0;
    private int specializationsScrollOffset = 0;
    private int attributesScrollOffset = 0;

    public RaceCreationScreen(Screen parent, RaceTemplate template) {
        super(Component.translatable(template == null ? "bellamod.admin.race.create.title"
                : "bellamod.admin.race.edit.title"));
        this.parent = parent;
        this.isEdit = template != null;
        this.editRaceId = template != null ? template.getId() : null;
        this.data = new RaceCreationData(template);
    }

    @Override
    protected void init() {
        super.init();
        popupWidth = GuiScaleHelper.scaledWidth(BASE_POPUP_WIDTH);
        popupHeight = GuiScaleHelper.scaledHeight(BASE_POPUP_HEIGHT);
        this.leftPos = GuiScaleHelper.centerX(popupWidth);
        this.topPos = GuiScaleHelper.centerY(popupHeight);

        initNavigationButtons();
        initActionButtons();
        initCurrentPage();
    }

    private void initNavigationButtons() {
        int buttonWidth = 40;
        int buttonHeight = 20;
        int margin = 4;
        int navY = topPos + 10;
        int nextButtonX = leftPos + popupWidth - buttonWidth - margin;
        int prevButtonX = nextButtonX - buttonWidth - 2;

        nextPageButton = Button.builder(Component.literal("->"), button -> nextPage())
                .bounds(nextButtonX, navY, buttonWidth, buttonHeight)
                .tooltip(Tooltip.create(Component.translatable("bellamod.gui.next_page")))
                .build();
        nextPageButton.visible = currentPage != Page.ATTRIBUTES;
        addRenderableWidget(nextPageButton);

        prevPageButton = Button.builder(Component.literal("<-"), button -> previousPage())
                .bounds(prevButtonX, navY, buttonWidth, buttonHeight)
                .tooltip(Tooltip.create(Component.translatable("bellamod.gui.previous_page")))
                .build();
        prevPageButton.visible = currentPage != Page.MAIN;
        addRenderableWidget(prevPageButton);
    }

    private void initActionButtons() {
        int buttonSize = 20;
        int buttonSpacing = 6;
        int buttonsX = leftPos + popupWidth - buttonSize * 2 - buttonSpacing - 4;
        int buttonY = topPos + popupHeight - buttonSize - 6;

        cancelButton = new IconButton(buttonsX, buttonY, buttonSize, buttonSize,
                Component.translatable("bellamod.gui.cancel"),
                () -> onClose(), new ItemStack(Items.BARRIER));
        addRenderableWidget(cancelButton);

        Component createLabel = isEdit ? Component.translatable("bellamod.gui.save")
                : Component.translatable("bellamod.admin.race.create.create");
        createButton = new IconButton(buttonsX + buttonSize + buttonSpacing, buttonY, buttonSize, buttonSize,
                createLabel,
                () -> createRace(), new ItemStack(Items.EMERALD));
        addRenderableWidget(createButton);
    }

    private int getContentAreaTop() {
        return topPos + 40;
    }

    private int getContentAreaBottom() {
        return topPos + popupHeight - 35;
    }

    private void initCurrentPage() {
        int contentX = leftPos + 12;
        int contentY = getContentAreaTop() + 14;
        int contentWidth = popupWidth - 24;
        int contentHeight = getContentAreaBottom() - getContentAreaTop() - 14;

        switch (currentPage) {
            case MAIN -> {
                mainPage = new RaceMainPage(this, data, font, contentX, contentY, contentWidth, isEdit, editRaceId);
                mainPage.init(widget -> addRenderableWidget((GuiEventListener & Renderable & NarratableEntry) widget));
            }
            case SPECIALIZATIONS -> {
                specializationsPage = new RaceSpecializationsPage(this, data, font, contentX, contentY, contentWidth,
                        contentHeight);
                specializationsPage
                        .init(widget -> addRenderableWidget((GuiEventListener & Renderable & NarratableEntry) widget));
            }
            case ATTRIBUTES -> {
                attributesPage = new RaceAttributesPage(this, data, font, contentX, contentY, contentWidth,
                        contentHeight);
                attributesPage
                        .init(widget -> addRenderableWidget((GuiEventListener & Renderable & NarratableEntry) widget));
            }
        }
    }

    private void previousPage() {
        currentPage = switch (currentPage) {
            case SPECIALIZATIONS -> Page.MAIN;
            case ATTRIBUTES -> Page.SPECIALIZATIONS;
            case MAIN -> Page.MAIN;
        };
        clearWidgets();
        init();
    }

    private void nextPage() {
        currentPage = switch (currentPage) {
            case MAIN -> Page.SPECIALIZATIONS;
            case SPECIALIZATIONS -> Page.ATTRIBUTES;
            case ATTRIBUTES -> Page.ATTRIBUTES;
        };
        clearWidgets();
        init();
    }

    private void createRace() {
        errorMessage = null;

        // Validate and create race
        String validationError = data.validate(isEdit);
        if (validationError != null) {
            errorMessage = validationError;
            return;
        }

        if (isEdit) {
            UpdateRacePacket packet = data.createUpdatePacket(editRaceId);
            NetworkHandler.sendToServer(packet);
        } else {
            // Check if ID already exists
            String generatedSlug = TextSanitizer.slugify(data.getName());
            if (RaceTemplateManager.getInstance().has(generatedSlug)) {
                errorMessage = Component
                        .translatable("bellamod.admin.race.create.error.id_already_exists", generatedSlug)
                        .getString();
                return;
            }
            CreateRacePacket packet = data.createCreatePacket(generatedSlug);
            NetworkHandler.sendToServer(packet);
        }

        onClose();
    }

    @Override
    public void render(@Nonnull GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        renderBackground(g);

        int bgColor = 0xFF2B2B2B;
        int borderColor = 0xFF000000;
        g.fill(leftPos, topPos, leftPos + popupWidth, topPos + popupHeight, borderColor);
        g.fill(leftPos + 1, topPos + 1, leftPos + popupWidth - 1, topPos + popupHeight - 1, bgColor);

        String pageText = Component.translatable("bellamod.admin.race.create.page." +
                currentPage.name().toLowerCase()).getString();
        g.drawString(font, pageText, leftPos + popupWidth - font.width(pageText) - 100, topPos + 15, 0xAAAAAA, false);

        g.drawString(font, title, leftPos + 10, topPos + 10, 0xFFFFFF, false);

        int contentAreaTop = getContentAreaTop();
        int contentAreaBottom = getContentAreaBottom();

        switch (currentPage) {
            case MAIN -> {
                if (mainPage != null) {
                    g.enableScissor(leftPos + 8, contentAreaTop, leftPos + popupWidth - 8, contentAreaBottom);
                    g.pose().pushPose();
                    g.pose().translate(0, -mainScrollOffset, 0);
                    mainPage.renderWidgets(g, mouseX, mouseY + mainScrollOffset, partialTick);
                    mainPage.renderLabels(g, mouseX, mouseY + mainScrollOffset, partialTick);
                    g.pose().popPose();
                    g.disableScissor();
                    mainPage.renderTooltips(g, mouseX, mouseY, partialTick, contentAreaTop, contentAreaBottom,
                            mainScrollOffset);
                }
            }
            case SPECIALIZATIONS -> {
                if (specializationsPage != null) {
                    g.enableScissor(leftPos + 8, contentAreaTop, leftPos + popupWidth - 8, contentAreaBottom);
                    specializationsPage.render(g, mouseX, mouseY, partialTick);
                    g.disableScissor();
                }
            }
            case ATTRIBUTES -> {
                if (attributesPage != null) {
                    g.enableScissor(leftPos + 8, contentAreaTop, leftPos + popupWidth - 8, contentAreaBottom);
                    attributesPage.render(g, mouseX, mouseY, partialTick);
                    g.disableScissor();
                }
            }
        }

        if (prevPageButton != null)
            prevPageButton.render(g, mouseX, mouseY, partialTick);
        if (nextPageButton != null)
            nextPageButton.render(g, mouseX, mouseY, partialTick);
        if (cancelButton != null)
            cancelButton.render(g, mouseX, mouseY, partialTick);
        if (createButton != null)
            createButton.render(g, mouseX, mouseY, partialTick);

        if (errorMessage != null) {
            int errorY = topPos + popupHeight - 28;
            int errorWidth = font.width(errorMessage);
            int errorX = leftPos + (popupWidth - errorWidth) / 2;
            g.fill(errorX - 2, errorY - 1, errorX + errorWidth + 2, errorY + 9, 0xCC000000);
            g.drawString(font, errorMessage, errorX, errorY, 0xFFFF5555, false);
        }
    }

    @Override
    public void onClose() {
        if (parent instanceof AdminRaceListScreen) {
            AdminRaceListScreen listScreen = (AdminRaceListScreen) parent;
            Minecraft.getInstance().setScreen(parent);
            listScreen.refreshRaces();
        } else {
            Minecraft.getInstance().setScreen(parent);
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        int contentAreaTop = getContentAreaTop();
        int contentAreaBottom = getContentAreaBottom();

        boolean handled = switch (currentPage) {
            case MAIN -> {
                if (mouseX >= leftPos + 8 && mouseX < leftPos + popupWidth - 8 &&
                        mouseY >= contentAreaTop && mouseY < contentAreaBottom) {
                    int maxScroll = Math.max(0, calculateMainPageHeight() - (contentAreaBottom - contentAreaTop));
                    mainScrollOffset = (int) Math.max(0, Math.min(maxScroll, mainScrollOffset - delta * 10));
                    yield true;
                }
                yield false;
            }
            case SPECIALIZATIONS ->
                specializationsPage != null && specializationsPage.mouseScrolled(mouseX, mouseY, delta);
            case ATTRIBUTES -> attributesPage != null && attributesPage.mouseScrolled(mouseX, mouseY, delta);
        };
        if (handled)
            return true;
        return super.mouseScrolled(mouseX, currentPage == Page.MAIN ? mouseY + mainScrollOffset : mouseY, delta);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (prevPageButton != null && prevPageButton.visible && prevPageButton.isMouseOver(mouseX, mouseY)) {
            return prevPageButton.mouseClicked(mouseX, mouseY, button);
        }
        if (nextPageButton != null && nextPageButton.visible && nextPageButton.isMouseOver(mouseX, mouseY)) {
            return nextPageButton.mouseClicked(mouseX, mouseY, button);
        }
        if (cancelButton != null && cancelButton.isMouseOver(mouseX, mouseY)) {
            return cancelButton.mouseClicked(mouseX, mouseY, button);
        }
        if (createButton != null && createButton.isMouseOver(mouseX, mouseY)) {
            return createButton.mouseClicked(mouseX, mouseY, button);
        }

        int contentAreaTop = getContentAreaTop();
        int contentAreaBottom = getContentAreaBottom();
        if (currentPage == Page.MAIN && mouseY >= contentAreaTop && mouseY < contentAreaBottom) {
            return super.mouseClicked(mouseX, mouseY + mainScrollOffset, button);
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        int contentAreaTop = getContentAreaTop();
        int contentAreaBottom = getContentAreaBottom();
        if (currentPage == Page.MAIN && mouseY >= contentAreaTop && mouseY < contentAreaBottom) {
            return super.mouseReleased(mouseX, mouseY + mainScrollOffset, button);
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        int contentAreaTop = getContentAreaTop();
        int contentAreaBottom = getContentAreaBottom();
        if (currentPage == Page.MAIN && mouseY >= contentAreaTop && mouseY < contentAreaBottom) {
            return super.mouseDragged(mouseX, mouseY + mainScrollOffset, button, dragX, dragY);
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    private int calculateMainPageHeight() {
        if (mainPage == null)
            return 0;
        return mainPage.getContentHeight();
    }

    public void refreshPage() {
        clearWidgets();
        init();
    }

    public void refreshCurrentPageList() {
        switch (currentPage) {
            case SPECIALIZATIONS -> {
                if (specializationsPage != null) {
                    specializationsPage.refreshListOnly();
                }
            }
            case ATTRIBUTES -> {
                if (attributesPage != null) {
                    attributesPage.refreshListOnly();
                }
            }
            case MAIN -> {
            }
        }
    }

    public RaceCreationData getData() {
        return data;
    }

    public int getSpecializationsScrollOffset() {
        return specializationsScrollOffset;
    }

    public void setSpecializationsScrollOffset(int offset) {
        this.specializationsScrollOffset = offset;
    }

    public int getAttributesScrollOffset() {
        return attributesScrollOffset;
    }

    public void setAttributesScrollOffset(int offset) {
        this.attributesScrollOffset = offset;
    }

    public void removeListWidget(GuiEventListener widget) {
        removeWidget(widget);
    }
}