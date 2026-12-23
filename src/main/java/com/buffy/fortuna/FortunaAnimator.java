package com.buffy.fortuna;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;

public final class FortunaAnimator {

    private enum Type {
        UPGRADE, CASE
    }

    private static class Task {
        UUID playerId;
        Type type;
        int total;
        int tick;
        ItemStack reward;
        double chance;
        String caseName;
        String rewardName;
    }

    private static final List<Task> TASKS = new ArrayList<Task>();

    private static class Pending {
        UUID playerId;
        int ticks;
        Consumer<ServerPlayer> action;
    }

    private static final List<Pending> PENDING = new ArrayList<Pending>();

    private FortunaAnimator() {
    }

    public static void schedule(ServerPlayer player, int ticks, Consumer<ServerPlayer> action) {
        Pending p = new Pending();
        p.playerId = player.getUUID();
        p.ticks = Math.max(1, ticks);
        p.action = action;
        PENDING.add(p);
    }

    public static void startUpgrade(ServerPlayer player, ItemStack reward, double chance) {
        Task t = new Task();
        t.playerId = player.getUUID();
        t.type = Type.UPGRADE;
        t.total = Math.max(20, FortunaData.get().animationTicks);
        t.reward = reward.copy();
        t.chance = chance;
        t.rewardName = Util.displayName(reward);
        TASKS.add(t);
    }

    public static void startCase(ServerPlayer player, ItemStack reward, String caseName) {
        Task t = new Task();
        t.playerId = player.getUUID();
        t.type = Type.CASE;
        t.total = Math.max(20, FortunaData.get().animationTicks);
        t.reward = reward.copy();
        t.caseName = caseName;
        t.rewardName = Util.displayName(reward);
        TASKS.add(t);
    }

    public static void tick(MinecraftServer server) {
        if (!PENDING.isEmpty()) {
            Iterator<Pending> pit = PENDING.iterator();
            while (pit.hasNext()) {
                Pending pd = pit.next();
                if (--pd.ticks > 0) {
                    continue;
                }
                pit.remove();
                ServerPlayer p = server.getPlayerList().getPlayer(pd.playerId);
                if (p != null && pd.action != null) {
                    pd.action.accept(p);
                }
            }
        }
        if (TASKS.isEmpty()) {
            return;
        }
        Iterator<Task> it = TASKS.iterator();
        while (it.hasNext()) {
            Task t = it.next();
            ServerPlayer p = server.getPlayerList().getPlayer(t.playerId);
            if (p == null) {
                it.remove();
                continue;
            }
            if (t.tick >= t.total) {
                it.remove();
                finish(p, t);
                continue;
            }
            t.tick++;
            String spinner = "|/-\\";
            char sp = spinner.charAt((t.tick / 2) % spinner.length());
            if (t.type == Type.UPGRADE) {
                p.displayClientMessage(Util.text("&6Улучшение... &e" + sp + " &7(шанс "
                        + String.format(Locale.ROOT, "%.1f", t.chance) + "%)"), true);
            } else {
                p.displayClientMessage(Util.text("&6Открытие кейса &f" + t.caseName + " &e" + sp), true);
            }
            if (t.tick % 5 == 0) {
                p.playNotifySound(SoundEvents.STONE_BUTTON_CLICK_ON, SoundSource.PLAYERS, 0.4f, 1.4f);
            }
        }
    }

    private static void finish(ServerPlayer p, Task t) {
        p.displayClientMessage(Component.literal(""), true);
        if (t.type == Type.UPGRADE) {
            boolean success = p.getRandom().nextDouble() * 100.0 < t.chance;
            if (success) {
                Util.give(p, t.reward);
                Rarity r = FortunaData.get().getRarity(FortunaData.get().getUnitValue(t.reward));
                Util.msg(p, "&aУлучшение удалось! Получено: " + r.getColor() + t.rewardName);
                p.playNotifySound(SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 1.0f, 1.2f);
            } else {
                Util.msg(p, "&cУлучшение не удалось. Предмет потерян.");
                p.playNotifySound(SoundEvents.ANVIL_USE, SoundSource.PLAYERS, 1.0f, 0.8f);
            }
        } else {
            Util.give(p, t.reward);
            Rarity r = FortunaData.get().getRarity(FortunaData.get().getUnitValue(t.reward));
            Util.msg(p, "&aИз кейса &f" + t.caseName + " &aвыпало: " + r.getColor() + t.rewardName);
            p.playNotifySound(SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 1.0f, 1.2f);
        }
    }
}
