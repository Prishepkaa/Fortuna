package com.buffy.fortuna;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SwordItem;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.network.NetworkHooks;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

@Mod(FortunaMod.MODID)
public class FortunaMod {

    public static final String MODID = "fortuna";

    public static final DeferredRegister<MenuType<?>> MENUS =
            DeferredRegister.create(ForgeRegistries.MENU_TYPES, MODID);

    public static final RegistryObject<MenuType<FortunaMenu>> FORTUNA_MENU =
            MENUS.register("fortuna_menu", () -> IForgeMenuType.create(FortunaMenu::new));

    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, MODID);

    public static final RegistryObject<Item> FORTUNA_TOKEN =
            ITEMS.register("fortuna_token", () -> new FortunaTokenItem(
                    new Item.Properties().stacksTo(16).rarity(net.minecraft.world.item.Rarity.EPIC)));

    public static final FortunaToolTier MINT_TIER =
            new FortunaToolTier(900, 9.0F, 2.0F, 2, 14, Items.COPPER_INGOT);
    public static final FortunaToolTier EMERALD_TIER =
            new FortunaToolTier(1400, 11.0F, 3.0F, 3, 16, Items.EMERALD);
    public static final FortunaToolTier AMETHYST_TIER =
            new FortunaToolTier(1800, 13.0F, 3.0F, 3, 18, Items.AMETHYST_SHARD);
    public static final FortunaToolTier SOLAR_TIER =
            new FortunaToolTier(2300, 15.0F, 4.0F, 4, 20, Items.GOLD_INGOT);
    public static final FortunaToolTier FORTUNA_TIER =
            new FortunaToolTier(3200, 18.0F, 5.0F, 4, 24, Items.DIAMOND);
    public static final FortunaToolTier SWORD_TIER =
            new FortunaToolTier(2800, 9.0F, 5.0F, 4, 22, Items.DIAMOND);

    public static final RegistryObject<Item> MINT_PICKAXE =
            ITEMS.register("mint_pickaxe", () -> new FortunaPickaxeItem(MINT_TIER, 2, 1, -2.8F,
                    new Item.Properties().stacksTo(1).rarity(net.minecraft.world.item.Rarity.UNCOMMON)));

    public static final RegistryObject<Item> EMERALD_PICKAXE =
            ITEMS.register("emerald_pickaxe", () -> new FortunaPickaxeItem(EMERALD_TIER, 3, 1, -2.8F,
                    new Item.Properties().stacksTo(1).rarity(net.minecraft.world.item.Rarity.RARE)));

    public static final RegistryObject<Item> AMETHYST_PICKAXE =
            ITEMS.register("amethyst_pickaxe", () -> new FortunaPickaxeItem(AMETHYST_TIER, 4, 1, -2.8F,
                    new Item.Properties().stacksTo(1).rarity(net.minecraft.world.item.Rarity.RARE)));

    public static final RegistryObject<Item> SOLAR_PICKAXE =
            ITEMS.register("solar_pickaxe", () -> new FortunaPickaxeItem(SOLAR_TIER, 5, 1, -2.8F,
                    new Item.Properties().stacksTo(1).rarity(net.minecraft.world.item.Rarity.EPIC)));

    public static final RegistryObject<Item> FORTUNA_PICKAXE =
            ITEMS.register("fortuna_pickaxe", () -> new FortunaPickaxeItem(FORTUNA_TIER, 6, 1, -2.8F,
                    new Item.Properties().stacksTo(1).rarity(net.minecraft.world.item.Rarity.EPIC).fireResistant()));

    public static final RegistryObject<Item> FORTUNA_SWORD =
            ITEMS.register("fortuna_sword", () -> new FortunaSwordItem(SWORD_TIER, 3, -2.4F,
                    new Item.Properties().stacksTo(1).rarity(net.minecraft.world.item.Rarity.EPIC).fireResistant()));

    public FortunaMod() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        MENUS.register(modBus);
        ITEMS.register(modBus);
        modBus.addListener(FortunaMod::onBuildTabContents);
        FortunaData.get();
    }

    public static void onBuildTabContents(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
            event.accept(FORTUNA_TOKEN);
            event.accept(MINT_PICKAXE);
            event.accept(EMERALD_PICKAXE);
            event.accept(AMETHYST_PICKAXE);
            event.accept(SOLAR_PICKAXE);
            event.accept(FORTUNA_PICKAXE);
            event.accept(FORTUNA_SWORD);
        }
    }

    public static void open(final ServerPlayer player, final FortunaMenu.Mode mode, final String caseId) {
        NetworkHooks.openScreen(player, new SimpleMenuProvider(
                (id, inv, p) -> new FortunaMenu(id, inv, mode, caseId),
                Util.text("&6&lFORTUNA")),
                buf -> {
                    buf.writeInt(mode.ordinal());
                    buf.writeUtf(caseId == null ? "" : caseId, 128);
                });
    }
}
