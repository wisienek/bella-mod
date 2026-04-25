package net.wisienek.bellamod.trader;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.wisienek.bellamod.util.ColorCodeUtils;

import java.util.ArrayList;
import java.util.List;

/**
 * Utility for creating and reading trader snapshot items (echo shards).
 *
 * Shard NBT layout:
 * bellamod_trader: {
 * traderId: String,
 * nameRaw: String,
 * mode: "store" | "copy",
 * offers: String (JSON array)
 * }
 */
public final class TraderShardUtil {

    public static final String NBT_ROOT = "bellamod_trader";
    public static final String KEY_TRADER_ID = "traderId";
    public static final String KEY_NAME_RAW = "nameRaw";
    public static final String KEY_MODE = "mode";
    public static final String KEY_OFFERS = "offers";

    public static final String MODE_STORE = "store";
    public static final String MODE_COPY = "copy";

    private static final Gson GSON = new Gson();

    private TraderShardUtil() {
    }

    /**
     * Creates an echo shard carrying a full trader snapshot.
     *
     * @param traderId the trader's ID
     * @param nameRaw  the raw (colour-coded) display name
     * @param offers   full offer list
     * @param mode     {@link #MODE_STORE} or {@link #MODE_COPY}
     */
    public static ItemStack createShard(String traderId, String nameRaw, List<TraderOffer> offers, String mode) {
        ItemStack shard = new ItemStack(Items.ECHO_SHARD);

        CompoundTag root = new CompoundTag();
        root.putString(KEY_TRADER_ID, traderId);
        root.putString(KEY_NAME_RAW, nameRaw);
        root.putString(KEY_MODE, mode);

        TraderOfferManager manager = TraderOfferManager.getInstance();
        JsonArray arr = new JsonArray();
        for (TraderOffer offer : offers)
            arr.add(manager.serializeOffer(offer));
        root.putString(KEY_OFFERS, GSON.toJson(arr));

        CompoundTag tag = shard.getOrCreateTag();
        tag.put(NBT_ROOT, root);

        Component nameComponent = nameRaw.isEmpty()
                ? Component.literal(traderId)
                : ColorCodeUtils.parse(nameRaw);

        CompoundTag display = tag.getCompound("display");
        display.putString("Name", Component.Serializer.toJson(nameComponent));

        String modeKey = MODE_STORE.equals(mode) ? "bellamod.trader.shard.mode.stored"
                : "bellamod.trader.shard.mode.copied";
        ListTag loreTag = new ListTag();
        loreTag.add(StringTag.valueOf(Component.Serializer.toJson(
                Component.translatable(modeKey).withStyle(net.minecraft.ChatFormatting.GRAY))));
        loreTag.add(StringTag.valueOf(Component.Serializer.toJson(
                Component.translatable("bellamod.trader.shard.lore.id", traderId))));
        loreTag.add(StringTag.valueOf(Component.Serializer.toJson(
                Component.translatable("bellamod.trader.shard.lore.offers", offers.size()))));
        display.put("Lore", loreTag);
        tag.put("display", display);

        ListTag enchantments = new ListTag();
        CompoundTag enchant = new CompoundTag();
        enchant.putString("id", "minecraft:aqua_affinity");
        enchant.putShort("lvl", (short) 1);
        enchantments.add(enchant);
        tag.put("Enchantments", enchantments);
        tag.putInt("HideFlags", 1);

        return shard;
    }

    public static boolean isTraderShard(ItemStack stack) {
        if (!stack.is(Items.ECHO_SHARD))
            return false;
        CompoundTag tag = stack.getTag();
        return tag != null && tag.contains(NBT_ROOT);
    }

    public static CompoundTag getShardData(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        if (tag == null)
            return null;
        return tag.getCompound(NBT_ROOT);
    }

    public static List<TraderOffer> readOffers(CompoundTag shardData) {
        String json = shardData.getString(KEY_OFFERS);
        JsonArray arr = GSON.fromJson(json, JsonArray.class);
        TraderOfferManager manager = TraderOfferManager.getInstance();
        List<TraderOffer> result = new ArrayList<>();
        for (var el : arr)
            result.add(manager.deserializeOffer(el.getAsJsonObject()));
        return result;
    }
}
