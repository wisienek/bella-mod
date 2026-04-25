package net.wisienek.bellamod.commands;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.wisienek.bellamod.config.ServerConfig;
import net.wisienek.bellamod.data.CharacterDataManager;
import net.wisienek.bellamod.network.NetworkHandler;
import net.wisienek.bellamod.network.packets.OpenBaseAdminPanelPacket;
import net.wisienek.bellamod.network.packets.SyncCharacterDataPacket;
import net.wisienek.bellamod.util.CuriosSnapshotUtil;
import net.wisienek.bellamod.util.PermissionHandler;

public class AdminPanelCommand {
    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("adminpanel")
                .requires(source -> source.hasPermission(2) ||
                        (source.getEntity() instanceof ServerPlayer player &&
                                PermissionHandler.canOpenAdminPanel(player)))
                .executes(context -> {
                    ServerPlayer admin = context.getSource().getPlayerOrException();

                    if (!PermissionHandler.canOpenAdminPanel(admin)) {
                        context.getSource()
                                .sendFailure(Component.translatable("bellamod.admin.no_permission"));
                        return 0;
                    }

                    NetworkHandler.sendToClient(admin, new OpenBaseAdminPanelPacket());
                    context.getSource()
                            .sendSuccess(() -> Component.translatable("bellamod.admin.base_panel.opened"), true);
                    return 1;
                })
                .then(Commands.argument("player", EntityArgument.player())
                        .executes(context -> {
                            ServerPlayer admin = context.getSource().getPlayerOrException();
                            ServerPlayer target = EntityArgument.getPlayer(context, "player");

                            if (!PermissionHandler.canOpenAdminPanel(admin)) {
                                context.getSource()
                                        .sendFailure(Component.translatable("bellamod.admin.no_permission"));
                                return 0;
                            }

                            NetworkHandler.sendToClient(admin, new SyncCharacterDataPacket(
                                    CharacterDataManager.getInstance().getOrCreateData(target.getUUID()), true,
                                    CuriosSnapshotUtil.createSnapshot(target)));
                            context.getSource()
                                    .sendSuccess(() -> Component.translatable("bellamod.admin.panel.opened",
                                            target.getName().getString()), true);
                            return 1;
                        })));

        dispatcher.register(Commands.literal("setmaxpendingabilities")
                .requires(source -> source.hasPermission(2) ||
                        (source.getEntity() instanceof ServerPlayer p &&
                                PermissionHandler.canEditAllProfiles(p)))
                .then(Commands.argument("limit", IntegerArgumentType.integer(-1))
                        .executes(context -> {
                            ServerPlayer admin = context.getSource().getPlayerOrException();
                            if (!PermissionHandler.canEditAllProfiles(admin)) {
                                context.getSource()
                                        .sendFailure(Component.translatable("bellamod.admin.no_permission"));
                                return 0;
                            }
                            int limit = IntegerArgumentType.getInteger(context, "limit");
                            ServerConfig.MAX_PENDING_ABILITIES.set(limit);
                            ServerConfig.SPEC.save();
                            context.getSource().sendSuccess(
                                    () -> Component.translatable("bellamod.admin.config.max_pending_abilities.set", limit),
                                    true);
                            return 1;
                        })));
    }
}
