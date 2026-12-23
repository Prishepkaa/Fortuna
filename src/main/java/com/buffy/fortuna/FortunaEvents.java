package com.buffy.fortuna;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = FortunaMod.MODID)
public class FortunaEvents {

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        FortunaCommands.register(event.getDispatcher());
    }

    @SubscribeEvent
    public static void onServerStarted(ServerStartedEvent event) {
        FortunaData.get().syncItems();
    }

    @SubscribeEvent
    public static void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer)) {
            return;
        }
        ServerPlayer player = (ServerPlayer) event.getEntity();
        if (player.getPersistentData().getBoolean("fortuna_token_given")) {
            return;
        }
        player.getPersistentData().putBoolean("fortuna_token_given", true);
        player.getInventory().placeItemBackInInventory(new ItemStack(FortunaMod.FORTUNA_TOKEN.get()));
        Util.msg(player, "&aТебе выдан &6Жетон Фортуны&a! &7ПКМ — открыть меню Фортуны.");
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase == TickEvent.Phase.END) {
            FortunaAnimator.tick(event.getServer());
        }
    }

    @SubscribeEvent
    public static void onBlockBreak(BlockEvent.BreakEvent event) {
        if (event.isCanceled() || !(event.getPlayer() instanceof ServerPlayer)) {
            return;
        }
        ServerPlayer player = (ServerPlayer) event.getPlayer();
        if (player.isShiftKeyDown()) {
            return;
        }
        ItemStack stack = player.getMainHandItem();
        if (!(stack.getItem() instanceof FortunaPickaxeItem)) {
            return;
        }
        FortunaPickaxeItem pickaxe = (FortunaPickaxeItem) stack.getItem();
        int area = Math.max(1, pickaxe.getArea());
        int start = -(area / 2);
        int end = start + area - 1;
        ServerLevel level = player.serverLevel();
        BlockPos origin = event.getPos();
        Vec3 look = player.getViewVector(1.0F);
        double ax = Math.abs(look.x);
        double ay = Math.abs(look.y);
        double az = Math.abs(look.z);
        java.util.List<int[]> offsets = new java.util.ArrayList<int[]>();
        if (ay >= ax && ay >= az) {
            for (int dx = start; dx <= end; dx++) {
                for (int dz = start; dz <= end; dz++) {
                    if (dx != 0 || dz != 0) {
                        offsets.add(new int[]{dx, 0, dz});
                    }
                }
            }
        } else if (ax >= az) {
            for (int dy = start; dy <= end; dy++) {
                for (int dz = start; dz <= end; dz++) {
                    if (dy != 0 || dz != 0) {
                        offsets.add(new int[]{0, dy, dz});
                    }
                }
            }
        } else {
            for (int dx = start; dx <= end; dx++) {
                for (int dy = start; dy <= end; dy++) {
                    if (dx != 0 || dy != 0) {
                        offsets.add(new int[]{dx, dy, 0});
                    }
                }
            }
        }
        for (int[] o : offsets) {
            if (stack.isEmpty()) {
                break;
            }
            BlockPos pos = origin.offset(o[0], o[1], o[2]);
            BlockState state = level.getBlockState(pos);
            if (state.isAir() || state.hasBlockEntity()) {
                continue;
            }
            if (state.getDestroySpeed(level, pos) < 0.0F) {
                continue;
            }
            if (!stack.isCorrectToolForDrops(state)) {
                continue;
            }
            if (level.destroyBlock(pos, true, player) && !player.isCreative()) {
                stack.hurtAndBreak(1, player, pl -> pl.broadcastBreakEvent(InteractionHand.MAIN_HAND));
            }
        }
    }
}
