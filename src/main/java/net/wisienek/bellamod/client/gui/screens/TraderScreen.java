package net.wisienek.bellamod.client.gui.screens;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.nbt.TagParser;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.registries.ForgeRegistries;
import net.wisienek.bellamod.client.gui.GuiTheme;
import net.wisienek.bellamod.item.ModItems;
import net.wisienek.bellamod.menu.TraderMenu;
import net.wisienek.bellamod.network.NetworkHandler;
import net.wisienek.bellamod.network.packets.TraderActionPacket;
import net.wisienek.bellamod.trader.OfferSlot;
import net.wisienek.bellamod.trader.TraderOffer;
import net.wisienek.bellamod.util.ColorCodeUtils;

import javax.annotation.Nonnull;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@OnlyIn(Dist.CLIENT)
public class TraderScreen extends AbstractContainerScreen<TraderMenu> {

    private static final int PANEL_W = TraderMenu.PANEL_W;
    private static final int PANEL_H = TraderMenu.PANEL_H;
    private static final int OFFER_AREA_Y = 30;
    private static final int MAX_OFFER_AREA_H = PANEL_H - OFFER_AREA_Y - 16;
    private static final int ROW_MARGIN = 9;

    private static final int INV_X = TraderMenu.INV_X;
    private static final int INV_SECTION_TOP = TraderMenu.INV_SECTION_TOP;
    private static final int INV_MAIN_Y = INV_SECTION_TOP + 14;
    private static final int INV_HOTBAR_Y = INV_MAIN_Y + 54 + 4;
    private static final int INV_PANEL_PAD = 7;
    private static final int INV_PANEL_LEFT = INV_X - INV_PANEL_PAD;
    private static final int INV_PANEL_RIGHT = INV_X + 9 * 18 + INV_PANEL_PAD;
    private static final int INV_BOTTOM = INV_HOTBAR_Y + 18 + 4;
    private static final String[] SPEND_ORDER = { "auren", "loren", "koga" };

    private int scrollOffset = 0;
    private String statusMessage = "";
    private int statusTimer = 0;
    private boolean statusSuccess = true;
    private final List<Button> buyButtons = new ArrayList<>();
    private final List<SlotHitBox> slotHitBoxes = new ArrayList<>();

    private record SlotHitBox(int x, int y, ItemStack stack) {
        boolean contains(int mx, int my) {
            return mx >= x - 1 && mx < x + 17 && my >= y - 1 && my < y + 17;
        }
    }

    private static Item getCurrencyItem(String currencyType) {
        if (currencyType == null)
            return null;
        return switch (currencyType.toLowerCase()) {
            case "koga", "bronze", "copper" -> ModItems.KOGA.get();
            case "loren", "silver" -> ModItems.LOREN.get();
            case "auren", "gold" -> ModItems.AUREN.get();
            default -> null;
        };
    }

    public TraderScreen(TraderMenu menu, Inventory playerInv, Component title) {
        super(menu, playerInv, title);
        this.imageWidth = PANEL_W;
        this.imageHeight = INV_BOTTOM;
    }

    @Override
    protected void init() {
        super.init();
        rebuildButtons();
    }

    private int computeVisibleCount(List<TraderOffer> offers, int startIdx) {
        int count = 0;
        int usedH = 0;
        int[] allHeights = computeRowHeights(offers, startIdx, offers.size());
        for (int i = 0; i < allHeights.length; i++) {
            if (usedH + allHeights[i] > MAX_OFFER_AREA_H)
                break;
            usedH += allHeights[i];
            count++;
        }
        return Math.max(1, count);
    }

    private void rebuildButtons() {
        buyButtons.forEach(this::removeWidget);
        buyButtons.clear();

        List<TraderOffer> offers = menu.getOffers();
        int visibleCount = computeVisibleCount(offers, scrollOffset);
        int startIdx = scrollOffset;
        int endIdx = Math.min(startIdx + visibleCount, offers.size());
        int[] rowHeights = computeRowHeights(offers, startIdx, endIdx);
        int cumulativeY = topPos + OFFER_AREA_Y;

        for (int i = startIdx; i < endIdx; i++) {
            int row = i - startIdx;
            int rowH = rowHeights[row];
            int btnY = cumulativeY + (rowH - 18) / 2;
            int offerIndex = i;
            boolean canAfford = canAffordOffer(offers.get(i));

            Button btn = Button.builder(Component.translatable("bellamod.trader.buy"),
                    b -> onBuyClicked(offerIndex))
                    .bounds(leftPos + PANEL_W - 55, btnY, 50, 18)
                    .build();
            btn.active = canAfford;
            addRenderableWidget(btn);
            buyButtons.add(btn);
            cumulativeY += rowH;
        }

        if (scrollOffset > 0) {
            Button scrollUp = Button.builder(Component.literal("▲"), b -> {
                scrollOffset = Math.max(0, scrollOffset - 1);
                rebuildButtons();
            }).bounds(leftPos + PANEL_W - 14, topPos + OFFER_AREA_Y - 14, 12, 12).build();
            addRenderableWidget(scrollUp);
            buyButtons.add(scrollUp);
        }

        if (endIdx < offers.size()) {
            int bottomY = topPos + OFFER_AREA_Y + MAX_OFFER_AREA_H + 2;
            Button scrollDown = Button.builder(Component.literal("▼"), b -> {
                scrollOffset++;
                rebuildButtons();
            }).bounds(leftPos + PANEL_W - 14, bottomY, 12, 12).build();
            addRenderableWidget(scrollDown);
            buyButtons.add(scrollDown);
        }
    }

    private int[] computeRowHeights(List<TraderOffer> offers, int startIdx, int endIdx) {
        int[] heights = new int[endIdx - startIdx];
        for (int i = startIdx; i < endIdx; i++) {
            List<OfferSlot> inputMerged = mergeItemSlots(offers.get(i).getInputSlots());
            List<OfferSlot> outputMerged = mergeItemSlots(offers.get(i).getOutputSlots());
            int inputItems = (int) inputMerged.stream().filter(s -> s.getType() == OfferSlot.Type.ITEM).count();
            int inputMoney = (int) inputMerged.stream()
                    .filter(s -> s.getType() == OfferSlot.Type.MONEY && s.getAmount() > 0).count();
            int outputItems = (int) outputMerged.stream().filter(s -> s.getType() == OfferSlot.Type.ITEM).count();
            int outputMoney = (int) outputMerged.stream()
                    .filter(s -> s.getType() == OfferSlot.Type.MONEY && s.getAmount() > 0).count();
            int itemRows = inputItems == 0 && outputItems == 0 ? 0
                    : (int) Math.ceil(Math.max(inputItems, outputItems) / 3.0);
            if (itemRows == 0 && (inputItems > 0 || outputItems > 0))
                itemRows = 1;
            int moneyRows = Math.max(inputMoney, outputMoney) > 0 ? 1 : 0;
            int contentRows = Math.max(itemRows, moneyRows);
            int contentH = contentRows == 0 ? 18 : contentRows * 18;
            heights[i - startIdx] = contentH + ROW_MARGIN;
        }
        return heights;
    }

    private boolean canAffordOffer(TraderOffer offer) {
        Map<String, Long> balances = menu.getPlayerBalances();
        Map<String, Double> conversions = menu.getConversionRates();
        List<OfferSlot> merged = mergeItemSlots(offer.getInputSlots());
        Map<String, Long> requiredMoney = new HashMap<>();
        for (OfferSlot slot : merged) {
            if (slot.getType() == OfferSlot.Type.MONEY) {
                String c = slot.getCurrencyType();
                requiredMoney.merge(c, slot.getAmount(), Long::sum);
            } else {
                if (!hasInventoryItemMatching(slot.getItemId(), slot.getItemCount(), slot.getItemNbt()))
                    return false;
            }
        }
        for (Map.Entry<String, Long> e : requiredMoney.entrySet()) {
            if (!canAffordMoneyWithConversion(e.getKey(), e.getValue(), balances, conversions))
                return false;
        }
        return true;
    }

    private static boolean canAffordMoneyWithConversion(String currencyType, long amount,
            Map<String, Long> balances, Map<String, Double> conversions) {
        if (amount <= 0)
            return true;
        if (currencyType == null)
            return false;
        long direct = balances.getOrDefault(currencyType, 0L);
        if (direct >= amount)
            return true;
        Map<String, Long> working = new HashMap<>(balances);
        long deficit = amount - direct;
        working.put(currencyType, 0L);
        for (String other : SPEND_ORDER) {
            if (other.equals(currencyType) || deficit <= 0)
                continue;
            Double convRate = conversions.get(other + "|" + currencyType);
            if (convRate == null || convRate <= 0)
                continue;
            long haveOther = working.getOrDefault(other, 0L);
            if (haveOther <= 0)
                continue;
            long canGet = (long) (haveOther / convRate);
            if (canGet <= 0)
                continue;
            long toGet = Math.min(canGet, deficit);
            long toSpend = (long) Math.ceil(toGet * convRate);
            toSpend = Math.min(toSpend, haveOther);
            long actualGet = (long) (toSpend / convRate);
            working.put(other, haveOther - toSpend);
            deficit -= actualGet;
        }
        return deficit <= 0;
    }

    private List<OfferSlot> mergeItemSlots(List<OfferSlot> slots) {
        List<OfferSlot> result = new ArrayList<>();
        for (OfferSlot slot : slots) {
            if (slot.getType() == OfferSlot.Type.MONEY) {
                int idx = findCurrencySlot(result, slot.getCurrencyType());
                if (idx >= 0) {
                    OfferSlot existing = result.get(idx);
                    existing.setAmount(existing.getAmount() + slot.getAmount());
                } else {
                    result.add(OfferSlot.money(slot.getCurrencyType(), slot.getAmount()));
                }
            } else {
                int idx = findMatchingItemSlot(result, slot);
                if (idx >= 0) {
                    OfferSlot existing = result.get(idx);
                    existing.setItemCount(existing.getItemCount() + slot.getItemCount());
                } else {
                    result.add(OfferSlot.item(slot.getItemId(), slot.getItemCount(), slot.getItemNbt()));
                }
            }
        }
        return result;
    }

    private int findCurrencySlot(List<OfferSlot> list, String currency) {
        for (int i = 0; i < list.size(); i++) {
            OfferSlot s = list.get(i);
            if (s.getType() == OfferSlot.Type.MONEY
                    && (currency == null ? s.getCurrencyType() == null : currency.equals(s.getCurrencyType())))
                return i;
        }
        return -1;
    }

    private int findMatchingItemSlot(List<OfferSlot> list, OfferSlot slot) {
        String nbtA = slot.getItemNbt();
        for (int i = 0; i < list.size(); i++) {
            OfferSlot s = list.get(i);
            if (s.getType() == OfferSlot.Type.ITEM && s.getItemId().equals(slot.getItemId())) {
                String nbtB = s.getItemNbt();
                if ((nbtA == null && nbtB == null) || (nbtA != null && nbtA.equals(nbtB)))
                    return i;
            }
        }
        return -1;
    }

    private boolean hasInventoryItemMatching(String itemId, int count, String nbt) {
        ItemStack template = itemStackFromSlot(OfferSlot.item(itemId, count, nbt));
        if (template.isEmpty())
            return false;
        int found = 0;
        if (minecraft != null && minecraft.player != null) {
            for (ItemStack stack : minecraft.player.getInventory().items) {
                if (ItemStack.isSameItemSameTags(stack, template))
                    found += stack.getCount();
            }
        }
        return found >= count;
    }

    private void onBuyClicked(int offerIndex) {
        NetworkHandler.sendToServer(new TraderActionPacket(offerIndex));
    }

    public void onPurchaseResult(boolean success, String message) {
        this.statusSuccess = success;
        this.statusMessage = success
                ? font.plainSubstrByWidth(Component.translatable("bellamod.trader.purchased").getString(), 200)
                : (message.isEmpty() ? Component.translatable("bellamod.trader.not_enough").getString() : message);
        this.statusTimer = 60;
        rebuildButtons();
    }

    @Override
    public void render(@Nonnull GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        renderBackground(g);
        super.render(g, mouseX, mouseY, partialTick);
        ItemStack hoveredOfferItem = getHoveredOfferItem(mouseX, mouseY);
        if (!hoveredOfferItem.isEmpty())
            g.renderTooltip(font, hoveredOfferItem, mouseX, mouseY);
        else
            renderTooltip(g, mouseX, mouseY);

        if (statusTimer > 0) {
            int color = statusSuccess ? 0xFF55FF55 : 0xFFFF5555;
            g.drawCenteredString(font, statusMessage, leftPos + PANEL_W / 2, topPos + PANEL_H - 14, color);
            statusTimer--;
        }
    }

    @Override
    protected void renderBg(@Nonnull GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        int x = leftPos;
        int y = topPos;

        GuiTheme.drawPanelBackground(g, x, y, PANEL_W, PANEL_H);
        GuiTheme.drawTitleBar(g, x, y, PANEL_W);
        String nameRaw = menu.getDisplayNameRaw();
        Component titleText = nameRaw.isEmpty()
                ? Component.literal(menu.getTraderId())
                : ColorCodeUtils.parse(nameRaw);
        g.drawCenteredString(font, titleText, x + PANEL_W / 2, y + 7, GuiTheme.TITLE_TEXT);

        slotHitBoxes.clear();
        List<TraderOffer> offers = menu.getOffers();
        int visibleCount = computeVisibleCount(offers, scrollOffset);
        int startIdx = scrollOffset;
        int endIdx = Math.min(startIdx + visibleCount, offers.size());
        int[] rowHeights = computeRowHeights(offers, startIdx, endIdx);
        int cumulativeY = y + OFFER_AREA_Y;

        int scissorTop = y + OFFER_AREA_Y;
        int scissorBottom = y + OFFER_AREA_Y + MAX_OFFER_AREA_H;
        g.enableScissor(x + 2, scissorTop, x + PANEL_W - 2, scissorBottom);
        for (int i = startIdx; i < endIdx; i++) {
            int row = i - startIdx;
            int rowH = rowHeights[row];
            int rowBg = (row % 2 == 0) ? GuiTheme.OFFER_ROW_EVEN : GuiTheme.OFFER_ROW_ODD;
            g.fill(x + 2, cumulativeY, x + PANEL_W - 2, cumulativeY + rowH - 2, rowBg);
            renderOfferRow(g, offers.get(i), x + 6, cumulativeY + 3, rowH);
            cumulativeY += rowH;
        }
        g.disableScissor();

        if (offers.isEmpty()) {
            g.drawCenteredString(font, Component.translatable("bellamod.trader.no_offers").getString(),
                    x + PANEL_W / 2, y + OFFER_AREA_Y + 20, GuiTheme.SECONDARY_TEXT);
        }

        // Centered inventory panel
        int pl = x + INV_PANEL_LEFT;
        int pt = y + INV_SECTION_TOP;
        int pw = INV_PANEL_RIGHT - INV_PANEL_LEFT;
        int ph = INV_BOTTOM - INV_SECTION_TOP;
        GuiTheme.drawInvPanel(g, pl, pt, pw, ph);

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                GuiTheme.drawSlotBox(g, x + INV_X + col * 18 - 1, y + INV_MAIN_Y + row * 18 - 1);
            }
        }
        for (int col = 0; col < 9; col++) {
            GuiTheme.drawSlotBox(g, x + INV_X + col * 18 - 1, y + INV_HOTBAR_Y - 1);
        }
    }

    private void renderOfferRow(GuiGraphics g, TraderOffer offer, int x, int y, int rowHeight) {
        Map<String, Long> balances = menu.getPlayerBalances();
        List<OfferSlot> inputMerged = mergeItemSlots(offer.getInputSlots());
        List<OfferSlot> outputMerged = mergeItemSlots(offer.getOutputSlots());

        List<OfferSlot> inputItems = new ArrayList<>();
        List<OfferSlot> inputMoney = new ArrayList<>();
        for (OfferSlot s : inputMerged) {
            if (s.getType() == OfferSlot.Type.MONEY)
                inputMoney.add(s);
            else
                inputItems.add(s);
        }
        List<OfferSlot> outputItems = new ArrayList<>();
        List<OfferSlot> outputMoney = new ArrayList<>();
        for (OfferSlot s : outputMerged) {
            if (s.getType() == OfferSlot.Type.MONEY)
                outputMoney.add(s);
            else
                outputItems.add(s);
        }

        int cursorX = x;
        cursorX = renderSlotsSection(g, inputItems, inputMoney, cursorX, y, balances, true);
        g.drawCenteredString(font, "→", cursorX + 10, y + (rowHeight - 8) / 2, GuiTheme.ARROW_TEXT);
        cursorX += 20;
        renderSlotsSection(g, outputItems, outputMoney, cursorX, y, balances, false);
    }

    private int renderSlotsSection(GuiGraphics g, List<OfferSlot> items, List<OfferSlot> money, int x, int y,
            Map<String, Long> balances, boolean isInput) {
        int cursorX = x;
        if (items.isEmpty() && money.isEmpty())
            return cursorX;

        if (!money.isEmpty()) {
            String[] order = { "koga", "loren", "auren" };
            int moneyCols = 0;
            for (int i = 0; i < 3; i++) {
                OfferSlot slot = null;
                for (OfferSlot m : money) {
                    if (m.getCurrencyType() != null && m.getCurrencyType().equalsIgnoreCase(order[i])
                            && m.getAmount() > 0) {
                        slot = m;
                        break;
                    }
                }
                if (slot != null) {
                    int sx = cursorX + moneyCols * 18;
                    boolean affordable = isSlotAffordable(slot, balances);
                    renderMoneySlotAt(g, slot, sx, y, affordable, isInput);
                    moneyCols++;
                }
            }
            cursorX += moneyCols * 18;
        }

        if (!items.isEmpty()) {
            if (!money.isEmpty())
                cursorX += 4;
            int itemCols = Math.min(3, Math.max(1, items.size()));
            for (int i = 0; i < items.size(); i++) {
                int row = i / 3, col = i % 3;
                int sx = cursorX + col * 18;
                int sy = y + row * 18;
                OfferSlot slot = items.get(i);
                boolean affordable = isSlotAffordable(slot, balances);
                renderItemSlotAt(g, slot, sx, sy, affordable, isInput);
            }
            cursorX += itemCols * 18;
        }
        return cursorX;
    }

    private void renderItemSlotAt(GuiGraphics g, OfferSlot slot, int x, int y, boolean affordable, boolean isInput) {
        GuiTheme.drawSlotBox(g, x - 1, y - 1);
        var item = ForgeRegistries.ITEMS.getValue(new ResourceLocation(slot.getItemId()));
        if (item != null) {
            ItemStack stack = itemStackFromSlot(slot);
            g.renderItem(stack, x, y);
            slotHitBoxes.add(new SlotHitBox(x, y, stack));
            if (isInput && !affordable) {
                g.pose().pushPose();
                g.pose().translate(0, 0, 199);
                g.fill(x - 1, y - 1, x + 17, y + 17, 0x44FF0000);
                g.pose().popPose();
            }
            if (slot.getItemCount() > 1) {
                String countStr = String.valueOf(slot.getItemCount());
                int textX = x + 17 - font.width(countStr);
                g.pose().pushPose();
                g.pose().translate(0, 0, 200);
                g.drawString(font, countStr, textX, y + 9, 0xFFFFFF, true);
                g.pose().popPose();
            }
        } else {
            g.drawString(font, slot.getItemId(), x, y + 4, GuiTheme.SECONDARY_TEXT, false);
        }
    }

    private void renderMoneySlotAt(GuiGraphics g, OfferSlot slot, int x, int y, boolean affordable, boolean isInput) {
        GuiTheme.drawSlotBox(g, x - 1, y - 1);
        String currency = slot.getCurrencyType();
        long amount = slot.getAmount();
        Item currencyItem = getCurrencyItem(currency);
        if (currencyItem != null) {
            ItemStack currencyStack = new ItemStack(currencyItem,
                    amount > Integer.MAX_VALUE ? 1 : (int) Math.min(amount, 99));
            g.renderItem(currencyStack, x, y);
            slotHitBoxes.add(new SlotHitBox(x, y, currencyStack));
            if (isInput && !affordable) {
                g.pose().pushPose();
                g.pose().translate(0, 0, 199);
                g.fill(x - 1, y - 1, x + 17, y + 17, 0x44FF0000);
                g.pose().popPose();
            }
            String countStr = amount >= 1000 ? (amount / 1000) + "k" : String.valueOf(amount);
            int textColor = 0xFFFFFFFF;
            int textX = x + 17 - font.width(countStr);
            g.pose().pushPose();
            g.pose().translate(0, 0, 200);
            g.drawString(font, countStr, textX, y + 9, textColor, true);
            g.pose().popPose();
        } else {
            int textColor = 0xFFFFFFFF;
            g.drawString(font, String.valueOf(amount), x + 2, y + 4, textColor, false);
        }
    }

    private ItemStack itemStackFromSlot(OfferSlot slot) {
        var item = ForgeRegistries.ITEMS.getValue(new ResourceLocation(slot.getItemId()));
        if (item == null)
            return ItemStack.EMPTY;
        ItemStack stack = new ItemStack(item, slot.getItemCount());
        if (slot.getItemNbt() != null) {
            try {
                stack.setTag(TagParser.parseTag(slot.getItemNbt()));
            } catch (Exception ignored) {
            }
        }
        return stack;
    }

    private ItemStack getHoveredOfferItem(int mouseX, int mouseY) {
        for (SlotHitBox hitBox : slotHitBoxes) {
            if (hitBox.contains(mouseX, mouseY))
                return hitBox.stack();
        }
        return ItemStack.EMPTY;
    }

    private boolean isSlotAffordable(OfferSlot slot, Map<String, Long> balances) {
        if (slot.getType() == OfferSlot.Type.MONEY) {
            return canAffordMoneyWithConversion(slot.getCurrencyType(), slot.getAmount(), balances,
                    menu.getConversionRates());
        }
        return hasInventoryItemMatching(slot.getItemId(), slot.getItemCount(), slot.getItemNbt());
    }

    @Override
    protected void renderLabels(@Nonnull GuiGraphics g, int mouseX, int mouseY) {
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        List<TraderOffer> offers = menu.getOffers();
        int visibleCount = computeVisibleCount(offers, scrollOffset);
        int max = Math.max(0, offers.size() - visibleCount);
        if (delta > 0 && scrollOffset > 0) {
            scrollOffset--;
            rebuildButtons();
            return true;
        }
        if (delta < 0 && scrollOffset < max) {
            scrollOffset++;
            rebuildButtons();
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, delta);
    }

}
