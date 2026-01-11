package net.wisienek.bellamod.client.gui.screens;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.wisienek.bellamod.client.ClientKnownPlayersCache;
import net.wisienek.bellamod.network.NetworkHandler;
import net.wisienek.bellamod.network.packets.RequestKnownPlayersPacket;
import net.wisienek.bellamod.network.packets.RequestAdminPanelPacket;

import javax.annotation.Nonnull;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

public class AdminPlayerListScreen extends Screen {

    private static final int WIDTH = 360;
    private static final int HEIGHT = 260;

    private final Screen parent;
    private EditBox filterField;
    private List<ClientKnownPlayersCache.KnownPlayer> knownPlayers = new ArrayList<>();
    private List<ClientKnownPlayersCache.KnownPlayer> filteredPlayers = new ArrayList<>();
    private int scroll;
    private boolean dataRequested = false;

    public AdminPlayerListScreen(Screen parent) {
        super(Component.translatable("bellamod.admin.player_list.title"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        super.init();
        int leftPos = (width - WIDTH) / 2;
        int topPos = (height - HEIGHT) / 2;

        int filterY = topPos + 28;
        filterField = new EditBox(Minecraft.getInstance().font, leftPos + 10, filterY, WIDTH - 20, 18,
                Component.translatable("bellamod.admin.player_list.filter"));
        filterField.setResponder(v -> rebuildList());
        addRenderableWidget(filterField);

        if (ClientKnownPlayersCache.isEmpty() || !dataRequested) {
            dataRequested = true;
            NetworkHandler.sendToServer(new RequestKnownPlayersPacket());
        }
        knownPlayers = new ArrayList<>(ClientKnownPlayersCache.get());
        rebuildList();
    }

    @Override
    public void tick() {
        super.tick();
        if (ClientKnownPlayersCache.get().size() != knownPlayers.size()) {
            knownPlayers = new ArrayList<>(ClientKnownPlayersCache.get());
            rebuildList();
        }
    }

    private void rebuildList() {
        String filter = filterField != null ? filterField.getValue().toLowerCase() : "";

        filteredPlayers = knownPlayers.stream()
                .filter(p -> filter.isEmpty() || (p.name() != null && p.name().toLowerCase().contains(filter))
                        || p.uuid().toString().toLowerCase().contains(filter))
                .sorted(Comparator.comparing(
                        p -> (p.name() == null || p.name().isEmpty() ? p.uuid().toString() : p.name()).toLowerCase()))
                .toList();

        int listHeight = getListHeight();
        int contentHeight = filteredPlayers.size() * 18;
        int maxScroll = Math.max(0, contentHeight - listHeight);
        scroll = Math.max(0, Math.min(maxScroll, scroll));
    }

    private int getListHeight() {
        if (filterField == null) {
            return Math.max(40, HEIGHT - 60);
        }
        int topPos = (height - HEIGHT) / 2;
        int listTop = filterField.getY() + filterField.getHeight() + 10;
        return Math.max(40, HEIGHT - (listTop - topPos) - 40);
    }

    @Override
    public void render(@Nonnull GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        renderBackground(g);
        int leftPos = (width - WIDTH) / 2;
        int topPos = (height - HEIGHT) / 2;

        int bgColor = 0xFF2B2B2B;
        int borderColor = 0xFF000000;
        g.fill(leftPos, topPos, leftPos + WIDTH, topPos + HEIGHT, borderColor);
        g.fill(leftPos + 1, topPos + 1, leftPos + WIDTH - 1, topPos + HEIGHT - 1, bgColor);

        g.drawString(font, title, leftPos + 10, topPos + 6, 0xFFFFFF, false);

        int listTop = filterField.getY() + filterField.getHeight() + 10;
        int listHeight = getListHeight();
        int listX = leftPos + 10;
        int listWidth = WIDTH - 20;

        renderList(g, listX, listTop, listWidth, listHeight, mouseX, mouseY);

        super.render(g, mouseX, mouseY, partialTick);
    }

    private void renderList(GuiGraphics g, int x, int y, int width, int height, int mouseX, int mouseY) {
        g.enableScissor(x, y, x + width, y + height);

        int startY = y - scroll;
        int itemHeight = 18;

        for (ClientKnownPlayersCache.KnownPlayer player : filteredPlayers) {
            if (startY + itemHeight >= y && startY <= y + height) {
                boolean hovered = mouseX >= x && mouseX <= x + width && mouseY >= startY
                        && mouseY <= startY + itemHeight;
                if (hovered) {
                    g.fill(x, startY, x + width, startY + itemHeight, 0x33FFFFFF);
                }
                g.renderItem(new ItemStack(Items.PLAYER_HEAD), x + 2, startY + 1);
                int textX = x + 22;
                String name = player.name().isEmpty() ? player.uuid().toString() : player.name();
                String line = (player.online() ? "● " : "○ ") + name;
                int color = player.online() ? 0xFF55FF55 : 0xFFCCCCCC;
                g.drawString(font, line, textX, startY + 5, color, false);
            }
            startY += itemHeight;
        }

        g.disableScissor();

        int contentHeight = filteredPlayers.size() * itemHeight;
        int maxScroll = Math.max(0, contentHeight - height);
        if (maxScroll > 0) {
            int barHeight = Math.max(10, (int) (height * (height / (double) contentHeight)));
            int barY = y + (int) ((height - barHeight) * (scroll / (double) maxScroll));
            g.fill(x + width - 3, y, x + width - 1, y + height, 0xFF2A2A2A);
            g.fill(x + width - 3, barY, x + width - 1, barY + barHeight, 0xFFB0B0B0);
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (super.mouseClicked(mouseX, mouseY, button))
            return true;

        int leftPos = (width - WIDTH) / 2;
        int listTop = filterField.getY() + filterField.getHeight() + 10;
        int listHeight = getListHeight();
        int listX = leftPos + 10;
        int listWidth = WIDTH - 20;

        if (mouseY >= listTop && mouseY <= listTop + listHeight &&
                mouseX >= listX && mouseX <= listX + listWidth) {
            int index = (int) ((mouseY - listTop + scroll) / 18);
            if (index >= 0 && index < filteredPlayers.size()) {
                UUID playerUUID = filteredPlayers.get(index).uuid();
                // Open admin panel for this player
                NetworkHandler.sendToServer(new RequestAdminPanelPacket(playerUUID));
                onClose();
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        int leftPos = (width - WIDTH) / 2;
        int listTop = filterField.getY() + filterField.getHeight() + 10;
        int listHeight = getListHeight();
        int listX = leftPos + 10;
        int listWidth = WIDTH - 20;

        if (mouseY >= listTop && mouseY <= listTop + listHeight &&
                mouseX >= listX && mouseX <= listX + listWidth) {
            int contentHeight = filteredPlayers.size() * 18;
            int maxScroll = Math.max(0, contentHeight - listHeight);
            scroll = (int) Math.max(0, Math.min(maxScroll, scroll - delta * 10));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, delta);
    }

    @Override
    public void onClose() {
        Minecraft.getInstance().setScreen(parent);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
