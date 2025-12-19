package net.wisienek.bellamod.network.packets;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import net.wisienek.bellamod.BellaMod;
import net.wisienek.bellamod.data.AbilityTemplate;
import net.wisienek.bellamod.data.AbilityTemplateManager;
import net.wisienek.bellamod.data.AbilityType;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

public class SyncAbilityTemplatesPacket {

    private final List<AbilityTemplate> templates;

    public SyncAbilityTemplatesPacket(List<AbilityTemplate> templates) {
        this.templates = templates;
    }

    public static void encode(SyncAbilityTemplatesPacket packet, FriendlyByteBuf buf) {
        buf.writeInt(packet.templates.size());
        for (AbilityTemplate template : packet.templates) {
            buf.writeUtf(template.getId() != null ? template.getId() : "");
            buf.writeUtf(template.getName() != null ? template.getName() : "");
            buf.writeUtf(template.getDescription() != null ? template.getDescription() : "");
            buf.writeUtf(template.getType() != null ? template.getType().name() : "OFFENSIVE");
            buf.writeInt(template.getStrengthPerLevel());
            buf.writeInt(template.getAgilityPerLevel());
            buf.writeInt(template.getIntelligencePerLevel());
            buf.writeInt(template.getBaseCost());
            buf.writeInt(template.getCostPerLevel());
            buf.writeBoolean(template.isCustom());
        }
    }

    public static SyncAbilityTemplatesPacket decode(FriendlyByteBuf buf) {
        int count = buf.readInt();
        List<AbilityTemplate> templates = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            String id = buf.readUtf();
            String name = buf.readUtf();
            String description = buf.readUtf();
            String typeStr = buf.readUtf();
            AbilityType type = AbilityType.fromJson(typeStr);
            int strengthPerLevel = buf.readInt();
            int agilityPerLevel = buf.readInt();
            int intelligencePerLevel = buf.readInt();
            int baseCost = buf.readInt();
            int costPerLevel = buf.readInt();
            boolean isCustom = buf.readBoolean();

            AbilityTemplate template = new AbilityTemplate();
            template.setId(id);
            template.setName(name);
            template.setDescription(description);
            template.setType(type);
            template.setStrengthPerLevel(strengthPerLevel);
            template.setAgilityPerLevel(agilityPerLevel);
            template.setIntelligencePerLevel(intelligencePerLevel);
            template.setBaseCost(baseCost);
            template.setCostPerLevel(costPerLevel);
            template.setCustom(isCustom);
            templates.add(template);
        }
        return new SyncAbilityTemplatesPacket(templates);
    }

    public static void handle(SyncAbilityTemplatesPacket packet, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> {
            AbilityTemplateManager manager = AbilityTemplateManager.getInstance();
            manager.clear();
            for (AbilityTemplate template : packet.templates) {
                manager.add(template);
            }
            BellaMod.LOGGER.info("Synced {} ability templates to client", packet.templates.size());
        }));
        ctx.get().setPacketHandled(true);
    }
}
