package net.wisienek.bellamod.trader;

import net.minecraft.network.FriendlyByteBuf;

import java.util.ArrayList;
import java.util.List;

public class TraderOffer {

    private final List<OfferSlot> inputSlots;
    private final List<OfferSlot> outputSlots;
    private boolean enabled;

    public TraderOffer(List<OfferSlot> inputSlots, List<OfferSlot> outputSlots, boolean enabled) {
        this.inputSlots = new ArrayList<>(inputSlots);
        this.outputSlots = new ArrayList<>(outputSlots);
        this.enabled = enabled;
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeBoolean(enabled);
        buf.writeInt(inputSlots.size());
        for (OfferSlot slot : inputSlots)
            slot.encode(buf);
        buf.writeInt(outputSlots.size());
        for (OfferSlot slot : outputSlots)
            slot.encode(buf);
    }

    public static TraderOffer decode(FriendlyByteBuf buf) {
        boolean en = buf.readBoolean();
        int inCount = buf.readInt();
        List<OfferSlot> inputs = new ArrayList<>(inCount);
        for (int i = 0; i < inCount; i++)
            inputs.add(OfferSlot.decode(buf));
        int outCount = buf.readInt();
        List<OfferSlot> outputs = new ArrayList<>(outCount);
        for (int i = 0; i < outCount; i++)
            outputs.add(OfferSlot.decode(buf));
        return new TraderOffer(inputs, outputs, en);
    }

    public List<OfferSlot> getInputSlots() {
        return inputSlots;
    }

    public List<OfferSlot> getOutputSlots() {
        return outputSlots;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public boolean hasOutput() {
        for (OfferSlot slot : outputSlots) {
            if (slot.getType() == OfferSlot.Type.MONEY && slot.getAmount() > 0)
                return true;
            if (slot.getType() == OfferSlot.Type.ITEM && slot.getItemId() != null && !slot.getItemId().isEmpty())
                return true;
        }
        return false;
    }
}
