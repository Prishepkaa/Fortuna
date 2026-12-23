package com.buffy.fortuna;

import java.util.List;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

public final class Util {

    private Util() {
    }

    private static ChatFormatting formatFor(char c) {
        if (c >= '0' && c <= '9') {
            return ChatFormatting.values()[c - '0'];
        }
        if (c >= 'a' && c <= 'f') {
            return ChatFormatting.values()[10 + (c - 'a')];
        }
        switch (c) {
            case 'k':
                return ChatFormatting.OBFUSCATED;
            case 'l':
                return ChatFormatting.BOLD;
            case 'm':
                return ChatFormatting.STRIKETHROUGH;
            case 'n':
                return ChatFormatting.UNDERLINE;
            case 'o':
                return ChatFormatting.ITALIC;
            case 'r':
                return ChatFormatting.RESET;
            default:
                return null;
        }
    }

    private static MutableComponent styled(String s, ChatFormatting color, boolean bold, boolean italic,
            boolean underline, boolean strike, boolean obf) {
        MutableComponent c = Component.literal(s);
        if (color != null) {
            c.withStyle(color);
        }
        if (bold) {
            c.withStyle(ChatFormatting.BOLD);
        }
        if (italic) {
            c.withStyle(ChatFormatting.ITALIC);
        }
        if (underline) {
            c.withStyle(ChatFormatting.UNDERLINE);
        }
        if (strike) {
            c.withStyle(ChatFormatting.STRIKETHROUGH);
        }
        if (obf) {
            c.withStyle(ChatFormatting.OBFUSCATED);
        }
        return c;
    }

    public static Component text(String legacy) {
        MutableComponent root = Component.literal("");
        if (legacy == null) {
            return root;
        }
        StringBuilder buf = new StringBuilder();
        ChatFormatting color = null;
        boolean bold = false, italic = false, underline = false, strike = false, obf = false;
        for (int i = 0; i < legacy.length(); i++) {
            char ch = legacy.charAt(i);
            if (ch == '&' && i + 1 < legacy.length()) {
                char code = Character.toLowerCase(legacy.charAt(i + 1));
                ChatFormatting f = formatFor(code);
                if (f != null) {
                    if (buf.length() > 0) {
                        root.append(styled(buf.toString(), color, bold, italic, underline, strike, obf));
                        buf.setLength(0);
                    }
                    if (f == ChatFormatting.RESET) {
                        color = null;
                        bold = italic = underline = strike = obf = false;
                    } else if (f == ChatFormatting.BOLD) {
                        bold = true;
                    } else if (f == ChatFormatting.ITALIC) {
                        italic = true;
                    } else if (f == ChatFormatting.UNDERLINE) {
                        underline = true;
                    } else if (f == ChatFormatting.STRIKETHROUGH) {
                        strike = true;
                    } else if (f == ChatFormatting.OBFUSCATED) {
                        obf = true;
                    } else {
                        color = f;
                        bold = italic = underline = strike = obf = false;
                    }
                    i++;
                    continue;
                }
            }
            buf.append(ch);
        }
        if (buf.length() > 0) {
            root.append(styled(buf.toString(), color, bold, italic, underline, strike, obf));
        }
        return root;
    }

    public static ItemStack display(ItemStack base, String nameLegacy, List<String> loreLegacy) {
        ItemStack stack = base.copy();
        if (nameLegacy != null) {
            stack.setHoverName(text(nameLegacy));
        }
        if (loreLegacy != null) {
            ListTag lore = new ListTag();
            for (String line : loreLegacy) {
                lore.add(StringTag.valueOf(Component.Serializer.toJson(text(line))));
            }
            CompoundTag tag = stack.getOrCreateTag();
            CompoundTag display = tag.getCompound("display");
            display.put("Lore", lore);
            tag.put("display", display);
        }
        return stack;
    }

    public static String displayName(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return "";
        }
        return stack.getHoverName().getString();
    }

    public static String money(double value, String currency) {
        String s;
        if (Math.abs(value - Math.rint(value)) < 0.005) {
            s = String.format(Locale.ROOT, "%.0f", value);
        } else {
            s = String.format(Locale.ROOT, "%.2f", value);
        }
        return currency + s;
    }

    public static void give(Player player, ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return;
        }
        ItemStack copy = stack.copy();
        if (!player.getInventory().add(copy)) {
            player.drop(copy, false);
        }
    }

    public static void msg(Player player, String legacy) {
        player.sendSystemMessage(text(legacy));
    }
}
