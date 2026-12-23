package com.buffy.fortuna;

import java.util.List;

import javax.annotation.Nullable;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

public class FortunaSwordItem extends SwordItem {

    public FortunaSwordItem(Tier tier, int attackDamageModifier, float attackSpeedModifier, Properties properties) {
        super(tier, attackDamageModifier, attackSpeedModifier, properties);
    }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        boolean hit = super.hurtEnemy(stack, target, attacker);
        if (!hit || attacker.level().isClientSide()) {
            return hit;
        }
        Level level = attacker.level();
        float sweepDamage = 4.0F;
        if (attacker instanceof Player) {
            sweepDamage = (float) ((Player) attacker).getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE) * 0.5F;
        }
        AABB box = target.getBoundingBox().inflate(3.5);
        for (Entity e : level.getEntities(target, box)) {
            if (e == target || e == attacker || !(e instanceof LivingEntity)) {
                continue;
            }
            if (e instanceof Player) {
                continue;
            }
            LivingEntity living = (LivingEntity) e;
            living.invulnerableTime = 0;
            if (attacker instanceof Player) {
                living.hurt(attacker.damageSources().playerAttack((Player) attacker), sweepDamage);
            } else {
                living.hurt(attacker.damageSources().mobAttack(attacker), sweepDamage);
            }
        }
        if (level instanceof ServerLevel) {
            ((ServerLevel) level).sendParticles(ParticleTypes.SWEEP_ATTACK,
                    target.getX(), target.getY() + target.getBbHeight() * 0.5, target.getZ(),
                    1, 0.0, 0.0, 0.0, 0.0);
        }
        level.playSound(null, target.getX(), target.getY(), target.getZ(),
                SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 0.8F, 1.0F);
        if (attacker.getHealth() < attacker.getMaxHealth()) {
            attacker.heal(2.0F);
        }
        return true;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("§bВзмах: задевает врагов рядом (50% урона)"));
        tooltip.add(Component.literal("§bЛечит 1 сердце при ударе"));
        tooltip.add(Component.literal("§7Урон 9, прочность 2800"));
        super.appendHoverText(stack, level, tooltip, flag);
    }
}
