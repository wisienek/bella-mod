package net.wisienek.bellamod.client.gui.screens;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.wisienek.bellamod.client.gui.GuiTheme;
import net.wisienek.bellamod.network.NetworkHandler;
import net.wisienek.bellamod.network.packets.RequestTraderEditPacket;
import net.wisienek.bellamod.network.packets.TraderManagePacket;
import net.wisienek.bellamod.network.packets.UpdateTraderNamePacket;
import net.wisienek.bellamod.util.ColorCodeUtils;

import javax.annotation.Nonnull;

@OnlyIn(Dist.CLIENT)
public class NpcAdminPanelScreen extends Screen {

        private static final int PANEL_W = 260;
        private static final int PANEL_H = 178;

        private final String traderId;
        private final int entityId;
        private final String displayName;

        private int leftPos;
        private int topPos;
        private EditBox nameEdit;

        public NpcAdminPanelScreen(String traderId, int entityId, String displayName) {
                super(Component.translatable("bellamod.npc.admin.title"));
                this.traderId = traderId;
                this.entityId = entityId;
                this.displayName = displayName != null ? displayName : "";
        }

        @Override
        protected void init() {
                super.init();
                leftPos = (width - PANEL_W) / 2;
                topPos = (height - PANEL_H) / 2;

                nameEdit = new EditBox(font, leftPos + 50, topPos + 54, 150, 16,
                                Component.translatable("bellamod.npc.admin.name"));
                nameEdit.setValue(displayName);
                nameEdit.setMaxLength(64);
                nameEdit.setHint(Component.translatable("bellamod.trader.edit.name_hint"));
                addRenderableWidget(nameEdit);

                addRenderableWidget(Button.builder(Component.translatable("bellamod.gui.ok"),
                                b -> NetworkHandler.sendToServer(
                                                new UpdateTraderNamePacket(traderId, nameEdit.getValue())))
                                .bounds(leftPos + 204, topPos + 54, 32, 16)
                                .build());

                int row1Y = topPos + 110;
                int row2Y = topPos + 134;
                int btnW = 80;
                int gap = (PANEL_W - btnW * 3) / 4;

                addRenderableWidget(Button.builder(
                                Component.translatable("bellamod.npc.admin.edit_inventory"),
                                b -> {
                                        NetworkHandler.sendToServer(
                                                        new UpdateTraderNamePacket(traderId, nameEdit.getValue()));
                                        NetworkHandler.sendToServer(new RequestTraderEditPacket(traderId));
                                        onClose();
                                })
                                .bounds(leftPos + (PANEL_W - 120) / 2, row1Y, 120, 20)
                                .build());

                addRenderableWidget(Button.builder(
                                Component.translatable("bellamod.npc.admin.delete"),
                                b -> {
                                        NetworkHandler.sendToServer(new TraderManagePacket(traderId,
                                                        TraderManagePacket.Action.DELETE));
                                        onClose();
                                })
                                .bounds(leftPos + gap, row2Y, btnW, 20)
                                .build());

                addRenderableWidget(Button.builder(
                                Component.translatable("bellamod.npc.admin.store"),
                                b -> {
                                        NetworkHandler.sendToServer(new TraderManagePacket(traderId,
                                                        TraderManagePacket.Action.STORE));
                                        onClose();
                                })
                                .bounds(leftPos + gap * 2 + btnW, row2Y, btnW, 20)
                                .build());

                addRenderableWidget(Button.builder(
                                Component.translatable("bellamod.npc.admin.copy"),
                                b -> {
                                        NetworkHandler.sendToServer(new TraderManagePacket(traderId,
                                                        TraderManagePacket.Action.COPY));
                                        onClose();
                                })
                                .bounds(leftPos + gap * 3 + btnW * 2, row2Y, btnW, 20)
                                .build());

                addRenderableWidget(Button.builder(
                                Component.translatable("bellamod.gui.close"),
                                b -> onClose())
                                .bounds(leftPos + PANEL_W - 40, topPos + 2, 36, 20)
                                .build());
        }

        @Override
        public void render(@Nonnull GuiGraphics g, int mouseX, int mouseY, float partialTick) {
                renderBackground(g);

                int x = leftPos;
                int y = topPos;

                GuiTheme.drawPanelBackground(g, x, y, PANEL_W, PANEL_H);
                GuiTheme.drawTitleBar(g, x, y, PANEL_W);
                g.drawCenteredString(font, Component.translatable("bellamod.npc.admin.title"), x + PANEL_W / 2, y + 7,
                                GuiTheme.TITLE_TEXT);

                int ry = y + 30;
                g.drawString(font, Component.translatable("bellamod.npc.admin.role").getString() + ":", x + 12, ry,
                                GuiTheme.LABEL_TEXT, false);
                g.drawString(font, Component.translatable("bellamod.npc.type.trader"), x + 50, ry,
                                GuiTheme.BRIGHT_TEXT, false);

                ry += 22;
                g.drawString(font, Component.translatable("bellamod.npc.admin.name").getString() + ":", x + 12, ry + 4,
                                GuiTheme.LABEL_TEXT, false);

                ry += 26;
                Component preview = ColorCodeUtils.parse(nameEdit.getValue());
                g.drawString(font, Component.translatable("bellamod.npc.admin.preview"), x + 12, ry,
                                GuiTheme.MUTED_TEXT, false);
                g.drawString(font, preview, x + 60, ry, GuiTheme.BRIGHT_TEXT, false);

                ry += 18;
                g.drawString(font, Component.translatable("bellamod.npc.admin.id"), x + 12, ry, GuiTheme.MUTED_TEXT,
                                false);
                g.drawString(font, traderId, x + 50, ry, GuiTheme.SECONDARY_TEXT, false);

                super.render(g, mouseX, mouseY, partialTick);
        }

        @Override
        public boolean isPauseScreen() {
                return false;
        }
}
