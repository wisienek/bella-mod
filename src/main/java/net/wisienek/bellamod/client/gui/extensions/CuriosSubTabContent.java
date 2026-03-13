package net.wisienek.bellamod.client.gui.extensions;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.wisienek.bellamod.client.ClientCharacterDataCache;
import net.wisienek.bellamod.client.gui.screens.TabbedCharacterScreen;
import org.joml.Quaternionf;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class CuriosSubTabContent {

	private static final ResourceLocation GENERIC_SLOT_ICON = new ResourceLocation("curios",
			"textures/slot/empty_curio_slot.png");
	private static final Map<String, ResourceLocation> SLOT_ICONS = Map.ofEntries(
			Map.entry("helm", new ResourceLocation("curios", "textures/slot/empty_head_slot.png")),
			Map.entry("gorget", new ResourceLocation("curios", "textures/slot/empty_necklace_slot.png")),
			Map.entry("pauldron", new ResourceLocation("curios", "textures/slot/empty_body_slot.png")),
			Map.entry("bracer", new ResourceLocation("curios", "textures/slot/empty_bracelet_slot.png")),
			Map.entry("gloves", new ResourceLocation("curios", "textures/slot/empty_hands_slot.png")),
			Map.entry("cuirass", new ResourceLocation("curios", "textures/slot/empty_body_slot.png")),
			Map.entry("tassets", GENERIC_SLOT_ICON),
			Map.entry("boots_extra", GENERIC_SLOT_ICON),
			Map.entry("back", new ResourceLocation("curios", "textures/slot/empty_back_slot.png")),
			Map.entry("belt", new ResourceLocation("curios", "textures/slot/empty_belt_slot.png")),
			Map.entry("ring", new ResourceLocation("curios", "textures/slot/empty_ring_slot.png")),
			Map.entry("amulet", new ResourceLocation("curios", "textures/slot/empty_charm_slot.png")),
			Map.entry("dagger", new ResourceLocation("curios", "textures/slot/empty_hands_slot.png")),
			Map.entry("backpack", new ResourceLocation("curios", "textures/slot/empty_back_slot.png")));

	private static final int SLOT_SIZE = 18;
	private static final int SLOT_GAP = 3;
	private static final int ROW_HEIGHT = SLOT_SIZE + SLOT_GAP;
	private static final int[] GRID_CENTER_OFFSETS = new int[] { -100, 100 };
	private static final int BOTTOM_MAX = 5;
	private static final int BOTTOM_VISIBLE_ROWS = 2;

	private record SlotView(String id, ItemStack[] stacks) {
	}

	private record PlacedSlot(SlotView slot, CuriosLayout.Entry layout) {
	}

	private record PlacedWithY(PlacedSlot placed, int startY, int cols) {
	}

	private final TabbedCharacterScreen screen;
	private final int leftPos;
	private final int topPos;
	private final int width;
	private final int height;

	private int scroll;
	private int maxScroll;
	private int bottomScroll;
	private int bottomMaxScroll;

	public CuriosSubTabContent(TabbedCharacterScreen screen, int leftPos, int topPos, int width, int height) {
		this.screen = screen;
		this.leftPos = leftPos;
		this.topPos = topPos;
		this.width = width;
		this.height = height;
	}

	public void init() {
		scroll = 0;
		maxScroll = 0;
		bottomScroll = 0;
		bottomMaxScroll = 0;
	}

	public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
		int titleX = leftPos + 10;
		int titleY = topPos + 6;

		g.drawString(Minecraft.getInstance().font,
				Component.translatable("bellamod.character.subtab.curios"),
				titleX, titleY, 0xFFFFFF, false);

		Map<String, ItemStack[]> slotMap;
		if (isViewingSelf()) {
			slotMap = buildLocalSnapshot();
			if (slotMap.isEmpty()) {
				slotMap = buildSlotMap(ClientCharacterDataCache.getCuriosData());
			}
		} else {
			slotMap = buildSlotMap(ClientCharacterDataCache.getCuriosData());
		}

		int centerX = leftPos + width / 2;
		int centerY = topPos + 130;

		renderCharacterModel(g, centerX, centerY, mouseX, mouseY);

		List<PlacedSlot> leftSlots = new ArrayList<>();
		List<PlacedSlot> rightSlots = new ArrayList<>();
		List<PlacedSlot> bottomSlots = new ArrayList<>();
		List<SlotView> overflowSlots = new ArrayList<>();

		Map<String, CuriosLayout.Entry> layout = CuriosLayout.getLayout();
		Map<CuriosLayout.Zone, Map<Integer, String>> usedOrders = new HashMap<>();

		for (Map.Entry<String, ItemStack[]> entry : slotMap.entrySet()) {
			String id = entry.getKey();
			SlotView view = new SlotView(id, entry.getValue());
			CuriosLayout.Entry layoutEntry = layout.get(id);
			if (layoutEntry == null) {
				overflowSlots.add(view);
				continue;
			}
			CuriosLayout.Zone zone = layoutEntry.zone();
			int order = Math.max(0, layoutEntry.order());
			Map<Integer, String> orderMap = usedOrders.computeIfAbsent(zone, z -> new HashMap<>());
			if (zone != CuriosLayout.Zone.BOTTOM && orderMap.containsKey(order)) {
				overflowSlots.add(view);
				continue;
			}
			switch (zone) {
				case LEFT -> {
					if (orderMap.containsKey(order)) {
						overflowSlots.add(view);
					} else {
						orderMap.put(order, id);
						leftSlots.add(new PlacedSlot(view, layoutEntry));
					}
				}
				case RIGHT -> {
					if (orderMap.containsKey(order)) {
						overflowSlots.add(view);
					} else {
						orderMap.put(order, id);
						rightSlots.add(new PlacedSlot(view, layoutEntry));
					}
				}
				case BOTTOM -> bottomSlots.add(new PlacedSlot(view, layoutEntry));
				default -> overflowSlots.add(view);
			}
		}

		leftSlots.sort(Comparator.comparingInt(p -> p.layout.order()));
		rightSlots.sort(Comparator.comparingInt(p -> p.layout.order()));
		bottomSlots.sort((a, b) -> {
			int c = Integer.compare(a.layout.order(), b.layout.order());
			return c != 0 ? c : a.slot().id().compareTo(b.slot().id());
		});

		int leftCols = CuriosLayout.getLeftColumns();
		int rightCols = CuriosLayout.getRightColumns();

		int leftGridWidth = (SLOT_SIZE * leftCols) + (SLOT_GAP * (leftCols - 1));
		int rightGridWidth = (SLOT_SIZE * rightCols) + (SLOT_GAP * (rightCols - 1));

		int leftBlockCenterX = centerX + GRID_CENTER_OFFSETS[0];
		int rightBlockCenterX = centerX + GRID_CENTER_OFFSETS[1];
		int leftBlockX = leftBlockCenterX - leftGridWidth / 2;
		int rightBlockX = rightBlockCenterX - rightGridWidth / 2;

		int visibleTop = topPos + 34;
		int visibleBottom = topPos + height - 45;

		List<PlacedWithY> leftPositions = new ArrayList<>();
		List<PlacedWithY> rightPositions = new ArrayList<>();
		computePlacedWithOverflow(leftSlots, rightSlots, visibleTop, visibleBottom, leftCols, rightCols,
				leftPositions, rightPositions, overflowSlots);

		for (PlacedWithY pw : leftPositions) {
			renderGroupSlotsGrid(g, mouseX, mouseY, leftBlockX, pw.startY(), pw.cols(), pw.placed().slot().id(),
					pw.placed().slot().stacks());
		}
		for (PlacedWithY pw : rightPositions) {
			renderGroupSlotsGrid(g, mouseX, mouseY, rightBlockX, pw.startY(), pw.cols(), pw.placed().slot().id(),
					pw.placed().slot().stacks());
		}

		int slotsPerBottomRow = BOTTOM_MAX;
		int rowWidth = (SLOT_SIZE * slotsPerBottomRow) + (SLOT_GAP * (slotsPerBottomRow - 1));
		int bottomStartX = centerX - rowWidth / 2;
		int totalBottomRows = bottomSlots.isEmpty() ? 0
				: (bottomSlots.size() + slotsPerBottomRow - 1) / slotsPerBottomRow;
		bottomMaxScroll = Math.max(0, (totalBottomRows - BOTTOM_VISIBLE_ROWS) * ROW_HEIGHT);
		bottomScroll = clamp(bottomScroll, 0, bottomMaxScroll);

		int bottomAreaTopY = topPos + height - 40 - (BOTTOM_VISIBLE_ROWS - 1) * ROW_HEIGHT;
		int bottomAreaY1 = bottomAreaTopY - SLOT_GAP;
		int bottomAreaY2 = bottomAreaTopY + BOTTOM_VISIBLE_ROWS * ROW_HEIGHT;
		int bottomAreaX1 = bottomStartX;
		int bottomAreaX2 = bottomStartX + rowWidth;

		if (totalBottomRows > BOTTOM_VISIBLE_ROWS) {
			g.enableScissor(bottomAreaX1, bottomAreaY1, bottomAreaX2, bottomAreaY2);
		}
		for (int i = 0; i < bottomSlots.size(); i++) {
			PlacedSlot slot = bottomSlots.get(i);
			int row = i / slotsPerBottomRow;
			int col = i % slotsPerBottomRow;
			int x = bottomStartX + (SLOT_SIZE + SLOT_GAP) * col;
			int y = bottomAreaTopY + row * ROW_HEIGHT - bottomScroll;
			renderGroupSlotsHorizontal(g, mouseX, mouseY, x, y, slot.slot.id(), slot.slot.stacks());
		}
		if (totalBottomRows > BOTTOM_VISIBLE_ROWS) {
			g.disableScissor();
		}

		overflowSlots.sort(Comparator.comparing(SlotView::id));
		renderOverflow(g, overflowSlots, mouseX, mouseY);
	}

	public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
		boolean inContentArea = mouseX >= leftPos && mouseX < leftPos + width
				&& mouseY >= topPos && mouseY < topPos + height;
		if (!inContentArea) {
			return false;
		}

		int slotsPerBottomRow = BOTTOM_MAX;
		int rowWidth = (SLOT_SIZE * slotsPerBottomRow) + (SLOT_GAP * (slotsPerBottomRow - 1));
		int centerX = leftPos + width / 2;
		int bottomStartX = centerX - rowWidth / 2;
		int bottomAreaTopY = topPos + height - 40 - (BOTTOM_VISIBLE_ROWS - 1) * ROW_HEIGHT;
		int bottomAreaY1 = bottomAreaTopY - SLOT_GAP;
		int bottomAreaY2 = bottomAreaTopY + BOTTOM_VISIBLE_ROWS * ROW_HEIGHT;
		int bottomAreaX2 = bottomStartX + rowWidth;
		boolean inBottomArea = mouseX >= bottomStartX && mouseX < bottomAreaX2
				&& mouseY >= bottomAreaY1 && mouseY < bottomAreaY2;

		if (inBottomArea && bottomMaxScroll > 0) {
			bottomScroll -= (int) (delta * 12);
			bottomScroll = clamp(bottomScroll, 0, bottomMaxScroll);
			return true;
		}

		int panelWidth = SLOT_SIZE + 6;
		int overflowX1 = leftPos + width - panelWidth - 8;
		int overflowX2 = overflowX1 + panelWidth;
		int overflowY1 = topPos + 34;
		int overflowY2 = topPos + height - 10;
		boolean inOverflowArea = mouseX >= overflowX1 && mouseX < overflowX2
				&& mouseY >= overflowY1 && mouseY < overflowY2;

		if (inOverflowArea && maxScroll > 0) {
			scroll -= (int) (delta * 12);
			scroll = clamp(scroll, 0, maxScroll);
			return true;
		}

		return false;
	}

	private void computePlacedWithOverflow(List<PlacedSlot> leftSlots, List<PlacedSlot> rightSlots,
			int visibleTop, int visibleBottom, int leftCols, int rightCols,
			List<PlacedWithY> leftPositions, List<PlacedWithY> rightPositions, List<SlotView> overflowSlots) {
		int currentY = visibleTop;
		for (PlacedSlot p : leftSlots) {
			int rows = Math.max(1, (int) Math.ceil(p.slot().stacks().length / (double) leftCols));
			int blockHeight = rows * ROW_HEIGHT;
			if (currentY + blockHeight > visibleBottom) {
				overflowSlots.add(p.slot());
			} else {
				leftPositions.add(new PlacedWithY(p, currentY, leftCols));
				currentY += blockHeight;
			}
		}
		currentY = visibleTop;
		for (PlacedSlot p : rightSlots) {
			int rows = Math.max(1, (int) Math.ceil(p.slot().stacks().length / (double) rightCols));
			int blockHeight = rows * ROW_HEIGHT;
			if (currentY + blockHeight > visibleBottom) {
				overflowSlots.add(p.slot());
			} else {
				rightPositions.add(new PlacedWithY(p, currentY, rightCols));
				currentY += blockHeight;
			}
		}
	}

	private void renderScrollbar(GuiGraphics g, int x, int y1, int y2) {
		int h = y2 - y1;
		g.fill(x, y1, x + 2, y2, 0xFF2A2A2A);
		if (maxScroll <= 0) {
			return;
		}

		int thumbH = Math.max(12, (int) (h * (h / (double) (h + maxScroll))));
		int thumbY = y1 + (int) ((h - thumbH) * (scroll / (double) maxScroll));
		g.fill(x, thumbY, x + 2, thumbY + thumbH, 0xFFB0B0B0);
	}

	private static int clamp(int value, int min, int max) {
		return Math.max(min, Math.min(max, value));
	}

	private boolean isViewingSelf() {
		var data = screen.getData();
		Minecraft mc = Minecraft.getInstance();
		return mc.player != null && data != null && mc.player.getUUID().equals(data.getPlayerUUID());
	}

	private void renderOverflow(GuiGraphics g, List<SlotView> overflowSlots, int mouseX, int mouseY) {
		if (overflowSlots.isEmpty()) {
			scroll = 0;
			maxScroll = 0;
			return;
		}

		int panelWidth = SLOT_SIZE + 6;
		int x1 = leftPos + width - panelWidth - 8;
		int x2 = x1 + panelWidth;
		int y1 = topPos + 34;
		int y2 = topPos + height - 10;
		int rowHeight = SLOT_SIZE + SLOT_GAP;

		int totalHeight = overflowSlots.size() * rowHeight;
		int visibleHeight = y2 - y1;
		maxScroll = Math.max(0, totalHeight - visibleHeight);
		scroll = clamp(scroll, 0, maxScroll);

		g.enableScissor(x1, y1, x2, y2);
		for (int i = 0; i < overflowSlots.size(); i++) {
			int y = y1 + i * rowHeight - scroll;
			if (y + SLOT_SIZE < y1 || y > y2) {
				continue;
			}
			SlotView slot = overflowSlots.get(i);
			ItemStack stack = slot.stacks().length > 0 && slot.stacks()[0] != null ? slot.stacks()[0]
					: ItemStack.EMPTY;
			renderSlot(g, mouseX, mouseY, x1, y, SLOT_SIZE, stack, slot.id(), 0);
		}
		g.disableScissor();

		renderScrollbar(g, x2 + 2, y1, y2);
	}

	private int inferSize(ListTag items) {
		int maxIndex = -1;
		for (int i = 0; i < items.size(); i++) {
			CompoundTag entry = items.getCompound(i);
			maxIndex = Math.max(maxIndex, entry.getInt("Slot"));
		}
		return Math.max(items.size(), maxIndex + 1);
	}

	private Map<String, ItemStack[]> buildSlotMap(CompoundTag curiosData) {
		Map<String, ItemStack[]> result = new LinkedHashMap<>();

		ListTag groups = curiosData.getList("Groups", Tag.TAG_COMPOUND);
		boolean hasRemoteData = curiosData.getBoolean("Present") || !groups.isEmpty();
		if (hasRemoteData) {
			for (Tag rawGroup : groups) {
				if (!(rawGroup instanceof CompoundTag group)) {
					continue;
				}
				String id = group.getString("Id");
				ListTag items = group.getList("Items", Tag.TAG_COMPOUND);
				int size = Math.max(1, inferSize(items));
				ItemStack[] stacks = new ItemStack[size];
				for (int i = 0; i < size; i++) {
					stacks[i] = ItemStack.EMPTY;
				}
				for (int i = 0; i < items.size(); i++) {
					CompoundTag entry = items.getCompound(i);
					int slot = entry.getInt("Slot");
					CompoundTag stackTag = entry.getCompound("Stack");
					ItemStack stack = ItemStack.of(stackTag);
					if (slot >= 0 && slot < stacks.length) {
						stacks[slot] = stack;
					}
				}
				result.put(id, stacks);
			}
		}

		if (result.isEmpty()) {
			result.putAll(buildLocalSnapshot());
		}

		if (result.isEmpty()) {
			for (String id : CuriosLayout.getLayout().keySet()) {
				result.put(id, new ItemStack[] { ItemStack.EMPTY });
			}
		}

		return result;
	}

	private void renderCharacterModel(GuiGraphics g, int centerX, int centerY, int mouseX, int mouseY) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.level == null) {
			return;
		}

		var data = screen.getData();
		net.minecraft.world.entity.LivingEntity entity = null;
		if (data != null && mc.level != null) {
			java.util.UUID uuid = data.getPlayerUUID();
			if (uuid != null) {
				net.minecraft.world.entity.player.Player target = mc.level.getPlayerByUUID(uuid);
				if (target != null) {
					entity = target;
				}
			}
		}

		if (entity == null) {
			entity = mc.player;
		}

		if (entity != null) {
			int scale = 40;
			Quaternionf bodyRot = new Quaternionf().rotateZ((float) Math.PI);
			float mouseOffsetX = mouseX - centerX;
			float mouseOffsetY = mouseY - centerY;
			float yaw = (float) Math.atan(mouseOffsetX / 40.0) * 20.0F * ((float) Math.PI / 180.0F);
			float pitch = -(float) Math.atan(mouseOffsetY / 40.0) * 20.0F * ((float) Math.PI / 180.0F);
			Quaternionf headRot = new Quaternionf().rotateY(yaw).rotateX(pitch);
			InventoryScreen.renderEntityInInventory(g, centerX, centerY, scale, bodyRot, headRot, entity);
		}
	}

	private void renderGroupSlotsGrid(GuiGraphics g, int mouseX, int mouseY, int startX, int startY, int cols,
			String groupId, ItemStack[] stacks) {
		int slots = Math.max(1, stacks.length);
		cols = Math.max(1, Math.min(4, cols));
		int rows = Math.max(1, (int) Math.ceil(slots / (double) cols));
		for (int i = 0; i < rows * cols; i++) {
			int col = i % cols;
			int row = i / cols;
			ItemStack stack = (i < stacks.length && stacks[i] != null) ? stacks[i] : ItemStack.EMPTY;
			int x = startX + col * (SLOT_SIZE + SLOT_GAP);
			int y = startY + row * (SLOT_SIZE + SLOT_GAP);
			renderSlot(g, mouseX, mouseY, x, y, SLOT_SIZE, stack, groupId, i);
		}
	}

	private void renderGroupSlotsHorizontal(GuiGraphics g, int mouseX, int mouseY, int startX, int startY,
			String groupId, ItemStack[] stacks) {
		ItemStack stack = (stacks.length > 0 && stacks[0] != null) ? stacks[0] : ItemStack.EMPTY;
		renderSlot(g, mouseX, mouseY, startX, startY, SLOT_SIZE, stack, groupId, 0);
	}

	private void renderSlot(GuiGraphics g, int mouseX, int mouseY, int x, int y, int size,
			ItemStack stack, String groupId, int index) {
		g.fill(x, y, x + size, y + size, 0xFF202020);
		g.fill(x + 1, y + 1, x + size - 1, y + size - 1, 0xFF4A4A4A);

		if (!stack.isEmpty()) {
			g.renderItem(stack, x + 1, y + 1);
		} else {
			ResourceLocation icon = SLOT_ICONS.getOrDefault(groupId, GENERIC_SLOT_ICON);
			RenderSystem.enableBlend();
			RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 0.75F);
			g.blit(icon, x + 1, y + 1, 0, 0, 16, 16, 16, 16);
			RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
			RenderSystem.disableBlend();
		}

		if (mouseX >= x && mouseX < x + size && mouseY >= y && mouseY < y + size) {
			if (!stack.isEmpty()) {
				Minecraft mc = Minecraft.getInstance();
				TooltipFlag flag = mc.options.advancedItemTooltips ? TooltipFlag.Default.ADVANCED
						: TooltipFlag.Default.NORMAL;
				List<Component> tooltip = stack.getTooltipLines(mc.player, flag);
				screen.queueTooltip(tooltip, mouseX, mouseY);
			} else {
				screen.queueTooltip(
						List.of(Component.translatable("curios.identifier." + groupId)),
						mouseX, mouseY);
			}
		}
	}

	private Map<String, ItemStack[]> buildLocalSnapshot() {
		Map<String, ItemStack[]> result = new LinkedHashMap<>();
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null) {
			return result;
		}

		CuriosClientCompat.CuriosView view = CuriosClientCompat.readCurios(mc.player);
		if (!view.present) {
			return result;
		}

		for (CuriosClientCompat.CurioGroup group : view.groups) {
			List<ItemStack> stacks = group.stacks;
			int size = Math.max(1, stacks.size());
			ItemStack[] arr = new ItemStack[size];
			for (int i = 0; i < size; i++) {
				ItemStack stack = stacks.get(i);
				arr[i] = stack == null ? ItemStack.EMPTY : stack;
			}
			result.put(group.identifier, arr);
		}
		return result;
	}
}
