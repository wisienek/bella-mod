package net.wisienek.bellamod.commands;

import com.mojang.brigadier.CommandDispatcher;
import net.bella.bridge.BridgeRegistry;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

public class BridgeTestCommand {

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("bridgetest")
                .executes(ctx -> {
                    if (!(ctx.getSource().getEntity() instanceof ServerPlayer player)) {
                        ctx.getSource().sendFailure(Component.literal("Run as a player"));
                        return 0;
                    }
                    if (!BridgeRegistry.isReady()) {
                        player.sendSystemMessage(Component.literal("§cBridge not ready. Is BellaAddon loaded and did it register the bridge?"));
                        return 0;
                    }
                    try {
                        var economy = BridgeRegistry.getEconomy();
                        double k = economy.getBalance(player.getUUID(), "koga");
                        double l = economy.getBalance(player.getUUID(), "loren");
                        double a = economy.getBalance(player.getUUID(), "auren");
                        player.sendSystemMessage(Component.literal("§aBridge OK. Your purse: §fKoga §e" + (long) k + "§f, Loren §7" + (long) l + "§f, Auren §6" + (long) a));
                        var perm = BridgeRegistry.getPermissions();
                        String group = perm.getPrimaryGroup(player.getUUID());
                        if (group != null && !group.isEmpty()) {
                            player.sendSystemMessage(Component.literal("§7Primary group: " + group));
                        }
                        return 1;
                    } catch (IllegalStateException e) {
                        player.sendSystemMessage(Component.literal("§cBridge error: " + e.getMessage()));
                        return 0;
                    }
                }));
    }
}
