package net.wisienek.bellamod.commands;

import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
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
                                .sendFailure(Component.translatable("bellamod.admin.no_permission"));
                        return 0;
                    }

                    // Reset own character
                    UUID playerUUID = admin.getUUID();
                    PlayerCharacterData newData = new PlayerCharacterData(playerUUID);

                    CharacterDataManager.getInstance().setData(playerUUID, newData);
                    CharacterDataManager.getInstance().saveData(playerUUID);

                    NetworkHandler.sendToClient(admin, new SyncCharacterDataPacket(newData));

                    context.getSource()
                            .sendSuccess(() -> Component.translatable("bellamod.character.creation.reset_success"),
                                    true);
                    return 1;
                })
                .then(Commands.argument("player", EntityArgument.player())
                        .executes(context -> {
                            ServerPlayer admin = context.getSource().getPlayerOrException();
                            ServerPlayer target = EntityArgument.getPlayer(context, "player");

                            if (!PermissionHandler.canEditAllProfiles(admin)) {
                                context.getSource()
                                        .sendFailure(Component.translatable("bellamod.admin.no_permission"));
                                return 0;
                            }

                            UUID targetUUID = target.getUUID();
                            PlayerCharacterData newData = new PlayerCharacterData(targetUUID);

                            CharacterDataManager.getInstance().setData(targetUUID, newData);
                            CharacterDataManager.getInstance().saveData(targetUUID);

                            NetworkHandler.sendToClient(target, new SyncCharacterDataPacket(newData));

                            context.getSource()
                                    .sendSuccess(() -> Component.translatable(
                                            "bellamod.character.creation.reset_player_success",
                                            target.getName().getString()), true);
                            admin.sendSystemMessage(Component.translatable(
                                    "bellamod.character.creation.reset_player_success",
                                    target.getName().getString()));
                            return 1;
                        })));
    }
}
