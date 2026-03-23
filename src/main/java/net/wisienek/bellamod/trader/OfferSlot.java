package net.wisienek.bellamod.trader;

import net.minecraft.network.FriendlyByteBuf;

public class OfferSlot {

    public enum Type { MONEY, ITEM }

    private final Type type;

    private String currencyType;
    private long amount;

    private String itemId;
    private int itemCount;
    private String itemNbt;

    private OfferSlot(Type type) {
        this.type = type;
    }

    public static OfferSlot money(String currencyType, long amount) {
        OfferSlot s = new OfferSlot(Type.MONEY);
        s.currencyType = currencyType;
        s.amount = amount;
        return s;
    }

    public static OfferSlot item(String itemId, int count) {
        OfferSlot s = new OfferSlot(Type.ITEM);
        s.itemId = itemId;
        s.itemCount = count;
        return s;
    }

    public static OfferSlot item(String itemId, int count, String nbt) {
        OfferSlot s = item(itemId, count);
        s.itemNbt = nbt;
        return s;
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeUtf(type.name());
        if (type == Type.MONEY) {
            buf.writeUtf(currencyType);
            buf.writeLong(amount);
        } else {
            buf.writeUtf(itemId);
            buf.writeInt(itemCount);
            buf.writeBoolean(itemNbt != null);
            if (itemNbt != null) buf.writeUtf(itemNbt);
        }
    }

    public static OfferSlot decode(FriendlyByteBuf buf) {
        Type t = Type.valueOf(buf.readUtf());
        if (t == Type.MONEY) {
            return OfferSlot.money(buf.readUtf(), buf.readLong());
        } else {
            String id = buf.readUtf();
            int count = buf.readInt();
            String nbt = buf.readBoolean() ? buf.readUtf() : null;
            return OfferSlot.item(id, count, nbt);
        }
    }

    public Type getType() { return type; }
    public String getCurrencyType() { return currencyType; }
    public long getAmount() { return amount; }
    public void setAmount(long amount) { this.amount = amount; }
    public String getItemId() { return itemId; }
    public void setItemId(String itemId) { this.itemId = itemId; }
    public int getItemCount() { return itemCount; }
    public void setItemCount(int count) { this.itemCount = count; }
    public String getItemNbt() { return itemNbt; }
    public void setItemNbt(String nbt) { this.itemNbt = nbt; }
}
