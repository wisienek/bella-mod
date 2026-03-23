package net.wisienek.bellamod.commands;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.LongArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.wisienek.bellamod.entity.ModEntities;
import net.wisienek.bellamod.entity.TraderEntity;
import net.wisienek.bellamod.trader.OfferSlot;
import net.wisienek.bellamod.trader.TraderOffer;
import net.wisienek.bellamod.trader.TraderOfferManager;

import java.util.List;

public class TraderCommand {

        public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
                dispatcher.register(Commands.literal("trader")
                                .requires(src -> src.hasPermission(2))

                                .then(Commands.literal("spawn")
                                                .then(Commands.argument("id", StringArgumentType.word())
                                                                .executes(ctx -> {
                                                                        String id = StringArgumentType.getString(ctx,
                                                                                        "id");
                                                                        ServerPlayer player = ctx.getSource()
                                                                                        .getPlayerOrException();
                                                                        ServerLevel level = player.serverLevel();
                                                                        TraderEntity trader = ModEntities.TRADER.get()
                                                                                        .create(level);
                                                                        if (trader == null) {
                                                                                ctx.getSource().sendFailure(Component
                                                                                                .literal("Failed to create trader"));
                                                                                return 0;
                                                                        }
                                                                        trader.setTraderId(id);
                                                                        trader.setPos(player.getX(), player.getY(),
                                                                                        player.getZ());
                                                                        level.addFreshEntity(trader);
                                                                        ctx.getSource().sendSuccess(
                                                                                        () -> Component.literal(
                                                                                                        "Spawned trader '"
                                                                                                                        + id
                                                                                                                        + "'"),
                                                                                        true);
                                                                        return 1;
                                                                })))

                                .then(Commands.literal("addoffer")
                                                .then(Commands.argument("traderId", StringArgumentType.word())
                                                                .then(Commands.literal("money")
                                                                                .then(Commands.argument("currency",
                                                                                                StringArgumentType
                                                                                                                .word())
                                                                                                .then(Commands.argument(
                                                                                                                "amount",
                                                                                                                LongArgumentType.longArg(
                                                                                                                                1))
                                                                                                                .then(Commands.argument(
                                                                                                                                "outputItem",
                                                                                                                                StringArgumentType
                                                                                                                                                .string())
                                                                                                                                .then(Commands.argument(
                                                                                                                                                "outputCount",
                                                                                                                                                IntegerArgumentType
                                                                                                                                                                .integer(1))
                                                                                                                                                .executes(ctx -> {
                                                                                                                                                        String traderId = StringArgumentType
                                                                                                                                                                        .getString(ctx, "traderId");
                                                                                                                                                        String currency = StringArgumentType
                                                                                                                                                                        .getString(ctx, "currency");
                                                                                                                                                        long amount = LongArgumentType
                                                                                                                                                                        .getLong(ctx, "amount");
                                                                                                                                                        String outItem = StringArgumentType
                                                                                                                                                                        .getString(ctx, "outputItem");
                                                                                                                                                        int outCount = IntegerArgumentType
                                                                                                                                                                        .getInteger(ctx, "outputCount");

                                                                                                                                                        TraderOffer offer = new TraderOffer(
                                                                                                                                                                        List.of(OfferSlot
                                                                                                                                                                                        .money(currency, amount)),
                                                                                                                                                                        List.of(OfferSlot
                                                                                                                                                                                        .item(outItem, outCount)),
                                                                                                                                                                        true);
                                                                                                                                                        TraderOfferManager
                                                                                                                                                                        .getInstance()
                                                                                                                                                                        .addOffer(traderId,
                                                                                                                                                                                        offer);
                                                                                                                                                        ctx.getSource().sendSuccess(
                                                                                                                                                                        () -> Component.literal(
                                                                                                                                                                                        "Added money offer to trader '"
                                                                                                                                                                                                        + traderId
                                                                                                                                                                                                        + "'"),
                                                                                                                                                                        true);
                                                                                                                                                        return 1;
                                                                                                                                                }))))))

                                                                .then(Commands.literal("barter")
                                                                                .then(Commands.argument("inputItem",
                                                                                                StringArgumentType
                                                                                                                .string())
                                                                                                .then(Commands.argument(
                                                                                                                "inputCount",
                                                                                                                IntegerArgumentType
                                                                                                                                .integer(1))
                                                                                                                .then(Commands.argument(
                                                                                                                                "outputItem",
                                                                                                                                StringArgumentType
                                                                                                                                                .string())
                                                                                                                                .then(Commands.argument(
                                                                                                                                                "outputCount",
                                                                                                                                                IntegerArgumentType
                                                                                                                                                                .integer(1))
                                                                                                                                                .executes(ctx -> {
                                                                                                                                                        String traderId = StringArgumentType
                                                                                                                                                                        .getString(ctx, "traderId");
                                                                                                                                                        String inItem = StringArgumentType
                                                                                                                                                                        .getString(ctx, "inputItem");
                                                                                                                                                        int inCount = IntegerArgumentType
                                                                                                                                                                        .getInteger(ctx, "inputCount");
                                                                                                                                                        String outItem = StringArgumentType
                                                                                                                                                                        .getString(ctx, "outputItem");
                                                                                                                                                        int outCount = IntegerArgumentType
                                                                                                                                                                        .getInteger(ctx, "outputCount");

                                                                                                                                                        TraderOffer offer = new TraderOffer(
                                                                                                                                                                        List.of(OfferSlot
                                                                                                                                                                                        .item(inItem, inCount)),
                                                                                                                                                                        List.of(OfferSlot
                                                                                                                                                                                        .item(outItem, outCount)),
                                                                                                                                                                        true);
                                                                                                                                                        TraderOfferManager
                                                                                                                                                                        .getInstance()
                                                                                                                                                                        .addOffer(traderId,
                                                                                                                                                                                        offer);
                                                                                                                                                        ctx.getSource().sendSuccess(
                                                                                                                                                                        () -> Component.literal(
                                                                                                                                                                                        "Added barter offer to trader '"
                                                                                                                                                                                                        + traderId
                                                                                                                                                                                                        + "'"),
                                                                                                                                                                        true);
                                                                                                                                                        return 1;
                                                                                                                                                }))))))))

                                .then(Commands.literal("listoffers")
                                                .then(Commands.argument("traderId", StringArgumentType.word())
                                                                .executes(ctx -> {
                                                                        String traderId = StringArgumentType
                                                                                        .getString(ctx, "traderId");
                                                                        var offers = TraderOfferManager.getInstance()
                                                                                        .getOffers(traderId);
                                                                        if (offers.isEmpty()) {
                                                                                ctx.getSource().sendSuccess(
                                                                                                () -> Component.literal(
                                                                                                                "No offers for trader '"
                                                                                                                                + traderId
                                                                                                                                + "'"),
                                                                                                false);
                                                                        } else {
                                                                                ctx.getSource().sendSuccess(
                                                                                                () -> Component.literal(
                                                                                                                "Offers for '" + traderId
                                                                                                                                + "' ("
                                                                                                                                + offers.size()
                                                                                                                                + "):"),
                                                                                                false);
                                                                                for (int i = 0; i < offers
                                                                                                .size(); i++) {
                                                                                        var o = offers.get(i);
                                                                                        String status = o.isEnabled()
                                                                                                        ? ""
                                                                                                        : " [DISABLED]";
                                                                                        String inputs = o
                                                                                                        .getInputSlots()
                                                                                                        .stream()
                                                                                                        .map(s -> s.getType() == OfferSlot.Type.MONEY
                                                                                                                        ? s.getAmount() + " "
                                                                                                                                        + s.getCurrencyType()
                                                                                                                        : s.getItemCount()
                                                                                                                                        + "x "
                                                                                                                                        + s.getItemId())
                                                                                                        .reduce((a, b) -> a
                                                                                                                        + " + "
                                                                                                                        + b)
                                                                                                        .orElse("free");
                                                                                        String outputs = o
                                                                                                        .getOutputSlots()
                                                                                                        .stream()
                                                                                                        .map(s -> s.getType() == OfferSlot.Type.MONEY
                                                                                                                        ? s.getAmount() + " "
                                                                                                                                        + s.getCurrencyType()
                                                                                                                        : s.getItemCount()
                                                                                                                                        + "x "
                                                                                                                                        + s.getItemId())
                                                                                                        .reduce((a, b) -> a
                                                                                                                        + " + "
                                                                                                                        + b)
                                                                                                        .orElse("nothing");
                                                                                        final int idx = i;
                                                                                        ctx.getSource().sendSuccess(
                                                                                                        () -> Component.literal(
                                                                                                                        "  [" + idx + "] "
                                                                                                                                        + inputs
                                                                                                                                        + " → "
                                                                                                                                        + outputs
                                                                                                                                        + status),
                                                                                                        false);
                                                                                }
                                                                        }
                                                                        return offers.size();
                                                                })))

                                .then(Commands.literal("clearoffers")
                                                .then(Commands.argument("traderId", StringArgumentType.word())
                                                                .executes(ctx -> {
                                                                        String traderId = StringArgumentType
                                                                                        .getString(ctx, "traderId");
                                                                        TraderOfferManager.getInstance()
                                                                                        .clearOffers(traderId);
                                                                        ctx.getSource().sendSuccess(
                                                                                        () -> Component.literal(
                                                                                                        "Cleared offers for trader '"
                                                                                                                        + traderId
                                                                                                                        + "'"),
                                                                                        true);
                                                                        return 1;
                                                                })))

                                .then(Commands.literal("reload")
                                                .executes(ctx -> {
                                                        TraderOfferManager.getInstance().reload();
                                                        ctx.getSource().sendSuccess(
                                                                        () -> Component.literal(
                                                                                        "Reloaded all trader offers"),
                                                                        true);
                                                        return 1;
                                                })));
        }
}
