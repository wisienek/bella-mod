package net.wisienek.bellamod.client.gui.screens;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.nbt.TagParser;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.registries.ForgeRegistries;
import net.wisienek.bellamod.client.gui.GuiTheme;
import net.wisienek.bellamod.item.ModItems;
import net.wisienek.bellamod.menu.TraderEditMenu;
import net.wisienek.bellamod.network.NetworkHandler;
import net.wisienek.bellamod.network.packets.SaveTraderOffersPacket;
import net.wisienek.bellamod.trader.OfferSlot;
import net.wisienek.bellamod.trader.TraderOffer;

import javax.annotation.Nonnull;
import java.util.ArrayList;
import java.util.List;

@OnlyIn(Dist.CLIENT)
public class TraderEditScreen extends AbstractContainerScreen<TraderEditMenu> {

    private static final int PANEL_W = 400;
    private static final int PANEL_H = 260;

    private static final String[] CURRENCIES = { "koga", "loren", "auren" };
    private static final int[] CURRENCY_COLORS = { 0xFFCD7F32, 0xFFC0C0C0, 0xFFFFD700 };
    private static final int SIDE_W = 155;
    private static final int CURRENCY_ROW_H = 22;
    private static final int OFFER_PADDING = 8;

    private static final int INV_X = TraderEditMenu.INV_X;
    private static final int INV_SECTION_TOP = TraderEditMenu.INV_SECTION_TOP;
    private static final int INV_MAIN_Y = INV_SECTION_TOP + 14;
    private static final int INV_HOTBAR_Y = INV_MAIN_Y + 54 + 4;
    private static final int INV_PANEL_PAD = 7;
    private static final int INV_PANEL_LEFT = INV_X - INV_PANEL_PAD;
    private static final int INV_PANEL_RIGHT = INV_X + 9 * 18 + INV_PANEL_PAD;
    private static final int INV_BOTTOM = INV_HOTBAR_Y + 18 + 4;

    private static final int TEMPLATE_INPUT_X = 43;
    private static final int TEMPLATE_INPUT_Y = 148;
    private static final int TEMPLATE_OUTPUT_X = 226;
    private static final int TEMPLATE_OUTPUT_Y = 148;

    private final List<EditableOffer> editableOffers = new ArrayList<>();
    private int currentOfferIndex = 0;
    private String saveStatusMessage = "";
    private int saveStatusTimer = 0;

    public TraderEditScreen(TraderEditMenu menu, Inventory playerInv, Component title) {
        super(menu, playerInv, title);
        for (TraderOffer offer : menu.getOffers()) {
            editableOffers.add(EditableOffer.from(offer));
        }
        imageWidth = PANEL_W;
        imageHeight = INV_BOTTOM;
        populateTemplateFromCurrentOffer();
    }

    private String getTraderId() {
        return menu.getTraderId();
    }

    @Override
    protected void init() {
        super.init();
        syncTemplateFromOffer();
        refreshOfferWidgets();
    }

    private void syncTemplateFromOffer() {
        populateTemplateFromCurrentOffer();
    }

    private void populateTemplateFromCurrentOffer() {
        if (editableOffers.isEmpty())
            return;
        var offer = editableOffers.get(currentOfferIndex);
        var template = menu.getTemplateSlots();
        for (int i = 0; i < 9; i++) {
            template.setItem(i, offer.inputItems.size() > i ? offer.inputItems.get(i).copy() : ItemStack.EMPTY);
            template.setItem(9 + i, offer.outputItems.size() > i ? offer.outputItems.get(i).copy() : ItemStack.EMPTY);
        }
    }

    private void syncOfferFromTemplate() {
        if (editableOffers.isEmpty())
            return;
        var offer = editableOffers.get(currentOfferIndex);
        while (offer.inputItems.size() < 9)
            offer.inputItems.add(ItemStack.EMPTY);
        while (offer.outputItems.size() < 9)
            offer.outputItems.add(ItemStack.EMPTY);
        for (int i = 0; i < 9; i++) {
            offer.inputItems.set(i, menu.getSlot(i).getItem().copy());
            offer.outputItems.set(i, menu.getSlot(9 + i).getItem().copy());
        }
    }

    private void refreshOfferWidgets() {
        syncOfferFromTemplate();
        clearWidgets();

        int x = leftPos;
        int y = topPos;

        addRenderableWidget(Button.builder(Component.literal("<"),
                b -> {
                    syncOfferFromTemplate();
                    currentOfferIndex = Math.max(0, currentOfferIndex - 1);
                    syncTemplateFromOffer();
                    refreshOfferWidgets();
                })
                .bounds(x + 10, y + 28, 16, 14)
                .build());

        addRenderableWidget(Button.builder(Component.literal(">"),
                b -> {
                    syncOfferFromTemplate();
                    currentOfferIndex = Math.min(editableOffers.size() - 1, currentOfferIndex + 1);
                    syncTemplateFromOffer();
                    refreshOfferWidgets();
                })
                .bounds(x + PANEL_W - 26, y + 28, 16, 14)
                .build());

        addRenderableWidget(Button.builder(
                Component.translatable("bellamod.gui.close"), b -> onClose())
                .bounds(x + PANEL_W - 40, y + 2, 36, 20)
                .build());

        if (editableOffers.isEmpty()) {
            addRenderableWidget(Button.builder(
                    Component.translatable("bellamod.trader.edit.add_offer"),
                    b -> {
                        editableOffers.add(new EditableOffer());
                        currentOfferIndex = 0;
                        refreshOfferWidgets();
                    })
                    .bounds(x + (PANEL_W - 100) / 2, y + 110, 100, 20)
                    .build());
        } else {
            buildOfferWidgets(x, y);
        }

        addRenderableWidget(Button.builder(
                Component.translatable("bellamod.trader.edit.save"),
                b -> saveAndClose())
                .bounds(x + PANEL_W - 120, y + PANEL_H - 22, 55, 16)
                .build());

        addRenderableWidget(Button.builder(
                Component.translatable("bellamod.gui.cancel"),
                b -> onClose())
                .bounds(x + PANEL_W - 60, y + PANEL_H - 22, 55, 16)
                .build());
    }

    private void buildOfferWidgets(int x, int y) {
        if (editableOffers.isEmpty())
            return;
        EditableOffer offer = editableOffers.get(currentOfferIndex);

        int buttonRowY = y + 48;

        addRenderableWidget(Button.builder(
                offer.enabled
                        ? Component.translatable("bellamod.trader.edit.enabled")
                        : Component.translatable("bellamod.trader.edit.disabled"),
                b -> {
                    offer.enabled = !offer.enabled;
                    refreshOfferWidgets();
                })
                .bounds(x + 10, buttonRowY, 70, 14)
                .build());

        addRenderableWidget(Button.builder(
                Component.translatable("bellamod.trader.edit.delete_offer"),
                b -> {
                    editableOffers.remove(currentOfferIndex);
                    if (currentOfferIndex > 0)
                        currentOfferIndex--;
                    refreshOfferWidgets();
                })
                .bounds(x + PANEL_W - 80, buttonRowY, 70, 14)
                .build());

        addRenderableWidget(Button.builder(
                Component.translatable("bellamod.trader.edit.add_offer"),
                b -> {
                    syncOfferFromTemplate();
                    editableOffers.add(new EditableOffer());
                    currentOfferIndex = editableOffers.size() - 1;
                    populateTemplateFromCurrentOffer();
                    refreshOfferWidgets();
                })
                .bounds(x + PANEL_W - 160, buttonRowY, 75, 14)
                .build());

        int contentY = y + 78;

        int inputX = x + OFFER_PADDING;
        buildCurrencyWidgets(inputX, contentY, offer.inputCurrencies, true);

        int outputX = x + OFFER_PADDING + SIDE_W + 28;
        buildCurrencyWidgets(outputX, contentY, offer.outputCurrencies, false);
    }

    private void buildCurrencyWidgets(int startX, int startY, long[] amounts, boolean isInput) {
        for (int i = 0; i < CURRENCIES.length; i++) {
            int ry = startY + i * CURRENCY_ROW_H;
            int currIdx = i;

            addRenderableWidget(Button.builder(Component.literal("-"),
                    b -> amounts[currIdx] = Math.max(0, amounts[currIdx] - (hasShiftDown() ? 10 : 1)))
                    .bounds(startX + 20, ry + 3, 14, 14)
                    .build());

            addRenderableWidget(Button.builder(Component.literal("+"),
                    b -> amounts[currIdx] = Math.min(Long.MAX_VALUE, amounts[currIdx] + (hasShiftDown() ? 10 : 1)))
                    .bounds(startX + 90, ry + 3, 14, 14)
                    .build());
        }
    }

    @Override
    protected void renderBg(@Nonnull GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        int x = leftPos;
        int y = topPos;

        GuiTheme.drawPanelBackground(g, x, y, PANEL_W, PANEL_H);
        GuiTheme.drawTitleBar(g, x, y, PANEL_W);
        g.drawCenteredString(font,
                Component.translatable("bellamod.trader.edit.title").getString() + " [" + getTraderId() + "]",
                x + PANEL_W / 2, y + 7, GuiTheme.TITLE_TEXT);

        if (editableOffers.isEmpty()) {
            g.drawCenteredString(font, Component.translatable("bellamod.trader.edit.no_offers"),
                    x + PANEL_W / 2, y + 100, GuiTheme.SECONDARY_TEXT);
        } else {
            g.drawCenteredString(font,
                    Component.literal((currentOfferIndex + 1) + " / " + editableOffers.size()),
                    x + PANEL_W / 2, y + 30, GuiTheme.REGULAR_TEXT);

            renderOfferContent(g, x, y);
            renderTemplateSlotBoxes(g, x, y);
        }

        g.fill(x + 4, y + PANEL_H - 26, x + PANEL_W - 4, y + PANEL_H - 25, GuiTheme.SEPARATOR);

        // Centered inventory panel
        int pl = x + INV_PANEL_LEFT;
        int pt = y + INV_SECTION_TOP;
        int pw = INV_PANEL_RIGHT - INV_PANEL_LEFT;
        int ph = INV_BOTTOM - INV_SECTION_TOP;
        GuiTheme.drawInvPanel(g, pl, pt, pw, ph);

        g.drawString(font, playerInventoryTitle, x + INV_X, y + INV_SECTION_TOP + 2, GuiTheme.INV_LABEL_TEXT, false);

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                GuiTheme.drawSlotBox(g, x + INV_X + col * 18 - 1, y + INV_MAIN_Y + row * 18 - 1);
            }
        }
        for (int col = 0; col < 9; col++) {
            GuiTheme.drawSlotBox(g, x + INV_X + col * 18 - 1, y + INV_HOTBAR_Y - 1);
        }
    }

    private void renderTemplateSlotBoxes(GuiGraphics g, int x, int y) {
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 3; col++) {
                GuiTheme.drawSlotBox(g, x + TEMPLATE_INPUT_X + col * 18 - 1, y + TEMPLATE_INPUT_Y + row * 18 - 1);
                GuiTheme.drawSlotBox(g, x + TEMPLATE_OUTPUT_X + col * 18 - 1, y + TEMPLATE_OUTPUT_Y + row * 18 - 1);
            }
        }
    }

    private void renderOfferContent(GuiGraphics g, int x, int y) {
        if (editableOffers.isEmpty())
            return;
        EditableOffer offer = editableOffers.get(currentOfferIndex);

        int contentY = y + 78;
        int inputX = x + OFFER_PADDING;
        int outputX = x + OFFER_PADDING + SIDE_W + 28;

        g.drawCenteredString(font, Component.translatable("bellamod.trader.edit.input"),
                inputX + SIDE_W / 2, contentY - 10, GuiTheme.LABEL_TEXT);
        g.drawCenteredString(font, Component.translatable("bellamod.trader.edit.output"),
                outputX + SIDE_W / 2, contentY - 10, GuiTheme.LABEL_TEXT);

        g.drawCenteredString(font, Component.literal("→"),
                x + OFFER_PADDING + SIDE_W + 14, contentY + CURRENCIES.length * CURRENCY_ROW_H / 2,
                GuiTheme.ARROW_TEXT);

        renderCurrencyRows(g, inputX, contentY, offer.inputCurrencies);
        renderCurrencyRows(g, outputX, contentY, offer.outputCurrencies);

        if (!offerHasOutput(offer)) {
            int warningY = contentY + CURRENCIES.length * CURRENCY_ROW_H + 4;
            g.drawCenteredString(font, Component.translatable("bellamod.trader.edit.no_output"),
                    x + PANEL_W / 2, warningY, 0xFFFF8800);
        }
    }

    private boolean offerHasOutput(EditableOffer offer) {
        for (long v : offer.outputCurrencies)
            if (v > 0) return true;
        for (ItemStack s : offer.outputItems)
            if (!s.isEmpty()) return true;
        return false;
    }

    private void renderCurrencyRows(GuiGraphics g, int startX, int startY, long[] amounts) {
        for (int i = 0; i < CURRENCIES.length; i++) {
            int ry = startY + i * CURRENCY_ROW_H;

            ItemStack icon = getCurrencyIcon(i);
            g.renderItem(icon, startX, ry + 2);

            g.fill(startX + 36, ry + 3, startX + 88, ry + 17, GuiTheme.FIELD_BG);
            g.fill(startX + 36, ry + 3, startX + 88, ry + 4, GuiTheme.FIELD_BORDER);
            g.fill(startX + 36, ry + 16, startX + 88, ry + 17, GuiTheme.FIELD_BORDER);
            g.fill(startX + 36, ry + 3, startX + 37, ry + 17, GuiTheme.FIELD_BORDER);
            g.fill(startX + 87, ry + 3, startX + 88, ry + 17, GuiTheme.FIELD_BORDER);

            String amountStr = String.valueOf(amounts[i]);
            int textW = font.width(amountStr);
            g.drawString(font, amountStr, startX + 62 - textW / 2, ry + 5, CURRENCY_COLORS[i], false);
        }
    }

    private void saveAndClose() {
        syncOfferFromTemplate();
        List<TraderOffer> offers = new ArrayList<>();
        for (EditableOffer editable : editableOffers) {
            offers.add(editable.toTraderOffer());
        }
        NetworkHandler.sendToServer(new SaveTraderOffersPacket(getTraderId(), offers));
        saveStatusMessage = Component.translatable("bellamod.trader.edit.saved").getString();
        saveStatusTimer = 60;
    }

    private ItemStack getCurrencyIcon(int currencyIndex) {
        return switch (currencyIndex) {
            case 0 -> new ItemStack(ModItems.KOGA.get());
            case 1 -> new ItemStack(ModItems.LOREN.get());
            case 2 -> new ItemStack(ModItems.AUREN.get());
            default -> ItemStack.EMPTY;
        };
    }

    @Override
    public void render(@Nonnull GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        renderBackground(g);
        super.render(g, mouseX, mouseY, partialTick);
        renderTooltip(g, mouseX, mouseY);
        if (saveStatusTimer > 0) {
            g.drawCenteredString(font, saveStatusMessage, leftPos + PANEL_W / 2, topPos + PANEL_H - 34, 0xFF55FF55);
            saveStatusTimer--;
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    // ------------------------------------------------------------------

    private static class EditableOffer {
        boolean enabled = true;
        final long[] inputCurrencies = new long[CURRENCIES.length];
        final long[] outputCurrencies = new long[CURRENCIES.length];
        final List<ItemStack> inputItems = new ArrayList<>();
        final List<ItemStack> outputItems = new ArrayList<>();

        static EditableOffer from(TraderOffer offer) {
            EditableOffer e = new EditableOffer();
            e.enabled = offer.isEnabled();
            for (OfferSlot slot : offer.getInputSlots()) {
                if (slot.getType() == OfferSlot.Type.MONEY) {
                    int idx = currencyIndex(slot.getCurrencyType());
                    if (idx >= 0)
                        e.inputCurrencies[idx] = slot.getAmount();
                } else {
                    var item = ForgeRegistries.ITEMS.getValue(new ResourceLocation(slot.getItemId()));
                    if (item != null) {
                        ItemStack stack = new ItemStack(item, slot.getItemCount());
                        if (slot.getItemNbt() != null) {
                            try {
                                stack.setTag(TagParser.parseTag(slot.getItemNbt()));
                            } catch (Exception ignored) {
                            }
                        }
                        e.inputItems.add(stack);
                    }
                }
            }
            for (OfferSlot slot : offer.getOutputSlots()) {
                if (slot.getType() == OfferSlot.Type.MONEY) {
                    int idx = currencyIndex(slot.getCurrencyType());
                    if (idx >= 0)
                        e.outputCurrencies[idx] = slot.getAmount();
                } else {
                    var item = ForgeRegistries.ITEMS.getValue(new ResourceLocation(slot.getItemId()));
                    if (item != null) {
                        ItemStack stack = new ItemStack(item, slot.getItemCount());
                        if (slot.getItemNbt() != null) {
                            try {
                                stack.setTag(TagParser.parseTag(slot.getItemNbt()));
                            } catch (Exception ignored) {
                            }
                        }
                        e.outputItems.add(stack);
                    }
                }
            }
            return e;
        }

        TraderOffer toTraderOffer() {
            List<OfferSlot> inputs = new ArrayList<>();
            List<OfferSlot> outputs = new ArrayList<>();

            for (int i = 0; i < CURRENCIES.length; i++) {
                if (inputCurrencies[i] > 0)
                    inputs.add(OfferSlot.money(CURRENCIES[i], inputCurrencies[i]));
            }
            for (ItemStack stack : inputItems) {
                if (!stack.isEmpty()) {
                    String id = ForgeRegistries.ITEMS.getKey(stack.getItem()).toString();
                    String nbt = stack.hasTag() ? stack.getTag().toString() : null;
                    inputs.add(OfferSlot.item(id, stack.getCount(), nbt));
                }
            }

            for (int i = 0; i < CURRENCIES.length; i++) {
                if (outputCurrencies[i] > 0)
                    outputs.add(OfferSlot.money(CURRENCIES[i], outputCurrencies[i]));
            }
            for (ItemStack stack : outputItems) {
                if (!stack.isEmpty()) {
                    String id = ForgeRegistries.ITEMS.getKey(stack.getItem()).toString();
                    String nbt = stack.hasTag() ? stack.getTag().toString() : null;
                    outputs.add(OfferSlot.item(id, stack.getCount(), nbt));
                }
            }

            return new TraderOffer(inputs, outputs, enabled);
        }

        private static int currencyIndex(String currency) {
            for (int i = 0; i < CURRENCIES.length; i++) {
                if (CURRENCIES[i].equals(currency))
                    return i;
            }
            return -1;
        }
    }
}
