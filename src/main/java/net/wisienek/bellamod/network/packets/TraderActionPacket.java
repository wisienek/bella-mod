package net.wisienek.bellamod.network.packets;

import net.minecraft.nbt.TagParser;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.registries.ForgeRegistries;
import net.bella.bridge.BridgeRegistry;
import net.wisienek.bellamod.BellaMod;
import net.wisienek.bellamod.menu.TraderMenu;
import net.wisienek.bellamod.network.NetworkHandler;
import net.wisienek.bellamod.trader.OfferSlot;
import net.wisienek.bellamod.trader.TraderOffer;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

public class TraderActionPacket {

    private final int offerIndex;

    public TraderActionPacket(int offerIndex) {
        this.offerIndex = offerIndex;
    }

    public static void encode(TraderActionPacket packet, FriendlyByteBuf buf) {
        buf.writeInt(packet.offerIndex);
    }

    public static TraderActionPacket decode(FriendlyByteBuf buf) {
        return new TraderActionPacket(buf.readInt());
    }

    public static void handle(TraderActionPacket packet, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player == null)
                return;

            if (!(player.containerMenu instanceof TraderMenu menu)) {
                NetworkHandler.sendToClient(player, new TraderActionResultPacket(false, "No trader open"));
                return;
            }

            var offers = menu.getOffers();
            if (packet.offerIndex < 0 || packet.offerIndex >= offers.size()) {
                NetworkHandler.sendToClient(player, new TraderActionResultPacket(false, "Invalid offer"));
                return;
            }

            TraderOffer offer = offers.get(packet.offerIndex);
            if (!offer.isEnabled()) {
                NetworkHandler.sendToClient(player, new TraderActionResultPacket(false, "Offer not available"));
                return;
            }

            if (!canAfford(player, offer)) {
                NetworkHandler.sendToClient(player, new TraderActionResultPacket(false, "Not enough"));
                return;
            }
            if (!applyInputCosts(player, offer)) {
                NetworkHandler.sendToClient(player, new TraderActionResultPacket(false, "Payment failed"));
                return;
            }
            applyOutputRewards(player, offer);

            NetworkHandler.sendToClient(player, new TraderActionResultPacket(true, ""));
        });
        ctx.get().setPacketHandled(true);
    }

    private static boolean canAfford(ServerPlayer player, TraderOffer offer) {
        Map<String, Long> requiredMoney = new HashMap<>();
        for (OfferSlot slot : offer.getInputSlots()) {
            if (slot.getType() == OfferSlot.Type.MONEY) {
                requiredMoney.merge(slot.getCurrencyType(), slot.getAmount(), Long::sum);
            } else {
                if (!hasBarterItems(player, slot.getItemId(), slot.getItemCount()))
                    return false;
            }
        }
        if (!requiredMoney.isEmpty()) {
            if (!BridgeRegistry.isReady())
                return false;
            try {
                for (Map.Entry<String, Long> entry : requiredMoney.entrySet()) {
                    if (!BridgeRegistry.getEconomy().has(player.getUUID(), entry.getKey(), (double) entry.getValue()))
                        return false;
                }
            } catch (Throwable e) {
                BellaMod.LOGGER.warn("Bridge economy not ready: " + e.getMessage());
                return false;
            }
        }
        return true;
    }

    private static boolean applyInputCosts(ServerPlayer player, TraderOffer offer) {
        List<OfferSlot> withdrawn = new ArrayList<>();
        for (OfferSlot slot : offer.getInputSlots()) {
            if (slot.getType() != OfferSlot.Type.MONEY) {
                continue;
            }
            boolean paid = false;
            try {
                paid = BridgeRegistry.getEconomy().withdraw(player.getUUID(), slot.getCurrencyType(),
                        (double) slot.getAmount());
            } catch (Throwable e) {
                BellaMod.LOGGER.warn("Failed to withdraw " + slot.getAmount() + " " + slot.getCurrencyType()
                        + ": " + e.getMessage());
            }
            if (!paid) {
                refundWithdrawals(player, withdrawn);
                return false;
            }
            withdrawn.add(slot);
        }
        for (OfferSlot slot : offer.getInputSlots()) {
            if (slot.getType() != OfferSlot.Type.MONEY) {
                takeBarterItems(player, slot.getItemId(), slot.getItemCount());
            }
        }
        return true;
    }

    private static void refundWithdrawals(ServerPlayer player, List<OfferSlot> withdrawn) {
        for (OfferSlot slot : withdrawn) {
            try {
                BridgeRegistry.getEconomy().deposit(player.getUUID(), slot.getCurrencyType(),
                        (double) slot.getAmount());
            } catch (Throwable e) {
                BellaMod.LOGGER.warn("Failed to refund " + slot.getAmount() + " " + slot.getCurrencyType()
                        + ": " + e.getMessage());
            }
        }
    }

    private static void applyOutputRewards(ServerPlayer player, TraderOffer offer) {
        for (OfferSlot slot : offer.getOutputSlots()) {
            if (slot.getType() == OfferSlot.Type.MONEY) {
                try {
                    BridgeRegistry.getEconomy().deposit(player.getUUID(), slot.getCurrencyType(),
                            (double) slot.getAmount());
                } catch (Throwable e) {
                    BellaMod.LOGGER.warn("Failed to deposit " + slot.getAmount() + " " + slot.getCurrencyType()
                            + ": " + e.getMessage());
                }
            } else {
                ItemStack output = buildItemStack(slot);
                if (!output.isEmpty()) {
                    if (!player.getInventory().add(output)) {
                        player.drop(output, false);
                    }
                }
            }
        }
    }

    private static boolean hasBarterItems(ServerPlayer player, String itemId, int count) {
        var item = ForgeRegistries.ITEMS.getValue(new ResourceLocation(itemId));
        if (item == null)
            return false;
        int found = 0;
        for (ItemStack stack : player.getInventory().items) {
            if (stack.is(item))
                found += stack.getCount();
        }
        return found >= count;
    }

    private static void takeBarterItems(ServerPlayer player, String itemId, int count) {
        var item = ForgeRegistries.ITEMS.getValue(new ResourceLocation(itemId));
        if (item == null)
            return;
        int toRemove = count;
        for (ItemStack stack : player.getInventory().items) {
            if (stack.is(item) && toRemove > 0) {
                int take = Math.min(stack.getCount(), toRemove);
                stack.shrink(take);
                toRemove -= take;
            }
        }
    }

    private static ItemStack buildItemStack(OfferSlot slot) {
        var item = ForgeRegistries.ITEMS.getValue(new ResourceLocation(slot.getItemId()));
        if (item == null)
            return ItemStack.EMPTY;
        ItemStack stack = new ItemStack(item, slot.getItemCount());
        if (slot.getItemNbt() != null) {
            try {
                stack.setTag(TagParser.parseTag(slot.getItemNbt().toString()));
            } catch (Exception ignored) {
            }
        }
        return stack;
    }
}
