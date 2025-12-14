package net.wisienek.bellamod.client.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.wisienek.bellamod.client.ClientCharacterDataCache;
import net.wisienek.bellamod.data.PlayerCharacterData;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import javax.annotation.Nonnull;

public class TabbedCharacterScreen extends Screen {

	public static final int PANEL_W = 248;
	public static final int PANEL_H = 198;

	private int leftPos;
	private int topPos;

	private InventoryTopTab activeTab;

	private final List<InventoryTopTabButton> topTabButtons = new ArrayList<>();

	private ProfileTabContent profile;
	private StatsTabContent stats;

	private List<Component> queuedTooltip;
	private int queuedTooltipX;
	private int queuedTooltipY;

	public TabbedCharacterScreen(@Nonnull InventoryTopTab initialTab) {
		super(Component.translatable("bellamod.character.title"));
		this.activeTab = initialTab;
	}

	@Override
	protected void init() {
		leftPos = (width - PANEL_W) / 2;
		topPos = (height - PANEL_H) / 2;

		clearWidgets();
		topTabButtons.clear();

		profile = null;
		stats = null;

		initTopTabs();
		initContent();
	}

	private void initTopTabs() {
		int buttonGap = 2;
		int totalButtonWidth = (InventoryTopTabButton.SIZE * 3) + (buttonGap * 2);
		int x = leftPos + PANEL_W - totalButtonWidth;
		int y = topPos - 22;

		InventoryTopTabButton inv = new InventoryTopTabButton(x, y, InventoryTopTab.INVENTORY,
				Component.translatable("bellamod.character.tab.inventory"),
				() -> {
					Minecraft mc = Minecraft.getInstance();
					if (mc.player != null)
						mc.setScreen(new InventoryScreen(mc.player));
				}, new ItemStack(Items.CHEST));
		inv.setSelected(activeTab == InventoryTopTab.INVENTORY);
		addRenderableWidget(inv);
		topTabButtons.add(inv);

		x += InventoryTopTabButton.SIZE + buttonGap;

		InventoryTopTabButton profileBtn = new InventoryTopTabButton(x, y,
				InventoryTopTab.PROFILE, Component.translatable(
						"bellamod.character.tab.profile"),
				() -> switchTab(InventoryTopTab.PROFILE), new ItemStack(Items.BOOK));
		profileBtn.setSelected(activeTab == InventoryTopTab.PROFILE);
		addRenderableWidget(profileBtn);
		topTabButtons.add(profileBtn);

		x += InventoryTopTabButton.SIZE + buttonGap;

		InventoryTopTabButton statsBtn = new InventoryTopTabButton(x, y,
				InventoryTopTab.STATS,
				Component.translatable("bellamod.character.tab.stats"),
				() -> switchTab(InventoryTopTab.STATS), new ItemStack(Items.NETHER_STAR));
		statsBtn.setSelected(activeTab == InventoryTopTab.STATS);
		addRenderableWidget(statsBtn);
		topTabButtons.add(statsBtn);
	}

	private void initContent() {
		if (activeTab == InventoryTopTab.PROFILE) {
			profile = new ProfileTabContent(this, leftPos, topPos, PANEL_W, PANEL_H);
			profile.init();
		} else if (activeTab == InventoryTopTab.STATS) {
			stats = new StatsTabContent(this, leftPos, topPos, PANEL_W, PANEL_H);
			stats.init();
		}
	}

	private void switchTab(InventoryTopTab tab) {
		if (this.activeTab == tab)
			return;
		this.activeTab = tab;
		this.init();
	}

	public <T extends AbstractWidget> T addPublicWidget(@Nonnull T widget) {
		return this.addRenderableWidget(widget);
	}

	public void removePublicWidget(GuiEventListener widget) {
		this.removeWidget(widget);
	}

	public void clearQueuedTooltip() {
		queuedTooltip = null;
	}

	public void queueTooltip(List<Component> lines, int mouseX, int mouseY) {
		queuedTooltip = lines;
		queuedTooltipX = mouseX;
		queuedTooltipY = mouseY;
	}

	@Override
	public void render(@Nonnull GuiGraphics g, int mouseX, int mouseY, float partialTick) {
		clearQueuedTooltip();

		renderBackground(g);
		renderPanel(g);

		super.render(g, mouseX, mouseY, partialTick);

		if (activeTab == InventoryTopTab.PROFILE && profile != null) {
			profile.render(g, mouseX, mouseY, partialTick);
		} else if (activeTab == InventoryTopTab.STATS && stats != null) {
			stats.render(g, mouseX, mouseY, partialTick);
		}

		if (queuedTooltip != null && !queuedTooltip.isEmpty()) {
			g.renderTooltip(this.font, queuedTooltip, Optional.empty(), queuedTooltipX, queuedTooltipY);
		}

	}

	private void renderPanel(GuiGraphics g) {
		g.fill(leftPos, topPos, leftPos + PANEL_W, topPos + PANEL_H, 0xFF2B2B2B);
		g.fill(leftPos + 1, topPos + 1, leftPos + PANEL_W - 1, topPos + PANEL_H - 1, 0xFF3A3A3A);

		g.drawString(font, title, leftPos + 8, topPos + 6, 0xFFFFFF, false);
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
		if (activeTab == InventoryTopTab.PROFILE && profile != null) {
			if (profile.mouseScrolled(mouseX, mouseY, delta))
				return true;
		}
		if (activeTab == InventoryTopTab.STATS && stats != null) {
			if (stats.mouseScrolled(mouseX, mouseY, delta))
				return true;
		}
		return super.mouseScrolled(mouseX, mouseY, delta);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	public PlayerCharacterData getData() {
		return ClientCharacterDataCache.getData();
	}
}
