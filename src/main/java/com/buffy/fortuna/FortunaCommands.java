package com.buffy.fortuna;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.server.level.ServerPlayer;

public final class FortunaCommands {

    private FortunaCommands() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("fortuna")
                .executes(ctx -> openHub(ctx.getSource()))
                .then(Commands.literal("balance")
                        .executes(ctx -> balance(ctx.getSource(), null))
                        .then(Commands.argument("player", EntityArgument.player())
                                .executes(ctx -> balance(ctx.getSource(), EntityArgument.getPlayer(ctx, "player")))))
                .then(Commands.literal("pay")
                        .then(Commands.argument("player", EntityArgument.player())
                                .then(Commands.argument("amount", DoubleArgumentType.doubleArg(0.01))
                                        .executes(FortunaCommands::pay))))
                .then(Commands.literal("give")
                        .requires(src -> src.hasPermission(2))
                        .then(Commands.argument("player", EntityArgument.player())
                                .then(Commands.argument("amount", DoubleArgumentType.doubleArg(0.01))
                                        .executes(ctx -> adminBalance(ctx, true)))))
                .then(Commands.literal("take")
                        .requires(src -> src.hasPermission(2))
                        .then(Commands.argument("player", EntityArgument.player())
                                .then(Commands.argument("amount", DoubleArgumentType.doubleArg(0.01))
                                        .executes(ctx -> adminBalance(ctx, false)))))
                .then(Commands.literal("reload")
                        .requires(src -> src.hasPermission(2))
                        .executes(ctx -> reload(ctx.getSource())))
                .then(Commands.literal("help")
                        .executes(ctx -> help(ctx.getSource())))
        );
    }

    private static int openHub(CommandSourceStack src) throws CommandSyntaxException {
        ServerPlayer player = src.getPlayerOrException();
        FortunaMod.open(player, FortunaMenu.Mode.HUB, "");
        return 1;
    }

    private static int balance(CommandSourceStack src, ServerPlayer target) throws CommandSyntaxException {
        if (target == null) {
            target = src.getPlayerOrException();
        }
        src.sendSystemMessage(Util.text("&6Баланс &f" + target.getName().getString() + "&6: &e"
                + Economy.fmt(Economy.get(target))));
        return 1;
    }

    private static int pay(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        CommandSourceStack src = ctx.getSource();
        ServerPlayer from = src.getPlayerOrException();
        ServerPlayer to = EntityArgument.getPlayer(ctx, "player");
        double amount = DoubleArgumentType.getDouble(ctx, "amount");
        if (to.getUUID().equals(from.getUUID())) {
            src.sendSystemMessage(Util.text("&cНельзя перевести самому себе."));
            return 0;
        }
        if (!Economy.take(from, amount)) {
            src.sendSystemMessage(Util.text("&cНедостаточно средств."));
            return 0;
        }
        Economy.add(to, amount);
        src.sendSystemMessage(Util.text("&aПереведено &f" + to.getName().getString() + " &aсумму &6"
                + Economy.fmt(amount)));
        to.sendSystemMessage(Util.text("&aТы получил &6" + Economy.fmt(amount) + " &aот &f"
                + from.getName().getString()));
        return 1;
    }

    private static int adminBalance(CommandContext<CommandSourceStack> ctx, boolean give) throws CommandSyntaxException {
        CommandSourceStack src = ctx.getSource();
        ServerPlayer target = EntityArgument.getPlayer(ctx, "player");
        double amount = DoubleArgumentType.getDouble(ctx, "amount");
        if (give) {
            Economy.add(target, amount);
        } else if (!Economy.take(target, amount)) {
            Economy.set(target, 0);
        }
        src.sendSystemMessage(Util.text((give ? "&aВыдано &f" : "&cСнято &f") + target.getName().getString()
                + " &7: &6" + Economy.fmt(amount)));
        return 1;
    }

    private static int reload(CommandSourceStack src) {
        FortunaData.reload();
        FortunaData data = FortunaData.get();
        src.sendSystemMessage(Util.text("&aFortuna перезагружена. Предметов: &f" + data.catalog.size()
                + "&a, кейсов: &f" + data.cases.size()));
        return 1;
    }

    private static int help(CommandSourceStack src) {
        src.sendSystemMessage(Util.text("&6&lFortuna &7— команды:"));
        src.sendSystemMessage(Util.text("&e/fortuna &7— открыть меню"));
        src.sendSystemMessage(Util.text("&e/fortuna balance [игрок] &7— баланс"));
        src.sendSystemMessage(Util.text("&e/fortuna pay <игрок> <сумма> &7— перевод"));
        src.sendSystemMessage(Util.text("&e/fortuna give|take <игрок> <сумма> &7— выдать/снять (админ)"));
        src.sendSystemMessage(Util.text("&e/fortuna reload &7— перезагрузить (админ)"));
        return 1;
    }
}
