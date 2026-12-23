package com.buffy.fortuna;

import java.util.List;

import javax.annotation.Nullable;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

public class FortunaPickaxeItem extends PickaxeItem {

    private final int area;

    public FortunaPickaxeItem(Tier tier, int area, int attackDamageModifier, float attackSpeedModifier, Properties properties) {
        super(tier, attackDamageModifier, attackSpeedModifier, properties);
        this.area = area;
    }

    public int getArea() {
        return area;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("§bКопает: §f" + area + "×" + area));
        tooltip.add(Component.literal("§7Зажми Shift — копать 1 блок"));
        super.appendHoverText(stack, level, tooltip, flag);
    }
}
