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
import net.minecraftforge.common.util.LazyOptional;
import net.wisienek.bellamod.client.ClientCharacterDataCache;
import net.wisienek.bellamod.client.gui.screens.TabbedCharacterScreen;
import org.joml.Quaternionf;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.type.capability.ICuriosItemHandler;
import top.theillusivec4.curios.api.type.inventory.ICurioStacksHandler;
import top.theillusivec4.curios.api.type.inventory.IDynamicStackHandler;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class CuriosSubTabContent {

	private static final Map<String, ResourceLocation> SLOT_ICONS = Map.ofEntries(
			Map.entry("helm", new ResourceLocation("curios", "textures/slot/empty_head_slot.png")),
			Map.entry("gorget", new ResourceLocation("curios", "textures/slot/empty_necklace_slot.png")),
			Map.entry("pauldron", new ResourceLocation("curios", "textures/slot/empty_body_slot.png")),
			Map.entry("bracer", new ResourceLocation("curios", "textures/slot/empty_bracelet_slot.png")),
			Map.entry("gloves", new ResourceLocation("curios", "textures/slot/empty_hands_slot.png")),
			Map.entry("cuirass", new ResourceLocation("curios", "textures/slot/empty_body_slot.png")),
			Map.entry("tassets", new ResourceLocation("curios", "textures/slot/empty_curio_slot.png")),
			Map.entry("boots_extra", new ResourceLocation("curios", "textures/slot/empty_curio_slot.png")),
			Map.entry("belt", new ResourceLocation("curios", "textures/slot/empty_belt_slot.png")),
			Map.entry("ring", new ResourceLocation("curios", "textures/slot/empty_ring_slot.png")),
			Map.entry("amulet", new ResourceLocation("curios", "textures/slot/empty_charm_slot.png")),
			Map.entry("dagger", new ResourceLocation("curios", "textures/slot/empty_hands_slot.png")),
			Map.entry("backpack", new ResourceLocation("curios", "textures/slot/empty_back_slot.png")));

	private final TabbedCharacterScreen screen;
	private final int leftPos;
	private final int topPos;
	private final int width;
	private final int height;

	private int scroll;
	private int maxScroll;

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
	}

	public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
		int titleX = leftPos + 10;
		int titleY = topPos + 6;

		g.drawString(Minecraft.getInstance().font,
				Component.translatable("bellamod.character.subtab.curios"),
				titleX, titleY, 0xFFFFFF, false);

		CompoundTag curiosData = ClientCharacterDataCache.getCuriosData();
		Map<String, ItemStack[]> slotMap = buildSlotMap(curiosData);

		int centerX = leftPos + width / 2;
		int centerY = topPos + 130;

		renderCharacterModel(g, centerX, centerY, mouseX, mouseY);

		int slotSize = 18;
		int slotGap = 3;

		ItemStack[] helm = slotMap.getOrDefault("helm", new ItemStack[0]);
		ItemStack[] gorget = slotMap.getOrDefault("gorget", new ItemStack[0]);
		ItemStack[] pauldron = slotMap.getOrDefault("pauldron", new ItemStack[0]);
		ItemStack[] bracer = slotMap.getOrDefault("bracer", new ItemStack[0]);
		ItemStack[] gloves = slotMap.getOrDefault("gloves", new ItemStack[0]);
		ItemStack[] cuirass = slotMap.getOrDefault("cuirass", new ItemStack[0]);
		ItemStack[] tassets = slotMap.getOrDefault("tassets", new ItemStack[0]);
		ItemStack[] boots = slotMap.getOrDefault("boots_extra", new ItemStack[0]);
		ItemStack[] belt = slotMap.getOrDefault("belt", new ItemStack[0]);
		ItemStack[] ring = slotMap.getOrDefault("ring", new ItemStack[0]);
		ItemStack[] amulet = slotMap.getOrDefault("amulet", new ItemStack[0]);
		ItemStack[] dagger = slotMap.getOrDefault("dagger", new ItemStack[0]);
		ItemStack[] backpack = slotMap.getOrDefault("backpack", new ItemStack[0]);

		int leftBlockX = centerX - 120;
		int rightBlockX = centerX + 80;

		renderGroupSlotsGrid(g, mouseX, mouseY, leftBlockX, centerY - 86, "helm", helm, slotSize, slotGap);
		renderGroupSlotsGrid(g, mouseX, mouseY, rightBlockX, centerY - 86, "gorget", gorget, slotSize, slotGap);
		renderGroupSlotsGrid(g, mouseX, mouseY, leftBlockX, centerY - 36, "pauldron", pauldron, slotSize, slotGap);
		renderGroupSlotsGrid(g, mouseX, mouseY, rightBlockX, centerY - 36, "bracer", bracer, slotSize, slotGap);
		renderGroupSlotsGrid(g, mouseX, mouseY, leftBlockX, centerY + 16, "gloves", gloves, slotSize, slotGap);
		renderGroupSlotsGrid(g, mouseX, mouseY, rightBlockX, centerY + 16, "cuirass", cuirass, slotSize, slotGap);
		renderGroupSlotsGrid(g, mouseX, mouseY, leftBlockX, centerY + 68, "tassets", tassets, slotSize, slotGap);
		renderGroupSlotsGrid(g, mouseX, mouseY, rightBlockX, centerY + 68, "boots_extra", boots, slotSize, slotGap);

		int bottomRowY = topPos + height - 40;
		int totalBottomWidth = (slotSize * 5) + (slotGap * 4);
		int bottomStartX = centerX - totalBottomWidth / 2;

		renderGroupSlotsHorizontal(g, mouseX, mouseY, bottomStartX, bottomRowY, "belt", belt, slotSize, slotGap);
		renderGroupSlotsHorizontal(g, mouseX, mouseY, bottomStartX + (slotSize + slotGap), bottomRowY,
				"ring", ring, slotSize, slotGap);
		renderGroupSlotsHorizontal(g, mouseX, mouseY, bottomStartX + (slotSize + slotGap) * 2, bottomRowY,
				"amulet", amulet, slotSize, slotGap);
		renderGroupSlotsHorizontal(g, mouseX, mouseY, bottomStartX + (slotSize + slotGap) * 3, bottomRowY,
				"dagger", dagger, slotSize, slotGap);
		renderGroupSlotsHorizontal(g, mouseX, mouseY, bottomStartX + (slotSize + slotGap) * 4, bottomRowY,
				"backpack", backpack, slotSize, slotGap);
	}

	public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
		int x1 = leftPos + 8;
		int x2 = leftPos + width - 8;
		int y1 = topPos + 34;
		int y2 = topPos + height - 10;
		if (mouseX < x1 || mouseX >= x2 || mouseY < y1 || mouseY >= y2) {
			return false;
		}

		scroll -= (int) (delta * 12);
		scroll = clamp(scroll, 0, maxScroll);
		return true;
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

	private Map<String, ItemStack[]> buildSlotMap(CompoundTag curiosData) {
		Map<String, ItemStack[]> result = new HashMap<>();
		Map<String, Integer> sizes = defaultSlotSizes();
		for (Map.Entry<String, Integer> e : sizes.entrySet()) {
			int sz = Math.max(1, e.getValue());
			ItemStack[] arr = new ItemStack[sz];
			for (int i = 0; i < sz; i++) {
				arr[i] = ItemStack.EMPTY;
			}
			result.put(e.getKey(), arr);
		}

		ListTag groups = curiosData.getList("Groups", Tag.TAG_COMPOUND);
		if (groups.isEmpty() && !curiosData.getBoolean("Present")) {
			return buildLocalSnapshot();
		}

		for (Tag rawGroup : groups) {
			if (!(rawGroup instanceof CompoundTag group)) {
				continue;
			}
			String id = group.getString("Id");
			ListTag items = group.getList("Items", Tag.TAG_COMPOUND);
			ItemStack[] stacks = result.getOrDefault(id, new ItemStack[Math.max(1, items.size())]);
			if (stacks.length == 0) {
				stacks = new ItemStack[Math.max(1, items.size())];
				for (int i = 0; i < stacks.length; i++)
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
		return result;
	}

	private Map<String, Integer> defaultSlotSizes() {
		Map<String, Integer> sizes = new HashMap<>();
		sizes.put("helm", 4);
		sizes.put("gorget", 4);
		sizes.put("pauldron", 4);
		sizes.put("bracer", 4);
		sizes.put("gloves", 4);
		sizes.put("cuirass", 4);
		sizes.put("tassets", 4);
		sizes.put("boots_extra", 4);
		sizes.put("belt", 1);
		sizes.put("ring", 1);
		sizes.put("amulet", 1);
		sizes.put("dagger", 1);
		sizes.put("backpack", 1);
		return sizes;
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

	private void renderGroupSlotsGrid(GuiGraphics g, int mouseX, int mouseY, int startX, int startY,
			String groupId, ItemStack[] stacks, int size, int gap) {
		int cols = 2;
		int rows = 2;
		for (int i = 0; i < cols * rows; i++) {
			int col = i % cols;
			int row = i / cols;
			ItemStack stack = (i < stacks.length && stacks[i] != null) ? stacks[i] : ItemStack.EMPTY;
			int x = startX + col * (size + gap);
			int y = startY + row * (size + gap);
			renderSlot(g, mouseX, mouseY, x, y, size, stack, groupId, i);
		}
	}

	private void renderGroupSlotsHorizontal(GuiGraphics g, int mouseX, int mouseY, int startX, int startY,
			String groupId, ItemStack[] stacks, int size, int gap) {
		ItemStack stack = (stacks.length > 0 && stacks[0] != null) ? stacks[0] : ItemStack.EMPTY;
		renderSlot(g, mouseX, mouseY, startX, startY, size, stack, groupId, 0);
	}

	private void renderSlot(GuiGraphics g, int mouseX, int mouseY, int x, int y, int size,
			ItemStack stack, String groupId, int index) {
		g.fill(x, y, x + size, y + size, 0xFF202020);
		g.fill(x + 1, y + 1, x + size - 1, y + size - 1, 0xFF4A4A4A);

		if (!stack.isEmpty()) {
			g.renderItem(stack, x + 1, y + 1);
		} else {
			ResourceLocation icon = SLOT_ICONS.get(groupId);
			if (icon != null) {
				RenderSystem.enableBlend();
				RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 0.75F);
				g.blit(icon, x + 1, y + 1, 0, 0, 16, 16, 16, 16);
				RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
				RenderSystem.disableBlend();
			}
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
		Map<String, ItemStack[]> result = new HashMap<>();
		Map<String, Integer> sizes = defaultSlotSizes();
		for (Map.Entry<String, Integer> e : sizes.entrySet()) {
			int sz = Math.max(1, e.getValue());
			ItemStack[] arr = new ItemStack[sz];
			for (int i = 0; i < sz; i++) {
				arr[i] = ItemStack.EMPTY;
			}
			result.put(e.getKey(), arr);
		}

		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null) {
			return result;
		}

		LazyOptional<ICuriosItemHandler> lazy = CuriosApi.getCuriosInventory(mc.player);
		ICuriosItemHandler handler = lazy.resolve().orElse(null);
		if (handler == null) {
			return result;
		}

		for (Map.Entry<String, Integer> e : sizes.entrySet()) {
			String id = e.getKey();
			int expected = e.getValue();
			ItemStack[] stacks = result.get(id);

			Optional<ICurioStacksHandler> stacksOpt = handler.getStacksHandler(id);
			if (stacksOpt.isPresent()) {
				ICurioStacksHandler sh = stacksOpt.get();
				IDynamicStackHandler dyn = sh.getStacks();
				int available = Math.min(expected, dyn.getSlots());
				for (int i = 0; i < available; i++) {
					ItemStack s = dyn.getStackInSlot(i);
					stacks[i] = s == null ? ItemStack.EMPTY : s;
				}
			}
		}
		return result;
	}
}
