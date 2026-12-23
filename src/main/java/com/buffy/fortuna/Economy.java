package com.buffy.fortuna;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;

public final class Economy {

    private static final String KEY = "fortuna_balance";

    private Economy() {
    }

    public static double get(Player player) {
        CompoundTag tag = player.getPersistentData();
        if (!tag.contains(KEY)) {
            double start = FortunaData.get().startBalance;
            tag.putDouble(KEY, start);
            return start;
        }
        return tag.getDouble(KEY);
    }

    public static void set(Player player, double value) {
        if (value < 0) {
            value = 0;
        }
        player.getPersistentData().putDouble(KEY, value);
    }

    public static void add(Player player, double value) {
        set(player, get(player) + value);
    }

    public static boolean has(Player player, double value) {
        return get(player) + 0.000001 >= value;
    }

    public static boolean take(Player player, double value) {
        if (!has(player, value)) {
            return false;
        }
        set(player, get(player) - value);
        return true;
    }

    public static String fmt(double value) {
        return Util.money(value, FortunaData.get().currency);
    }
}
