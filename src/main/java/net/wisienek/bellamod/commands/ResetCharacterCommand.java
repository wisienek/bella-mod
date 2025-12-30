package net.wisienek.bellamod.commands;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.PlayerList;
import net.wisienek.bellamod.data.CharacterDataManager;
import net.wisienek.bellamod.data.PlayerCharacterData;
import net.wisienek.bellamod.network.NetworkHandler;
import net.wisienek.bellamod.network.packets.SyncCharacterDataPacket;
import net.wisienek.bellamod.util.PermissionHandler;

import java.util.UUID;

public class ResetCharacterCommand {
        public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
                dispatcher.register(Commands.literal("resetcharacter")
                                .requires(source -> source.hasPermission(3) ||
                                                (source.getEntity() instanceof ServerPlayer player &&
                                                                PermissionHandler.canEditAllProfiles(player)))
                                .executes(context -> {
                                        ServerPlayer admin = context.getSource().getPlayerOrException();

                                        if (!PermissionHandler.canEditAllProfiles(admin)) {
                                                context.getSource()
                                                                .sendFailure(Component.translatable(
                                                                                "bellamod.admin.no_permission"));
                                                return 0;
                                        }

                                        UUID playerUUID = admin.getUUID();
                                        PlayerCharacterData newData = new PlayerCharacterData(playerUUID);

                                        CharacterDataManager.getInstance().setData(playerUUID, newData);
                                        CharacterDataManager.getInstance().saveData(playerUUID);

                                        NetworkHandler.sendToClient(admin, new SyncCharacterDataPacket(newData));

                                        context.getSource()
                                                        .sendSuccess(() -> Component.translatable(
                                                                        "bellamod.character.creation.reset_success"),
                                                                        true);
                                        return 1;
                                })
                                .then(Commands.argument("player", StringArgumentType.string())
                                                .executes(context -> {
                                                        ServerPlayer admin = context.getSource().getPlayerOrException();

                                                        if (!PermissionHandler.canEditAllProfiles(admin)) {
                                                                context.getSource()
                                                                                .sendFailure(Component.translatable(
                                                                                                "bellamod.admin.no_permission"));
                                                                return 0;
                                                        }

                                                        String playerArg = StringArgumentType.getString(context,
                                                                        "player");
                                                        ServerPlayer target = null;
                                                        UUID targetUUID = null;
                                                        String targetName = null;

                                                        PlayerList playerList = context.getSource().getServer()
                                                                        .getPlayerList();

                                                        try {
                                                                targetUUID = UUID.fromString(playerArg);
                                                                target = playerList.getPlayer(targetUUID);
                                                                if (target != null) {
                                                                        targetName = target.getName().getString();
                                                                } else {
                                                                        targetName = playerArg;
                                                                }
                                                        } catch (IllegalArgumentException e) {
                                                                target = playerList.getPlayerByName(playerArg);
                                                                if (target == null) {
                                                                        context.getSource()
                                                                                        .sendFailure(Component
                                                                                                        .translatable("bellamod.command.player_not_found",
                                                                                                                        playerArg));
                                                                        return 0;
                                                                }
                                                                targetUUID = target.getUUID();
                                                                targetName = target.getName().getString();
                                                        }

                                                        PlayerCharacterData newData = new PlayerCharacterData(
                                                                        targetUUID);

                                                        CharacterDataManager.getInstance().setData(targetUUID, newData);
                                                        CharacterDataManager.getInstance().saveData(targetUUID);

                                                        if (target != null) {
                                                                NetworkHandler.sendToClient(target,
                                                                                new SyncCharacterDataPacket(newData));
                                                        }

                                                        final String finalTargetName = targetName;
                                                        context.getSource()
                                                                        .sendSuccess(() -> Component.translatable(
                                                                                        "bellamod.character.creation.reset_player_success",
                                                                                        finalTargetName), true);
                                                        return 1;
                                                })));
        }
}
