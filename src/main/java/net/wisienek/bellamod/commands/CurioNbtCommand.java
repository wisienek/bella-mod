package net.wisienek.bellamod.commands;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

public class CurioNbtCommand {

	private static final String CURIO_MODIFIERS = "CurioAttributeModifiers";

	public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
		dispatcher.register(Commands.literal("curionbt")
				.requires(source -> source.hasPermission(2))
				.then(Commands.argument("slot", StringArgumentType.word())
						.suggests((ctx, builder) -> {
							for (String s : new String[] { "helm", "gorget", "pauldron", "bracer", "gloves",
									"cuirass", "tassets", "boots_extra", "belt", "ring", "amulet", "dagger", "backpack",
									"back" })
								builder.suggest(s);
							return builder.buildFuture();
						})
						.executes(
								ctx -> addModifier(ctx.getSource(), StringArgumentType.getString(ctx, "slot"), null, 0))
						.then(Commands.argument("attribute", StringArgumentType.word())
								.suggests((ctx, builder) -> {
									builder.suggest("generic.max_health");
									builder.suggest("generic.armor");
									builder.suggest("generic.attack_damage");
									builder.suggest("generic.luck");
									return builder.buildFuture();
								})
								.then(Commands.argument("amount", DoubleArgumentType.doubleArg())
										.executes(ctx -> addModifier(ctx.getSource(),
												StringArgumentType.getString(ctx, "slot"),
												StringArgumentType.getString(ctx, "attribute"),
												DoubleArgumentType.getDouble(ctx, "amount")))))));
	}

	private static int addModifier(CommandSourceStack source, String slot, String attribute, double amount) {
		if (!(source.getEntity() instanceof ServerPlayer player)) {
			source.sendFailure(Component.literal("Only players can use this command"));
			return 0;
		}
		ItemStack stack = player.getMainHandItem();
		if (stack.isEmpty()) {
			source.sendFailure(Component.literal("Hold an item in main hand"));
			return 0;
		}

		String attributeId = (attribute != null && !attribute.isEmpty())
				? attribute.replace(':', '.')
				: null;
		CompoundTag tag = stack.getOrCreateTag();
		ListTag list = tag.getList(CURIO_MODIFIERS, 10);
		CompoundTag entry = new CompoundTag();
		entry.putString("Slot", slot);
		if (attributeId != null && !attributeId.isEmpty()) {
			entry.putString("AttributeName", attributeId);
			entry.putString("Name", "curios." + slot + "." + attributeId.replace(".", "_"));
			entry.putDouble("Amount", amount);
			entry.putInt("Operation", 0);
		} else {
			entry.putString("AttributeName", "generic.luck");
			entry.putString("Name", "curios." + slot + ".slot_marker");
			entry.putDouble("Amount", 0);
			entry.putInt("Operation", 0);
		}
		list.add(entry);
		tag.put(CURIO_MODIFIERS, list);

		source.sendSuccess(
				() -> Component.literal("Added CurioAttributeModifiers for slot '" + slot + "' to held item"), true);
		return 1;
	}
}
