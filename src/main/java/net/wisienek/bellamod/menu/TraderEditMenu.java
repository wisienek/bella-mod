package net.wisienek.bellamod.menu;

import net.minecraft.nbt.TagParser;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;
import net.wisienek.bellamod.trader.OfferSlot;
import net.wisienek.bellamod.trader.TraderOffer;

import java.util.ArrayList;
import java.util.List;

public class TraderEditMenu extends AbstractContainerMenu {

    public static final int TEMPLATE_SLOTS = 18;
    public static final int PANEL_W = 400;

    private static final int TEMPLATE_INPUT_X = 43;
    private static final int TEMPLATE_INPUT_Y = 148;
    private static final int TEMPLATE_OUTPUT_X = 226;
    private static final int TEMPLATE_OUTPUT_Y = 148;

    public static final int INV_X = (PANEL_W - 9 * 18) / 2;
    public static final int INV_SECTION_TOP = 280;
    private static final int PLAYER_MAIN_Y = INV_SECTION_TOP + 14;
    private static final int PLAYER_HOTBAR_Y = PLAYER_MAIN_Y + 54 + 4;

    private final String traderId;
    private final String displayNameRaw;
    private final List<TraderOffer> offers;
    private final SimpleContainer templateSlots;

    public TraderEditMenu(int windowId, Inventory playerInv, String traderId, String displayNameRaw,
            List<TraderOffer> offers, SimpleContainer templateSlots) {
        super(ModMenuTypes.TRADER_EDIT.get(), windowId);
        this.traderId = traderId;
        this.displayNameRaw = displayNameRaw != null ? displayNameRaw : "";
        this.offers = new ArrayList<>(offers);
        this.templateSlots = templateSlots;

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 3; col++) {
                addSlot(new Slot(templateSlots, col + row * 3, TEMPLATE_INPUT_X + col * 18,
                        TEMPLATE_INPUT_Y + row * 18));
            }
        }
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 3; col++) {
                addSlot(new Slot(templateSlots, 9 + col + row * 3, TEMPLATE_OUTPUT_X + col * 18,
                        TEMPLATE_OUTPUT_Y + row * 18));
            }
        }

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(playerInv, col + row * 9 + 9, INV_X + col * 18, PLAYER_MAIN_Y + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(playerInv, col, INV_X + col * 18, PLAYER_HOTBAR_Y));
        }
    }

    public static TraderEditMenu fromBuffer(int windowId, Inventory playerInv, FriendlyByteBuf buf) {
        String traderId = buf.readUtf();
        String displayNameRaw = buf.readUtf();
        List<TraderOffer> offers = TraderMenu.readOffers(buf);
        SimpleContainer template = new SimpleContainer(TEMPLATE_SLOTS);
        populateTemplateFromOffers(template, offers);
        return new TraderEditMenu(windowId, playerInv, traderId, displayNameRaw, offers, template);
    }

    public static void populateTemplateFromOffers(SimpleContainer template, List<TraderOffer> offers) {
        for (int i = 0; i < template.getContainerSize(); i++)
            template.setItem(i, ItemStack.EMPTY);
        if (offers.isEmpty())
            return;
        TraderOffer first = offers.get(0);
        int idx = 0;
        for (OfferSlot slot : first.getInputSlots()) {
            if (slot.getType() == OfferSlot.Type.ITEM && idx < 9) {
                template.setItem(idx, slotToStack(slot));
                idx++;
            }
        }
        idx = 0;
        for (OfferSlot slot : first.getOutputSlots()) {
            if (slot.getType() == OfferSlot.Type.ITEM && idx < 9) {
                template.setItem(9 + idx, slotToStack(slot));
                idx++;
            }
        }
    }

    private static ItemStack slotToStack(OfferSlot slot) {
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

    public static void writeToBuffer(FriendlyByteBuf buf, String traderId, String displayNameRaw,
            List<TraderOffer> offers) {
        buf.writeUtf(traderId);
        buf.writeUtf(displayNameRaw != null ? displayNameRaw : "");
        TraderMenu.writeOffers(buf, offers);
    }

    @Override
    public boolean stillValid(Player player) {
        return true;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        ItemStack copy = ItemStack.EMPTY;
        Slot slot = slots.get(index);
        if (slot != null && slot.hasItem()) {
            ItemStack stack = slot.getItem();
            copy = stack.copy();
            if (index < TEMPLATE_SLOTS) {
                if (!moveItemStackTo(stack, TEMPLATE_SLOTS, slots.size(), true))
                    return ItemStack.EMPTY;
            } else {
                if (!moveItemStackTo(stack, 0, TEMPLATE_SLOTS, false))
                    return ItemStack.EMPTY;
            }
            if (stack.isEmpty())
                slot.set(ItemStack.EMPTY);
            else
                slot.setChanged();
        }
        return copy;
    }

    public String getTraderId() {
        return traderId;
    }

    public String getDisplayNameRaw() {
        return displayNameRaw;
    }

    public List<TraderOffer> getOffers() {
        return offers;
    }

    public SimpleContainer getTemplateSlots() {
        return templateSlots;
    }
}
