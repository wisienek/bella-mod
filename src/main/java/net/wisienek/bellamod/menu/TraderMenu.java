package net.wisienek.bellamod.menu;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.wisienek.bellamod.trader.TraderOffer;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class TraderMenu extends AbstractContainerMenu {

    public static final int PANEL_W = 340;
    public static final int PANEL_H = 210;

    public static final int INV_X = (PANEL_W - 9 * 18) / 2;
    public static final int INV_SECTION_TOP = PANEL_H + 4;
    private static final int INV_MAIN_Y = INV_SECTION_TOP + 14;
    private static final int INV_HOTBAR_Y = INV_MAIN_Y + 54 + 4;

    private final String traderId;
    private final String displayNameRaw;
    private final List<TraderOffer> offers;
    private final Map<String, Long> playerBalances;
    private final Map<String, Double> conversionRates;

    public TraderMenu(int windowId, Inventory playerInv, String traderId, String displayNameRaw,
            List<TraderOffer> offers, Map<String, Long> playerBalances, Map<String, Double> conversionRates) {
        super(ModMenuTypes.TRADER.get(), windowId);
        this.traderId = traderId;
        this.displayNameRaw = displayNameRaw != null ? displayNameRaw : "";
        this.offers = new ArrayList<>(offers);
        this.playerBalances = new HashMap<>(playerBalances);
        this.conversionRates = new HashMap<>(conversionRates);

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(playerInv, col + row * 9 + 9, INV_X + col * 18, INV_MAIN_Y + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(playerInv, col, INV_X + col * 18, INV_HOTBAR_Y));
        }
    }

    public static TraderMenu fromBuffer(int windowId, Inventory playerInv, FriendlyByteBuf buf) {
        String traderId = buf.readUtf();
        String displayNameRaw = buf.readUtf();
        List<TraderOffer> offers = readOffers(buf);
        Map<String, Long> balances = readBalances(buf);
        Map<String, Double> conversions = readConversions(buf);
        return new TraderMenu(windowId, playerInv, traderId, displayNameRaw, offers, balances, conversions);
    }

    @Override
    public boolean stillValid(Player player) {
        return true;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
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

    public Map<String, Long> getPlayerBalances() {
        return playerBalances;
    }

    public Map<String, Double> getConversionRates() {
        return conversionRates;
    }

    public static void writeOffers(FriendlyByteBuf buf, List<TraderOffer> offers) {
        buf.writeInt(offers.size());
        for (TraderOffer offer : offers)
            offer.encode(buf);
    }

    public static List<TraderOffer> readOffers(FriendlyByteBuf buf) {
        int count = buf.readInt();
        List<TraderOffer> list = new ArrayList<>(count);
        for (int i = 0; i < count; i++)
            list.add(TraderOffer.decode(buf));
        return list;
    }

    public static void writeBalances(FriendlyByteBuf buf, Map<String, Long> balances) {
        buf.writeInt(balances.size());
        for (var entry : balances.entrySet()) {
            buf.writeUtf(entry.getKey());
            buf.writeLong(entry.getValue());
        }
    }

    public static Map<String, Long> readBalances(FriendlyByteBuf buf) {
        int count = buf.readInt();
        Map<String, Long> map = new HashMap<>(count);
        for (int i = 0; i < count; i++) {
            map.put(buf.readUtf(), buf.readLong());
        }
        return map;
    }

    public static void writeConversions(FriendlyByteBuf buf, Map<String, Double> conversions) {
        buf.writeInt(conversions.size());
        for (var entry : conversions.entrySet()) {
            buf.writeUtf(entry.getKey());
            buf.writeDouble(entry.getValue());
        }
    }

    public static Map<String, Double> readConversions(FriendlyByteBuf buf) {
        int count = buf.readInt();
        Map<String, Double> map = new HashMap<>(count);
        for (int i = 0; i < count; i++) {
            map.put(buf.readUtf(), buf.readDouble());
        }
        return map;
    }
}
