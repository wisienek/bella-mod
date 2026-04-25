package net.wisienek.bellamod.entity;

import net.bella.bridge.BridgeRegistry;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.network.NetworkHooks;
import net.wisienek.bellamod.item.ModItems;
import net.wisienek.bellamod.menu.TraderMenu;
import net.wisienek.bellamod.trader.OfferSlot;
import net.wisienek.bellamod.trader.TraderOffer;
import net.wisienek.bellamod.trader.TraderOfferManager;
import net.wisienek.bellamod.util.ColorCodeUtils;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class TraderEntity extends PathfinderMob {

    private static final String[] CURRENCIES = { "koga", "loren", "auren" };

    private static final EntityDataAccessor<String> TRADER_ID = SynchedEntityData.defineId(TraderEntity.class,
            EntityDataSerializers.STRING);

    private String customNameRaw = null;

    public TraderEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        this.setNoAi(false);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(TRADER_ID, "default");
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(1, new LookAtPlayerGoal(this, Player.class, 8.0F));
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 20.0)
                .add(Attributes.MOVEMENT_SPEED, 0.0);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return false;
    }

    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        return true;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public void push(double x, double y, double z) {
    }

    @Override
    protected void doPush(Entity entity) {
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND)
            return InteractionResult.PASS;
        ItemStack held = player.getItemInHand(hand);
        if (held.is(ModItems.ADMIN_TOOL.get()))
            return InteractionResult.PASS;

        if (!level().isClientSide() && player instanceof ServerPlayer serverPlayer) {
            String traderId = getTraderId();
            String nameRaw = getCustomNameRaw();
            List<TraderOffer> offers = TraderOfferManager.getInstance().getEnabledOffers(traderId);
            Map<String, Long> balances = collectBalances(serverPlayer, offers);
            Map<String, Double> conversions = collectConversions();

            NetworkHooks.openScreen(serverPlayer,
                    new net.minecraft.world.SimpleMenuProvider(
                            (id, inv, p) -> new TraderMenu(id, inv, traderId, nameRaw, offers, balances, conversions),
                            Component.literal(traderId)),
                    buf -> {
                        buf.writeUtf(traderId);
                        buf.writeUtf(nameRaw);
                        TraderMenu.writeOffers(buf, offers);
                        TraderMenu.writeBalances(buf, balances);
                        TraderMenu.writeConversions(buf, conversions);
                    });
        }
        return InteractionResult.sidedSuccess(level().isClientSide());
    }

    private Map<String, Long> collectBalances(ServerPlayer player, List<TraderOffer> offers) {
        Map<String, Long> balances = new HashMap<>();
        if (!BridgeRegistry.isReady())
            return balances;
        for (TraderOffer offer : offers) {
            for (OfferSlot slot : offer.getInputSlots()) {
                if (slot.getType() == OfferSlot.Type.MONEY) {
                    balances.computeIfAbsent(slot.getCurrencyType(), currency -> {
                        try {
                            return (long) BridgeRegistry.getEconomy().getBalance(player.getUUID(), currency);
                        } catch (Exception e) {
                            return 0L;
                        }
                    });
                }
            }
        }
        return balances;
    }

    private Map<String, Double> collectConversions() {
        Map<String, Double> map = new HashMap<>();
        if (!BridgeRegistry.isReady())
            return map;

        try {
            var economy = BridgeRegistry.getEconomy();
            for (String from : CURRENCIES) {
                for (String to : CURRENCIES) {
                    if (from.equals(to))
                        continue;
                    try {
                        double c = economy.getConversion(from, to);
                        if (c > 0)
                            map.put(from + "|" + to, c);
                    } catch (AbstractMethodError ignored) {
                    }
                }
            }
        } catch (Throwable ignored) {
        }
        return map;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("TraderId", getTraderId());
        if (customNameRaw != null)
            tag.putString("CustomNameRaw", customNameRaw);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("TraderId"))
            setTraderId(tag.getString("TraderId"));
        if (tag.contains("CustomNameRaw"))
            setCustomNameFromRaw(tag.getString("CustomNameRaw"));
    }

    public String getTraderId() {
        return this.entityData.get(TRADER_ID);
    }

    public void setTraderId(String id) {
        this.entityData.set(TRADER_ID, id);
    }

    public String getCustomNameRaw() {
        return customNameRaw != null ? customNameRaw : "";
    }

    public void setCustomNameFromRaw(String raw) {
        this.customNameRaw = (raw == null || raw.isEmpty()) ? null : raw;
        setCustomName(customNameRaw == null ? null : ColorCodeUtils.parse(customNameRaw));
    }
}
