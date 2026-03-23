package net.wisienek.bellamod.client.gui.screens;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.wisienek.bellamod.network.NetworkHandler;
import net.wisienek.bellamod.network.packets.SpawnTraderPacket;

import javax.annotation.Nonnull;

@OnlyIn(Dist.CLIENT)
public class CreateNpcScreen extends Screen {

    public enum NpcType {
        TRADER("bellamod.npc.type.trader");

        public final String langKey;

        NpcType(String langKey) {
            this.langKey = langKey;
        }
    }

    private static final int PANEL_W = 240;
    private static final int PANEL_H = 140;
    private static final NpcType[] TYPES = NpcType.values();

    private final BlockPos spawnPos;
    private int selectedType = 0;

    private int leftPos;
    private int topPos;

    public CreateNpcScreen(BlockPos spawnPos) {
        super(Component.translatable("bellamod.npc.create.title"));
        this.spawnPos = spawnPos;
    }

    @Override
    protected void init() {
        super.init();
        leftPos = (width - PANEL_W) / 2;
        topPos = (height - PANEL_H) / 2;

        // Type selector: prev / next
        addRenderableWidget(Button.builder(Component.literal("<"),
                b -> {
                    selectedType = (selectedType - 1 + TYPES.length) % TYPES.length;
                    refreshButtons();
                })
                .bounds(leftPos + 20, topPos + 60, 20, 20)
                .build());

        addRenderableWidget(Button.builder(Component.literal(">"),
                b -> {
                    selectedType = (selectedType + 1) % TYPES.length;
                    refreshButtons();
                })
                .bounds(leftPos + PANEL_W - 40, topPos + 60, 20, 20)
                .build());

        // Create button
        addRenderableWidget(Button.builder(
                Component.translatable("bellamod.npc.create.confirm"),
                b -> {
                    NetworkHandler.sendToServer(new SpawnTraderPacket(spawnPos));
                    onClose();
                })
                .bounds(leftPos + (PANEL_W - 100) / 2, topPos + 100, 100, 20)
                .build());

        // Close button
        addRenderableWidget(Button.builder(
                Component.translatable("bellamod.gui.close"),
                b -> onClose())
                .bounds(leftPos + PANEL_W - 32, topPos + 3, 28, 18)
                .build());
    }

    private void refreshButtons() {
        clearWidgets();
        init();
    }

    @Override
    public void render(@Nonnull GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        renderBackground(g);

        int x = leftPos;
        int y = topPos;

        // Background
        g.fill(x, y, x + PANEL_W, y + PANEL_H, 0xFF1A1A1A);
        g.fill(x, y, x + PANEL_W, y + 1, 0xFF555555);
        g.fill(x, y + PANEL_H - 1, x + PANEL_W, y + PANEL_H, 0xFF555555);
        g.fill(x, y, x + 1, y + PANEL_H, 0xFF555555);
        g.fill(x + PANEL_W - 1, y, x + PANEL_W, y + PANEL_H, 0xFF555555);

        // Title bar
        g.fill(x, y, x + PANEL_W, y + 22, 0xFF2A2A2A);
        g.drawCenteredString(font, Component.translatable("bellamod.npc.create.title"), x + PANEL_W / 2, y + 7,
                0xFFD4AF37);
        g.fill(x + 4, y + 22, x + PANEL_W - 4, y + 23, 0xFF444444);

        // Type selector label
        g.drawCenteredString(font, Component.translatable("bellamod.npc.create.select_type"),
                x + PANEL_W / 2, y + 36, 0xFFAAAAAA);

        // Selected type name
        NpcType type = TYPES[selectedType];
        g.drawCenteredString(font, Component.translatable(type.langKey),
                x + PANEL_W / 2, y + 65, 0xFFFFFFFF);

        // Spawn position hint
        g.drawCenteredString(font,
                Component.literal(spawnPos.getX() + ", " + spawnPos.getY() + ", " + spawnPos.getZ()),
                x + PANEL_W / 2, y + 84, 0xFF666666);

        super.render(g, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
