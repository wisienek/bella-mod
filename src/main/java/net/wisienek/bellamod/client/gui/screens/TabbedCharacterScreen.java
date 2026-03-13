package net.wisienek.bellamod.client.gui.screens;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.wisienek.bellamod.client.ClientCharacterDataCache;
import net.wisienek.bellamod.client.gui.components.IconButton;
import net.wisienek.bellamod.client.gui.components.MultilineEditBox;
import net.wisienek.bellamod.client.gui.extensions.AdminStatsTabContent;
import net.wisienek.bellamod.client.gui.extensions.CuriosSubTabContent;
import net.wisienek.bellamod.client.gui.extensions.InventoryTopTab;
import net.wisienek.bellamod.client.gui.extensions.InventoryTopTabButton;
import net.wisienek.bellamod.client.gui.extensions.ProfileTabContent;
import net.wisienek.bellamod.client.gui.extensions.StatsTabContent;
import net.wisienek.bellamod.client.gui.screens.CharacterCreatorScreen;
import net.wisienek.bellamod.data.PlayerCharacterData;
import net.wisienek.bellamod.network.NetworkHandler;
import net.wisienek.bellamod.network.packets.RequestCharacterDataPacket;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import javax.annotation.Nonnull;

public class TabbedCharacterScreen extends Screen {

	public static final int PANEL_W = 320;
	public static final int PANEL_H = 250;

	protected int leftPos;
	protected int topPos;

	protected InventoryTopTab activeTab;

	private final List<InventoryTopTabButton> topTabButtons = new ArrayList<>();

	protected ProfileTabContent profile;
	protected CuriosSubTabContent curiosSubTab;
	protected StatsTabContent stats;
	protected AdminStatsTabContent adminStats;
	protected CharacterSubTab activeCharacterSubTab = CharacterSubTab.PROFILE;

	private List<Component> queuedTooltip;
	private int queuedTooltipX;
	private int queuedTooltipY;

	public TabbedCharacterScreen(@Nonnull InventoryTopTab initialTab) {
		super(Component.translatable("bellamod.character.title"));
		this.activeTab = initialTab;
	}

	protected boolean isViewingOtherPlayer() {
		return false;
	}

	@Override
	protected void init() {
		leftPos = (width - PANEL_W) / 2;
		topPos = (height - PANEL_H) / 2;

		clearWidgets();
		topTabButtons.clear();

		profile = null;
		curiosSubTab = null;
		stats = null;
		adminStats = null;

		if (!isViewingOtherPlayer()) {
			ClientCharacterDataCache.refreshCuriosFromLocalPlayer();

			Minecraft mc = Minecraft.getInstance();
			if (mc.player != null) {
				ClientCharacterDataCache.clearDataIfNot(mc.player.getUUID());
				PlayerCharacterData current = ClientCharacterDataCache.getData();
				if (current == null || !mc.player.getUUID().equals(current.getPlayerUUID())) {
					NetworkHandler.INSTANCE.sendToServer(new RequestCharacterDataPacket());
				}
			}

			if (CharacterCreatorScreen.shouldShowCreator()) {
				Minecraft.getInstance().setScreen(new CharacterCreatorScreen());
				return;
			}
		}

		initTopTabs();
		initContent();
	}

	private void initTopTabs() {
		int buttonGap = 3;
		int totalButtonWidth = (InventoryTopTabButton.SIZE * 3) + (buttonGap * 2);
		int x = leftPos + PANEL_W - totalButtonWidth - 4;
		int baseY = topPos - 24;

		boolean invSelected = activeTab == InventoryTopTab.INVENTORY;
		InventoryTopTabButton inv = new InventoryTopTabButton(x, baseY, InventoryTopTab.INVENTORY,
				Component.translatable("bellamod.character.tab.inventory"),
				() -> {
					Minecraft mc = Minecraft.getInstance();
					if (mc.player != null)
						mc.setScreen(new InventoryScreen(mc.player));
				}, new ItemStack(Items.CHEST));
		inv.setSelected(invSelected);
		inv.setHeight(InventoryTopTabButton.SIZE);
		inv.setShowBottomBorder(true);
		addRenderableWidget(inv);
		topTabButtons.add(inv);

		x += InventoryTopTabButton.SIZE + buttonGap;

		boolean profileSelected = activeTab == InventoryTopTab.PROFILE;
		InventoryTopTabButton profileBtn = new InventoryTopTabButton(x, baseY,
				InventoryTopTab.PROFILE, Component.translatable(
						"bellamod.character.tab.profile"),
				() -> switchTab(InventoryTopTab.PROFILE), new ItemStack(Items.BOOK));
		profileBtn.setSelected(profileSelected);
		profileBtn.setHeight(InventoryTopTabButton.SIZE);
		profileBtn.setShowBottomBorder(true);
		addRenderableWidget(profileBtn);
		topTabButtons.add(profileBtn);

		x += InventoryTopTabButton.SIZE + buttonGap;

		boolean statsSelected = activeTab == InventoryTopTab.STATS;
		InventoryTopTabButton statsBtn = new InventoryTopTabButton(x, baseY,
				InventoryTopTab.STATS,
				Component.translatable("bellamod.character.tab.stats"),
				() -> switchTab(InventoryTopTab.STATS), new ItemStack(Items.NETHER_STAR));
		statsBtn.setSelected(statsSelected);
		statsBtn.setHeight(InventoryTopTabButton.SIZE);
		statsBtn.setShowBottomBorder(true);
		addRenderableWidget(statsBtn);
		topTabButtons.add(statsBtn);

		if (activeTab == InventoryTopTab.PROFILE) {
			initCharacterSubTabs();
		}
	}

	private void initCharacterSubTabs() {
		int subtabY = topPos - 22;
		int subtabX = leftPos + 6;
		int subtabW = 76;
		int subtabH = 18;

		Button profileSubtabButton = Button.builder(Component.translatable("bellamod.character.subtab.profile"), b -> {
			if (activeCharacterSubTab != CharacterSubTab.PROFILE) {
				activeCharacterSubTab = CharacterSubTab.PROFILE;
				init();
			}
		}).bounds(subtabX, subtabY, subtabW, subtabH).build();
		profileSubtabButton.setFGColor(activeCharacterSubTab == CharacterSubTab.PROFILE ? 0xFFFFFF55 : 0xFFAAAAAA);
		addRenderableWidget(profileSubtabButton);

		Button curiosSubtabButton = Button.builder(Component.translatable("bellamod.character.subtab.curios"), b -> {
			if (activeCharacterSubTab != CharacterSubTab.CURIOS) {
				activeCharacterSubTab = CharacterSubTab.CURIOS;
				init();
			}
		}).bounds(subtabX + subtabW + 4, subtabY, subtabW, subtabH).build();
		curiosSubtabButton.setFGColor(activeCharacterSubTab == CharacterSubTab.CURIOS ? 0xFFFFFF55 : 0xFFAAAAAA);
		addRenderableWidget(curiosSubtabButton);
	}

	protected void initContent() {
		if (activeTab == InventoryTopTab.PROFILE) {
			if (activeCharacterSubTab == CharacterSubTab.PROFILE) {
				profile = new ProfileTabContent(this, leftPos, topPos, PANEL_W, PANEL_H);
				profile.init();
			} else {
				curiosSubTab = new CuriosSubTabContent(this, leftPos, topPos, PANEL_W, PANEL_H);
				curiosSubTab.init();
			}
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

		int contentAreaTop = topPos + 24;
		int contentAreaBottom = topPos + PANEL_H - 26;

		// Render IconButtons first (edit, save buttons) - these should always be
		// visible
		for (GuiEventListener widget : children()) {
			if (widget instanceof IconButton) {
				((IconButton) widget).render(g, mouseX, mouseY, partialTick);
			}
		}

		// Render buttons that are above the content area (like admin PU buttons) before
		// scissor
		for (GuiEventListener widget : children()) {
			if (widget instanceof AbstractWidget && !(widget instanceof InventoryTopTabButton)
					&& !(widget instanceof IconButton) && !(widget instanceof EditBox)
					&& !(widget instanceof MultilineEditBox)) {
				AbstractWidget aw = (AbstractWidget) widget;
				// Render buttons above content area outside scissor
				if (aw.getY() < contentAreaTop) {
					aw.render(g, mouseX, mouseY, partialTick);
				}
			}
		}

		// Don't render EditBoxes here - let ProfileTabContent handle them with proper
		// scissor
		// Only render non-EditBox widgets that need to be in the scissor area
		g.enableScissor(leftPos + 8, contentAreaTop, leftPos + PANEL_W - 8, contentAreaBottom);

		// Skip EditBox widgets - they're handled by ProfileTabContent with its own
		// scissor
		// Render widgets within content area
		for (GuiEventListener widget : children()) {
			if (widget instanceof AbstractWidget && !(widget instanceof InventoryTopTabButton)
					&& !(widget instanceof IconButton) && !(widget instanceof EditBox)
					&& !(widget instanceof MultilineEditBox)) {
				AbstractWidget aw = (AbstractWidget) widget;
				// Render widgets within content area
				if (aw.getY() >= contentAreaTop && aw.getY() < contentAreaBottom) {
					aw.render(g, mouseX, mouseY, partialTick);
				}
			}
		}

		g.disableScissor();

		for (InventoryTopTabButton button : topTabButtons) {
			button.render(g, mouseX, mouseY, partialTick);
		}

		if (activeTab == InventoryTopTab.PROFILE && profile != null) {
			profile.render(g, mouseX, mouseY, partialTick);
		} else if (activeTab == InventoryTopTab.PROFILE && curiosSubTab != null) {
			curiosSubTab.render(g, mouseX, mouseY, partialTick);
		} else if (activeTab == InventoryTopTab.STATS) {
			if (adminStats != null) {
				adminStats.render(g, mouseX, mouseY, partialTick);
			} else if (stats != null) {
				stats.render(g, mouseX, mouseY, partialTick);
			}
		}

		if (queuedTooltip != null && !queuedTooltip.isEmpty()) {
			g.renderTooltip(this.font, queuedTooltip, Optional.empty(), queuedTooltipX, queuedTooltipY);
		}

	}

	private void renderPanel(GuiGraphics g) {
		g.fill(leftPos, topPos, leftPos + PANEL_W, topPos + PANEL_H, 0xFF2B2B2B);
		g.fill(leftPos + 1, topPos + 1, leftPos + PANEL_W - 1, topPos + PANEL_H - 1, 0xFF3A3A3A);
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
		if (activeTab == InventoryTopTab.PROFILE && profile != null) {
			if (profile.mouseScrolled(mouseX, mouseY, delta))
				return true;
		}
		if (activeTab == InventoryTopTab.PROFILE && curiosSubTab != null) {
			if (curiosSubTab.mouseScrolled(mouseX, mouseY, delta))
				return true;
		}
		if (activeTab == InventoryTopTab.STATS) {
			if (adminStats != null && adminStats.mouseScrolled(mouseX, mouseY, delta))
				return true;
			if (stats != null && stats.mouseScrolled(mouseX, mouseY, delta))
				return true;
		}
		return super.mouseScrolled(mouseX, mouseY, delta);
	}

	@Override
	public boolean mouseClicked(double mouseX, double mouseY, int button) {
		if (activeTab == InventoryTopTab.PROFILE && profile != null) {
			if (profile.mouseClicked(mouseX, mouseY, button)) {
				return true;
			}
		}
		return super.mouseClicked(mouseX, mouseY, button);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	public PlayerCharacterData getData() {
		return ClientCharacterDataCache.getData();
	}

	protected enum CharacterSubTab {
		PROFILE, CURIOS
	}
}
