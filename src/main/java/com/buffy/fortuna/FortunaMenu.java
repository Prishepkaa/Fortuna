package com.buffy.fortuna;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public class FortunaMenu extends AbstractContainerMenu {

    public enum Mode {
        HUB, UPGRADER, SHOP, SELL, CASES, CONFIRM, PREVIEW, RECIPES
    }

    public static final int DISPLAY_SIZE = 54;
    public static final int TARGET_DISPLAY_SLOT = 4;
    public static final int INPUT_SLOT = 22;
    public static final int PREV_SLOT = 45;
    public static final int BUY_TAB = 46;
    public static final int BACK_SLOT = 49;
    public static final int SELL_TAB = 50;
    public static final int NEXT_SLOT = 53;
    public static final int SELL_BUTTON = 15;
    public static final int SELL_INFO = 13;
    public static final int CONFIRM_YES = 11;
    public static final int CONFIRM_INFO = 13;
    public static final int CONFIRM_NO = 15;
    public static final int[] TARGET_SLOTS = {
        10, 11, 12, 13, 14, 15, 16, 19, 20, 21, 23, 24, 25, 28, 29, 30, 31, 32, 33, 34
    };

    public static final int PANEL_W = 288;
    public static final int PANEL_H = 260;
    public static final int GRID_X = 63;
    public static final int GRID_Y = 76;
    public static final int INV_X = 63;
    public static final int INV_Y = 154;
    public static final int HOTBAR_Y = 210;
    public static final int HERO_INPUT_X = 46;
    public static final int HERO_INPUT_Y = 48;
    public static final int HERO_TARGET_X = 226;
    public static final int HERO_TARGET_Y = 48;
    public static final int SELL_INPUT_X = 136;
    public static final int SELL_INPUT_Y = 46;
    public static final int PICKER_GRID_X = 54;
    public static final int PICKER_GRID_Y = 96;
    public static final int RECIPE_GRID_X = 117;
    public static final int RECIPE_GRID_Y = 80;
    public static final int RECIPE_RESULT_X = 206;
    public static final int RECIPE_RESULT_Y = 98;
    public static final int RECIPE_RESULT_SLOT = 9;

    public static final int BTN_UPGRADE = 1;
    public static final int BTN_OPEN_SHOP = 10;
    public static final int BTN_OPEN_CASES = 11;
    public static final int BTN_OPEN_SELL = 12;
    public static final int BTN_PRESET_BASE = 100;
    public static final int BTN_CLICK = 1000;
    public static final int BTN_RCLICK = 2000;

    public static final int DATA_PAGE = 0;
    public static final int DATA_MAXPAGE = 1;
    public static final int DATA_PICKER = 2;
    public static final int DATA_CHANCE = 3;
    public static final int DATA_BAL_WHOLE = 4;
    public static final int DATA_BAL_FRAC = 5;
    public static final int DATA_UNIT_WHOLE = 6;
    public static final int DATA_UNIT_FRAC = 7;
    public static final int DATA_TOTAL_WHOLE = 8;
    public static final int DATA_TOTAL_FRAC = 9;
    public static final int DATA_SELECTED = 10;
    public static final int DATA_ITEMS = 11;
    public static final int DATA_SPINNING = 12;
    public static final int DATA_RESULT = 13;
    public static final int DATA_SPINTICKS = 14;
    public static final int DATA_COUNT = 15;

    private final Mode mode;
    private String caseId;
    private int page;
    private final boolean hasInputSlot;
    private ServerPlayer owner;
    private final SimpleContainer display = new SimpleContainer(DISPLAY_SIZE);
    private final SimpleContainer input = new SimpleContainer(1);
    private boolean suppressInputRefresh = false;

    private final ContainerData data = new SimpleContainerData(DATA_COUNT);
    private boolean pickerOpen = false;
    private String selectedTargetId = "";
    private int dataMaxPage = 0;
    private double dataChance = 0.0;
    private double dataUnit = 0.0;
    private double dataTotal = 0.0;
    private int dataItems = 0;
    private boolean spinning = false;
    private boolean spinWin = false;
    private int spinTicks = 0;
    private int result = 0;
    private ItemStack resultReward = ItemStack.EMPTY;
    private double spinChance = 0.0;

    private final Map<Integer, CatalogEntry> targetBySlot = new HashMap<Integer, CatalogEntry>();
    private List<CatalogEntry> shopList = new ArrayList<CatalogEntry>();
    private List<CaseDef> caseList = new ArrayList<CaseDef>();
    private List<RewardDef> previewList = new ArrayList<RewardDef>();

    public FortunaMenu(int windowId, Inventory playerInv, FriendlyByteBuf buf) {
        this(windowId, playerInv, Mode.values()[buf.readInt()], buf.readUtf(128));
    }

    public FortunaMenu(int windowId, Inventory playerInv, Mode mode, String caseId) {
        super(FortunaMod.FORTUNA_MENU.get(), windowId);
        this.mode = mode;
        this.caseId = caseId == null ? "" : caseId;
        this.hasInputSlot = (mode == Mode.UPGRADER || mode == Mode.SELL);
        if (playerInv.player instanceof ServerPlayer) {
            this.owner = (ServerPlayer) playerInv.player;
        }
        for (int idx = 0; idx < DISPLAY_SIZE; idx++) {
            int sx = -1000;
            int sy = -1000;
            if (hasInputSlot && idx == INPUT_SLOT) {
                sx = mode == Mode.SELL ? SELL_INPUT_X : HERO_INPUT_X;
                sy = mode == Mode.SELL ? SELL_INPUT_Y : HERO_INPUT_Y;
            } else if (mode == Mode.HUB) {
                if (idx == 10) {
                    sx = 32;
                    sy = 55;
                } else if (idx == 12) {
                    sx = 154;
                    sy = 55;
                } else if (idx == 14) {
                    sx = 32;
                    sy = 105;
                } else if (idx == 16) {
                    sx = 154;
                    sy = 105;
                }
            } else if (mode == Mode.UPGRADER) {
                if (idx == TARGET_DISPLAY_SLOT) {
                    sx = HERO_TARGET_X;
                    sy = HERO_TARGET_Y;
                } else {
                    for (int t = 0; t < TARGET_SLOTS.length; t++) {
                        if (TARGET_SLOTS[t] == idx) {
                            sx = PICKER_GRID_X + (t % 10) * 18;
                            sy = PICKER_GRID_Y + (t / 10) * 18;
                            break;
                        }
                    }
                }
            } else if (mode == Mode.CONFIRM) {
                if (idx == CONFIRM_INFO) {
                    sx = 136;
                    sy = 58;
                }
            } else if (mode == Mode.SHOP || mode == Mode.CASES || mode == Mode.PREVIEW) {
                if (idx >= 9 && idx <= 44) {
                    int n = idx - 9;
                    sx = GRID_X + (n % 9) * 18;
                    sy = GRID_Y + (n / 9) * 18;
                }
            } else if (mode == Mode.RECIPES) {
                if (idx >= 0 && idx <= 8) {
                    sx = RECIPE_GRID_X + (idx % 3) * 18;
                    sy = RECIPE_GRID_Y + (idx / 3) * 18;
                } else if (idx == RECIPE_RESULT_SLOT) {
                    sx = RECIPE_RESULT_X;
                    sy = RECIPE_RESULT_Y;
                }
            }
            if (hasInputSlot && idx == INPUT_SLOT) {
                addSlot(new Slot(input, 0, sx, sy));
            } else {
                addSlot(new Slot(display, idx, sx, sy) {
                    @Override
                    public boolean mayPlace(ItemStack stack) {
                        return false;
                    }

                    @Override
                    public boolean mayPickup(Player player) {
                        return false;
                    }
                });
            }
        }
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(playerInv, col + row * 9 + 9, INV_X + col * 18, INV_Y + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(playerInv, col, INV_X + col * 18, HOTBAR_Y));
        }
        addDataSlots(data);
        if (owner != null) {
            refresh(owner);
        }
    }

    public Mode getMode() {
        return mode;
    }

    public String getCaseId() {
        return caseId;
    }

    public int getData(int index) {
        return data.get(index);
    }

    public double getMoney(int wholeIndex, int fracIndex) {
        return data.get(wholeIndex) + data.get(fracIndex) / 100.0;
    }

    public boolean isPickerOpen() {
        return mode == Mode.UPGRADER && data.get(DATA_PICKER) == 1;
    }

    public boolean isSelected() {
        return mode == Mode.UPGRADER && data.get(DATA_SELECTED) == 1;
    }

    private void clearResultIfIdle() {
        if (!spinning && result != 0) {
            result = 0;
            resultReward = ItemStack.EMPTY;
        }
    }

    @Override
    public void slotsChanged(Container container) {
        if (container == input && owner != null && !suppressInputRefresh && !spinning) {
            clearResultIfIdle();
            refresh(owner);
        }
        super.slotsChanged(container);
    }

    @Override
    public void clicked(int slotId, int button, ClickType clickType, Player player) {
        if (spinning) {
            return;
        }
        if (slotId >= 0 && slotId < DISPLAY_SIZE) {
            if (hasInputSlot && slotId == INPUT_SLOT) {
                super.clicked(slotId, button, clickType, player);
                return;
            }
            if (player instanceof ServerPlayer) {
                handleDisplayClick(slotId, button, clickType, (ServerPlayer) player);
            }
            return;
        }
        super.clicked(slotId, button, clickType, player);
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (!(player instanceof ServerPlayer)) {
            return false;
        }
        if (spinning) {
            return true;
        }
        ServerPlayer sp = (ServerPlayer) player;
        if (id == BTN_UPGRADE) {
            doUpgrade(sp);
            return true;
        }
        if (id == BTN_OPEN_SHOP) {
            FortunaMod.open(sp, Mode.SHOP, "");
            return true;
        }
        if (id == BTN_OPEN_CASES) {
            FortunaMod.open(sp, Mode.CASES, "");
            return true;
        }
        if (id == BTN_OPEN_SELL) {
            FortunaMod.open(sp, Mode.SELL, "");
            return true;
        }
        if (id >= BTN_PRESET_BASE && id < BTN_PRESET_BASE + 6) {
            applyPreset(sp, id - BTN_PRESET_BASE);
            return true;
        }
        if (id >= BTN_RCLICK) {
            handleDisplayClick(id - BTN_RCLICK, 1, ClickType.PICKUP, sp);
            return true;
        }
        if (id >= BTN_CLICK) {
            handleDisplayClick(id - BTN_CLICK, 0, ClickType.PICKUP, sp);
            return true;
        }
        return false;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        if (index < 0 || index >= this.slots.size()) {
            return ItemStack.EMPTY;
        }
        if (spinning) {
            return ItemStack.EMPTY;
        }
        Slot slot = this.slots.get(index);
        if (slot == null || !slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        if (index < DISPLAY_SIZE) {
            return ItemStack.EMPTY;
        }
        if (!hasInputSlot) {
            return ItemStack.EMPTY;
        }
        Slot inputSlot = this.slots.get(INPUT_SLOT);
        if (inputSlot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        if (inputSlot.mayPlace(stack)) {
            ItemStack copy = stack.copy();
            slot.set(ItemStack.EMPTY);
            inputSlot.set(copy);
            return copy;
        }
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(Player player) {
        return true;
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        if (!player.level().isClientSide && hasInputSlot) {
            ItemStack s = input.getItem(0);
            if (!s.isEmpty()) {
                suppressInputRefresh = true;
                input.setItem(0, ItemStack.EMPTY);
                suppressInputRefresh = false;
                if (!player.getInventory().add(s)) {
                    player.drop(s, false);
                }
            }
        }
    }

    private static List<String> lore(String... lines) {
        List<String> l = new ArrayList<String>();
        if (lines != null) {
            for (String s : lines) {
                l.add(s);
            }
        }
        return l;
    }

    private static ItemStack icon(Item item, String name, List<String> lore) {
        return Util.display(new ItemStack(item), name, lore);
    }

    private void setMoney(int wholeIndex, int fracIndex, double value) {
        if (value < 0) {
            value = 0;
        }
        int whole = (int) Math.min(2000000000.0, Math.floor(value));
        int frac = (int) Math.round((value - Math.floor(value)) * 100.0);
        if (frac >= 100) {
            frac = 0;
            whole++;
        }
        data.set(wholeIndex, whole);
        data.set(fracIndex, frac);
    }

    private void syncData(ServerPlayer player) {
        data.set(DATA_PAGE, page);
        data.set(DATA_MAXPAGE, dataMaxPage);
        data.set(DATA_PICKER, mode == Mode.UPGRADER && pickerOpen ? 1 : 0);
        data.set(DATA_CHANCE, (int) Math.round(dataChance * 1000.0));
        data.set(DATA_SELECTED, mode == Mode.UPGRADER && !selectedTargetId.isEmpty() ? 1 : 0);
        setMoney(DATA_BAL_WHOLE, DATA_BAL_FRAC, Economy.get(player));
        setMoney(DATA_UNIT_WHOLE, DATA_UNIT_FRAC, dataUnit);
        setMoney(DATA_TOTAL_WHOLE, DATA_TOTAL_FRAC, dataTotal);
        data.set(DATA_ITEMS, dataItems);
        data.set(DATA_SPINNING, spinning ? 1 : 0);
        data.set(DATA_RESULT, result);
        data.set(DATA_SPINTICKS, spinTicks);
    }

    private void refresh(ServerPlayer player) {
        for (int i = 0; i < DISPLAY_SIZE; i++) {
            display.setItem(i, ItemStack.EMPTY);
        }
        targetBySlot.clear();
        dataMaxPage = 0;
        dataChance = 0.0;
        dataUnit = 0.0;
        dataTotal = 0.0;
        dataItems = 0;
        switch (mode) {
            case HUB:
                fillHub(player);
                break;
            case UPGRADER:
                fillUpgrader(player);
                break;
            case SHOP:
                fillShop(player);
                break;
            case SELL:
                fillSell(player);
                break;
            case CASES:
                fillCases(player);
                break;
            case CONFIRM:
                fillConfirm(player);
                break;
            case PREVIEW:
                fillPreview(player);
                break;
            case RECIPES:
                fillRecipes(player);
                break;
            default:
                break;
        }
        syncData(player);
        broadcastChanges();
    }

    private void fillHub(ServerPlayer player) {
        display.setItem(10, icon(Items.ANVIL, "&6&lАпгрейдер", lore(
                "&7Улучшай предметы с риском.",
                "&7Ценность решает шанс успеха.",
                "",
                "&eЛКМ — открыть")));
        display.setItem(12, icon(Items.EMERALD, "&a&lМагазин", lore(
                "&7Покупай и продавай предметы.",
                "&7Цены зависят от ценности.",
                "",
                "&eЛКМ — открыть")));
        display.setItem(14, icon(Items.CHEST, "&e&lКейсы", lore(
                "&7Открывай кейсы за баланс.",
                "&7Анимированная рулетка наград.",
                "",
                "&eЛКМ — открыть")));
        display.setItem(16, icon(Items.CRAFTING_TABLE, "&b&lКрафты", lore(
                "&7Рецепты всех новых предметов.",
                "&7Жетон, меч и 5 кирок.",
                "",
                "&eЛКМ — открыть")));
    }

    private static List<String[]> recipeViews() {
        List<String[]> list = new ArrayList<String[]>();
        list.add(new String[]{
                null, "minecraft:diamond", null,
                "minecraft:gold_ingot", "minecraft:emerald", "minecraft:gold_ingot",
                null, "minecraft:diamond", null,
                "fortuna:fortuna_token"
        });
        list.add(new String[]{
                null, "minecraft:diamond", null,
                "minecraft:gold_ingot", "minecraft:diamond", "minecraft:gold_ingot",
                null, "minecraft:stick", null,
                "fortuna:fortuna_sword"
        });
        String[][] picks = {
                {"fortuna:mint_pickaxe", "minecraft:copper_ingot"},
                {"fortuna:emerald_pickaxe", "minecraft:emerald"},
                {"fortuna:amethyst_pickaxe", "minecraft:amethyst_shard"},
                {"fortuna:solar_pickaxe", "minecraft:gold_ingot"},
                {"fortuna:fortuna_pickaxe", "minecraft:netherite_ingot"}
        };
        for (String[] pk : picks) {
            list.add(new String[]{
                    pk[1], pk[1], pk[1],
                    null, "minecraft:stick", null,
                    null, "minecraft:stick", null,
                    pk[0]
            });
        }
        return list;
    }

    private void fillRecipes(ServerPlayer player) {
        FortunaData data = FortunaData.get();
        List<String[]> recipes = recipeViews();
        dataItems = recipes.size();
        dataMaxPage = recipes.isEmpty() ? 0 : recipes.size() - 1;
        if (page < 0) {
            page = 0;
        }
        if (page > dataMaxPage) {
            page = dataMaxPage;
        }
        if (recipes.isEmpty()) {
            return;
        }
        String[] r = recipes.get(page);
        for (int i = 0; i < 9; i++) {
            String ing = r[i];
            if (ing == null) {
                continue;
            }
            ItemStack st = data.stackFor(ing);
            if (st == null) {
                continue;
            }
            display.setItem(i, Util.display(st, "&f" + Util.displayName(st), lore("&7Ингредиент для крафта")));
        }
        ItemStack res = data.stackFor(r[RECIPE_RESULT_SLOT]);
        if (res != null) {
            Rarity rar = data.getRarity(data.getUnitValue(res));
            display.setItem(RECIPE_RESULT_SLOT, Util.display(res, rar.getColor() + Util.displayName(res), lore(
                    "&7Новый предмет Fortuna",
                    "&7Ценность: &e" + Economy.fmt(data.getUnitValue(res)))));
        }
    }

    private void fillUpgrader(ServerPlayer player) {
        FortunaData data = FortunaData.get();
        ItemStack in = input.getItem(0);
        double inputTotal = data.getTotalValue(in);

        CatalogEntry selected = null;
        if (!selectedTargetId.isEmpty()) {
            if (inputTotal > 0) {
                for (CatalogEntry e : data.catalog) {
                    if (e.id.equals(selectedTargetId)) {
                        selected = e;
                        break;
                    }
                }
                if (selected != null && (selected.value <= inputTotal || selected.value > inputTotal * data.maxValueRatio
                        || data.stackFor(selected.itemId) == null)) {
                    selected = null;
                }
            }
            if (selected == null) {
                selectedTargetId = "";
            }
        }

        List<CatalogEntry> targets = new ArrayList<CatalogEntry>();
        if (inputTotal > 0) {
            for (CatalogEntry e : data.catalog) {
                if (e.value > inputTotal && e.value <= inputTotal * data.maxValueRatio) {
                    if (data.stackFor(e.itemId) != null) {
                        targets.add(e);
                    }
                }
            }
            targets.sort((a, b) -> Double.compare(a.value, b.value));
        }
        dataItems = targets.size();
        int perPage = TARGET_SLOTS.length;
        int maxPage = targets.isEmpty() ? 0 : (targets.size() - 1) / perPage;
        dataMaxPage = maxPage;
        if (page < 0) {
            page = 0;
        }
        if (page > maxPage) {
            page = maxPage;
        }
        int start = page * perPage;
        if (pickerOpen) {
            for (int i = 0; i < perPage && start + i < targets.size(); i++) {
                CatalogEntry e = targets.get(start + i);
                ItemStack base = data.stackFor(e.itemId);
                if (base == null) {
                    continue;
                }
                Rarity rar = data.getRarity(e.value);
                double chance = data.chance(inputTotal, e.value);
                double refund = inputTotal * data.failRefund;
                List<String> lore = lore(
                        "&7Редкость: " + rar.colored(),
                        "&7Ценность: &e" + Economy.fmt(e.value),
                        "&7Прибыль: &a+" + Economy.fmt(e.value - inputTotal),
                        "&7Шанс успеха: &a" + String.format(Locale.ROOT, "%.1f", chance) + "%",
                        "&7Возврат при провале: &e" + Economy.fmt(refund),
                        "",
                        "&eЛКМ &7— выбрать целью");
                int slot = TARGET_SLOTS[i];
                display.setItem(slot, Util.display(base, rar.getColor() + Util.displayName(base), lore));
                targetBySlot.put(Integer.valueOf(slot), e);
            }
        }
        if (spinning || result != 0) {
            dataChance = spinChance;
            if (result == 1 && !resultReward.isEmpty()) {
                ItemStack rw = resultReward.copy();
                Rarity rar = data.getRarity(data.getUnitValue(rw));
                display.setItem(TARGET_DISPLAY_SLOT, Util.display(rw, rar.getColor() + Util.displayName(rw), lore(
                        "&a&lПОБЕДА!",
                        "&7Ценность: &e" + Economy.fmt(data.getUnitValue(rw)),
                        "",
                        "&7Предмет уже у тебя в инвентаре.")));
            }
        } else if (selected != null) {
            ItemStack base = data.stackFor(selected.itemId);
            if (base != null) {
                Rarity rar = data.getRarity(selected.value);
                double chance = data.chance(inputTotal, selected.value);
                double refund = inputTotal * data.failRefund;
                display.setItem(TARGET_DISPLAY_SLOT, Util.display(base, rar.getColor() + Util.displayName(base), lore(
                        "&7Редкость: " + rar.colored(),
                        "&7Ценность: &e" + Economy.fmt(selected.value),
                        "&7Прибыль: &a+" + Economy.fmt(selected.value - inputTotal),
                        "&7Шанс успеха: &a" + String.format(Locale.ROOT, "%.1f", chance) + "%",
                        "&7Возврат при провале: &e" + Economy.fmt(refund),
                        "",
                        "&eЛКМ &7— выбрать другую цель")));
                dataChance = chance;
            }
        }
    }

    private void fillShop(ServerPlayer player) {
        FortunaData data = FortunaData.get();
        shopList = data.sortedCatalog();
        dataItems = shopList.size();
        int perPage = 36;
        int maxPage = shopList.isEmpty() ? 0 : (shopList.size() - 1) / perPage;
        dataMaxPage = maxPage;
        if (page < 0) {
            page = 0;
        }
        if (page > maxPage) {
            page = maxPage;
        }
        int start = page * perPage;
        for (int i = 0; i < perPage && start + i < shopList.size(); i++) {
            CatalogEntry e = shopList.get(start + i);
            ItemStack base = data.stackFor(e.itemId);
            if (base == null) {
                continue;
            }
            Rarity rar = data.getRarity(e.value);
            double price = e.value * data.buyMultiplier;
            List<String> lore = lore(
                    "&7Редкость: " + rar.colored(),
                    "&7Ценность: &e" + Economy.fmt(e.value),
                    "&7Цена: &6" + Economy.fmt(price),
                    "",
                    "&eЛКМ &7— купить 1",
                    "&eShift+ЛКМ &7— купить 16");
            display.setItem(9 + i, Util.display(base, rar.getColor() + Util.displayName(base), lore));
        }
    }

    private void fillSell(ServerPlayer player) {
        FortunaData data = FortunaData.get();
        ItemStack in = input.getItem(0);
        double unit = data.getUnitValue(in);
        dataUnit = unit * data.sellMultiplier;
        dataTotal = unit * data.sellMultiplier * (in.isEmpty() ? 0 : in.getCount());
    }

    private void fillCases(ServerPlayer player) {
        FortunaData data = FortunaData.get();
        caseList = new ArrayList<CaseDef>(data.cases);
        dataItems = caseList.size();
        int perPage = 36;
        int maxPage = caseList.isEmpty() ? 0 : (caseList.size() - 1) / perPage;
        dataMaxPage = maxPage;
        if (page < 0) {
            page = 0;
        }
        if (page > maxPage) {
            page = maxPage;
        }
        int start = page * perPage;
        for (int i = 0; i < perPage && start + i < caseList.size(); i++) {
            CaseDef c = caseList.get(start + i);
            ItemStack base = data.stackFor(c.iconId);
            if (base == null) {
                base = new ItemStack(Items.CHEST);
            }
            List<String> lore = lore(
                    "&7Цена: &6" + Economy.fmt(c.cost),
                    "&7Наград: &f" + c.rewards.size(),
                    "",
                    "&eЛКМ &7— открыть",
                    "&eПКМ &7— посмотреть награды");
            display.setItem(9 + i, Util.display(base, c.displayName, lore));
        }
    }

    private void fillConfirm(ServerPlayer player) {
        FortunaData data = FortunaData.get();
        CaseDef c = data.getCase(caseId);
        if (c == null) {
            return;
        }
        ItemStack base = data.stackFor(c.iconId);
        if (base == null) {
            base = new ItemStack(Items.CHEST);
        }
        dataUnit = c.cost;
        display.setItem(CONFIRM_INFO, Util.display(base, c.displayName, lore(
                "&7Цена: &6" + Economy.fmt(c.cost),
                "&7Баланс: &e" + Economy.fmt(Economy.get(player)),
                "&7Наград: &f" + c.rewards.size())));
    }

    private void fillPreview(ServerPlayer player) {
        FortunaData data = FortunaData.get();
        CaseDef c = data.getCase(caseId);
        previewList = c == null ? new ArrayList<RewardDef>() : new ArrayList<RewardDef>(c.rewards);
        dataItems = previewList.size();
        int perPage = 36;
        int maxPage = previewList.isEmpty() ? 0 : (previewList.size() - 1) / perPage;
        dataMaxPage = maxPage;
        if (page < 0) {
            page = 0;
        }
        if (page > maxPage) {
            page = maxPage;
        }
        if (c == null) {
            return;
        }
        int start = page * perPage;
        for (int i = 0; i < perPage && start + i < previewList.size(); i++) {
            RewardDef r = previewList.get(start + i);
            ItemStack item = data.rewardStack(r);
            if (item == null) {
                continue;
            }
            double unit = data.getUnitValue(item);
            Rarity rar = data.getRarity(unit);
            double value = unit * item.getCount();
            display.setItem(9 + i, Util.display(item, rar.getColor() + Util.displayName(item), lore(
                    "&7Редкость: " + rar.colored(),
                    "&7Шанс: &e" + String.format(Locale.ROOT, "%.2f", c.chance(r)) + "%",
                    "&7Ценность: &e" + Economy.fmt(value))));
        }
    }

    private CatalogEntry findSelected(FortunaData data, double inputValue) {
        if (selectedTargetId.isEmpty() || inputValue <= 0) {
            return null;
        }
        for (CatalogEntry e : data.catalog) {
            if (e.id.equals(selectedTargetId)) {
                if (e.value > inputValue && e.value <= inputValue * data.maxValueRatio && data.stackFor(e.itemId) != null) {
                    return e;
                }
                return null;
            }
        }
        return null;
    }

    private void doUpgrade(ServerPlayer player) {
        if (mode != Mode.UPGRADER || spinning) {
            return;
        }
        FortunaData data = FortunaData.get();
        ItemStack in = input.getItem(0);
        if (in.isEmpty()) {
            Util.msg(player, "&cСначала положи предмет в центр.");
            player.playNotifySound(SoundEvents.VILLAGER_NO, SoundSource.PLAYERS, 0.8f, 1.0f);
            return;
        }
        double inputValue = data.getTotalValue(in);
        if (inputValue <= 0) {
            Util.msg(player, "&cУ предмета нет цены.");
            player.playNotifySound(SoundEvents.VILLAGER_NO, SoundSource.PLAYERS, 0.8f, 1.0f);
            return;
        }
        CatalogEntry target = findSelected(data, inputValue);
        if (target == null) {
            Util.msg(player, "&cВыбери цель улучшения.");
            player.playNotifySound(SoundEvents.VILLAGER_NO, SoundSource.PLAYERS, 0.8f, 1.0f);
            return;
        }
        ItemStack rewardBase = data.stackFor(target.itemId);
        if (rewardBase == null) {
            return;
        }
        double chance = data.chance(inputValue, target.value);
        double refund = Math.round(inputValue * data.failRefund * 100.0) / 100.0;
        double profit = target.value - inputValue;
        boolean win = player.getRandom().nextDouble() * 100.0 < chance;
        suppressInputRefresh = true;
        input.setItem(0, ItemStack.EMPTY);
        suppressInputRefresh = false;
        selectedTargetId = "";
        pickerOpen = false;
        result = 0;
        resultReward = ItemStack.EMPTY;
        spinning = true;
        spinWin = win;
        spinChance = chance;
        spinTicks = Math.max(20, data.animationTicks);
        refresh(player);
        player.playNotifySound(SoundEvents.STONE_BUTTON_CLICK_ON, SoundSource.PLAYERS, 0.6f, 1.2f);
        final ItemStack reward = win ? rewardBase.copy() : ItemStack.EMPTY;
        final boolean won = win;
        FortunaAnimator.schedule(player, spinTicks, p -> {
            if (!spinning) {
                return;
            }
            spinning = false;
            result = won ? 1 : 2;
            resultReward = won ? reward.copy() : ItemStack.EMPTY;
            if (won) {
                Util.give(p, reward.copy());
                Rarity rar = data.getRarity(data.getUnitValue(reward));
                Util.msg(p, "&aАпгрейд удался! Получено: " + rar.getColor() + Util.displayName(reward)
                        + " &7(прибыль &a+" + Economy.fmt(profit) + "&7)");
                p.playNotifySound(SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 1.0f, 1.2f);
            } else {
                if (refund > 0) {
                    Economy.add(p, refund);
                    Util.msg(p, "&cАпгрейд не удался. Предмет потерян. Возврат: &e" + Economy.fmt(refund));
                } else {
                    Util.msg(p, "&cАпгрейд не удался. Предмет потерян.");
                }
                p.playNotifySound(SoundEvents.ANVIL_USE, SoundSource.PLAYERS, 1.0f, 0.8f);
            }
            if (p.containerMenu == this) {
                refresh(p);
            }
        });
    }

    private void applyPreset(ServerPlayer player, int n) {
        if (mode != Mode.UPGRADER) {
            return;
        }
        FortunaData data = FortunaData.get();
        ItemStack in = input.getItem(0);
        double inputTotal = data.getTotalValue(in);
        if (in.isEmpty() || inputTotal <= 0) {
            Util.msg(player, "&cСначала положи предмет в центр.");
            return;
        }
        double desired;
        if (n < 3) {
            double[] mult = {2.0, 4.0, 8.0};
            desired = inputTotal * mult[n];
        } else {
            double[] pct = {35.0, 55.0, 75.0};
            double ratio = Math.pow(pct[n - 3] / (Math.max(0.0001, data.multiplier) * 100.0), 1.0 / Math.max(0.01, data.exponent));
            desired = ratio <= 0.0001 ? inputTotal * data.maxValueRatio : inputTotal / ratio;
        }
        CatalogEntry best = null;
        double bestDiff = Double.MAX_VALUE;
        for (CatalogEntry e : data.catalog) {
            if (e.value <= inputTotal || e.value > inputTotal * data.maxValueRatio) {
                continue;
            }
            if (data.stackFor(e.itemId) == null) {
                continue;
            }
            double diff = Math.abs(e.value - desired);
            if (diff < bestDiff) {
                bestDiff = diff;
                best = e;
            }
        }
        if (best == null) {
            Util.msg(player, "&cНет подходящих целей для этого пресета.");
            player.playNotifySound(SoundEvents.VILLAGER_NO, SoundSource.PLAYERS, 0.8f, 1.0f);
            return;
        }
        selectedTargetId = best.id;
        pickerOpen = false;
        refresh(player);
        player.playNotifySound(SoundEvents.STONE_BUTTON_CLICK_ON, SoundSource.PLAYERS, 0.6f, 1.3f);
    }

    private void handleDisplayClick(int slot, int button, ClickType type, ServerPlayer player) {
        if (spinning) {
            return;
        }
        clearResultIfIdle();
        FortunaData data = FortunaData.get();
        boolean shift = (type == ClickType.QUICK_MOVE);
        boolean right = (button == 1);
        switch (mode) {
            case HUB: {
                if (slot == 10) {
                    FortunaMod.open(player, Mode.UPGRADER, "");
                } else if (slot == 12) {
                    FortunaMod.open(player, Mode.SHOP, "");
                } else if (slot == 14) {
                    FortunaMod.open(player, Mode.CASES, "");
                } else if (slot == 16) {
                    FortunaMod.open(player, Mode.RECIPES, "");
                }
                break;
            }
            case UPGRADER: {
                if (slot == BACK_SLOT || slot == TARGET_DISPLAY_SLOT) {
                    if (slot == BACK_SLOT && !pickerOpen) {
                        FortunaMod.open(player, Mode.HUB, "");
                        return;
                    }
                    pickerOpen = !pickerOpen;
                    page = 0;
                    refresh(player);
                    return;
                }
                if (slot == PREV_SLOT) {
                    if (page > 0) {
                        page--;
                        refresh(player);
                    }
                    return;
                }
                if (slot == NEXT_SLOT) {
                    page++;
                    refresh(player);
                    return;
                }
                CatalogEntry target = targetBySlot.get(Integer.valueOf(slot));
                if (target == null) {
                    return;
                }
                selectedTargetId = target.id;
                pickerOpen = false;
                refresh(player);
                player.playNotifySound(SoundEvents.STONE_BUTTON_CLICK_ON, SoundSource.PLAYERS, 0.6f, 1.3f);
                break;
            }
            case SHOP: {
                if (slot == BACK_SLOT) {
                    FortunaMod.open(player, Mode.HUB, "");
                    return;
                }
                if (slot == SELL_TAB) {
                    FortunaMod.open(player, Mode.SELL, "");
                    return;
                }
                if (slot == PREV_SLOT) {
                    if (page > 0) {
                        page--;
                        refresh(player);
                    }
                    return;
                }
                if (slot == NEXT_SLOT) {
                    page++;
                    refresh(player);
                    return;
                }
                if (slot < 9 || slot > 44) {
                    return;
                }
                int idx = page * 36 + (slot - 9);
                if (idx < 0 || idx >= shopList.size()) {
                    return;
                }
                CatalogEntry e = shopList.get(idx);
                ItemStack base = data.stackFor(e.itemId);
                if (base == null) {
                    return;
                }
                int amount = shift ? 16 : 1;
                double total = e.value * data.buyMultiplier * amount;
                if (!Economy.has(player, total)) {
                    Util.msg(player, "&cНедостаточно средств. Нужно: &6" + Economy.fmt(total));
                    player.playNotifySound(SoundEvents.VILLAGER_NO, SoundSource.PLAYERS, 0.8f, 1.0f);
                    return;
                }
                Economy.take(player, total);
                ItemStack give = base.copy();
                give.setCount(amount);
                Util.give(player, give);
                Util.msg(player, "&aКуплено: &f" + Util.displayName(base) + " &ax" + amount + " &7за &6" + Economy.fmt(total));
                player.playNotifySound(SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.7f, 1.2f);
                refresh(player);
                break;
            }
            case SELL: {
                if (slot == BACK_SLOT) {
                    FortunaMod.open(player, Mode.HUB, "");
                    return;
                }
                if (slot == BUY_TAB) {
                    FortunaMod.open(player, Mode.SHOP, "");
                    return;
                }
                if (slot == SELL_BUTTON) {
                    ItemStack in = input.getItem(0);
                    if (in.isEmpty()) {
                        Util.msg(player, "&cПоложи предмет в центр.");
                        return;
                    }
                    double unit = data.getUnitValue(in);
                    if (unit <= 0) {
                        Util.msg(player, "&cУ предмета нет цены.");
                        return;
                    }
                    int count = in.getCount();
                    String name = Util.displayName(in);
                    double total = unit * data.sellMultiplier * count;
                    Economy.add(player, total);
                    suppressInputRefresh = true;
                    input.setItem(0, ItemStack.EMPTY);
                    suppressInputRefresh = false;
                    Util.msg(player, "&aПродано &f" + name + " &ax" + count + " &aза &6" + Economy.fmt(total));
                    player.playNotifySound(SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.7f, 0.9f);
                    refresh(player);
                }
                break;
            }
            case CASES: {
                if (slot == BACK_SLOT) {
                    FortunaMod.open(player, Mode.HUB, "");
                    return;
                }
                if (slot == PREV_SLOT) {
                    if (page > 0) {
                        page--;
                        refresh(player);
                    }
                    return;
                }
                if (slot == NEXT_SLOT) {
                    page++;
                    refresh(player);
                    return;
                }
                if (slot < 9 || slot > 44) {
                    return;
                }
                int idx = page * 36 + (slot - 9);
                if (idx < 0 || idx >= caseList.size()) {
                    return;
                }
                CaseDef c = caseList.get(idx);
                if (right) {
                    FortunaMod.open(player, Mode.PREVIEW, c.id);
                } else {
                    FortunaMod.open(player, Mode.CONFIRM, c.id);
                }
                break;
            }
            case CONFIRM: {
                if (slot == CONFIRM_NO || slot == BACK_SLOT) {
                    FortunaMod.open(player, Mode.CASES, "");
                    return;
                }
                if (slot == CONFIRM_YES) {
                    CaseDef c = data.getCase(caseId);
                    if (c == null) {
                        FortunaMod.open(player, Mode.CASES, "");
                        return;
                    }
                    if (!Economy.has(player, c.cost)) {
                        Util.msg(player, "&cНедостаточно средств. Нужно: &6" + Economy.fmt(c.cost));
                        player.playNotifySound(SoundEvents.VILLAGER_NO, SoundSource.PLAYERS, 0.8f, 1.0f);
                        return;
                    }
                    RewardDef reward = data.roll(c);
                    if (reward == null) {
                        return;
                    }
                    ItemStack stack = data.rewardStack(reward);
                    if (stack == null) {
                        return;
                    }
                    Economy.take(player, c.cost);
                    player.closeContainer();
                    FortunaAnimator.startCase(player, stack, c.displayName);
                }
                break;
            }
            case PREVIEW: {
                if (slot == BACK_SLOT) {
                    FortunaMod.open(player, Mode.CASES, "");
                    return;
                }
                if (slot == PREV_SLOT) {
                    if (page > 0) {
                        page--;
                        refresh(player);
                    }
                    return;
                }
                if (slot == NEXT_SLOT) {
                    page++;
                    refresh(player);
                }
                break;
            }
            case RECIPES: {
                if (slot == BACK_SLOT) {
                    FortunaMod.open(player, Mode.HUB, "");
                    return;
                }
                if (slot == PREV_SLOT) {
                    if (page > 0) {
                        page--;
                        refresh(player);
                    }
                    return;
                }
                if (slot == NEXT_SLOT) {
                    page++;
                    refresh(player);
                }
                break;
            }
            default:
                break;
        }
    }
}
