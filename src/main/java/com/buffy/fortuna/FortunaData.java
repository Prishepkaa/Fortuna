package com.buffy.fortuna;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.fml.loading.FMLPaths;
import net.minecraftforge.registries.ForgeRegistries;

public class FortunaData {

    private static FortunaData INSTANCE;

    public String currency = "$";
    public double startBalance = 100.0;
    public double buyMultiplier = 1.5;
    public double sellMultiplier = 0.6;
    public int animationTicks = 60;
    public static final int ECONOMY_VERSION = 2;
    public double minChance = 10.0;
    public double maxChance = 90.0;
    public double exponent = 1.25;
    public double multiplier = 1.0;
    public double maxValueRatio = 8.0;
    public double failRefund = 0.10;
    public double rarityUncommon = 75.0;
    public double rarityRare = 250.0;
    public double rarityEpic = 1000.0;
    public double rarityMythic = 4500.0;
    public double rarityLegendary = 15000.0;

    public final Map<String, Double> values = new LinkedHashMap<String, Double>();
    public final List<CatalogEntry> catalog = new ArrayList<CatalogEntry>();
    public final List<CaseDef> cases = new ArrayList<CaseDef>();

    private final Random random = new Random();
    private Path file;

    public static FortunaData get() {
        if (INSTANCE == null) {
            INSTANCE = load();
        }
        return INSTANCE;
    }

    public static void reload() {
        INSTANCE = load();
    }

    public String itemId(Item item) {
        ResourceLocation key = ForgeRegistries.ITEMS.getKey(item);
        return key == null ? "" : key.toString();
    }

    public Item itemFor(String id) {
        if (id == null || id.isEmpty()) {
            return null;
        }
        ResourceLocation key = ResourceLocation.tryParse(id);
        if (key == null) {
            return null;
        }
        Item item = ForgeRegistries.ITEMS.getValue(key);
        if (item == null || item == Items.AIR) {
            return null;
        }
        return item;
    }

    public ItemStack stackFor(String id) {
        Item item = itemFor(id);
        return item == null ? null : new ItemStack(item);
    }

    public ItemStack rewardStack(RewardDef reward) {
        Item item = itemFor(reward.itemId);
        return item == null ? null : new ItemStack(item, Math.max(1, reward.count));
    }

    public double getUnitValue(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return 0;
        }
        String id = itemId(stack.getItem());
        Double v = values.get(id);
        if (v != null) {
            return v.doubleValue();
        }
        for (CatalogEntry e : catalog) {
            if (e.itemId.equals(id)) {
                return e.value;
            }
        }
        return 0;
    }

    public double getTotalValue(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return 0;
        }
        return getUnitValue(stack) * stack.getCount();
    }

    public Rarity getRarity(double value) {
        if (value >= rarityLegendary) {
            return Rarity.LEGENDARY;
        }
        if (value >= rarityMythic) {
            return Rarity.MYTHIC;
        }
        if (value >= rarityEpic) {
            return Rarity.EPIC;
        }
        if (value >= rarityRare) {
            return Rarity.RARE;
        }
        if (value >= rarityUncommon) {
            return Rarity.UNCOMMON;
        }
        return Rarity.COMMON;
    }

    public double chance(double inputValue, double targetValue) {
        if (targetValue <= 0) {
            return 0;
        }
        double ratio = inputValue / targetValue;
        double c = Math.pow(Math.max(0.0, ratio), exponent) * multiplier * 100.0;
        if (c < minChance) {
            c = minChance;
        }
        if (c > maxChance) {
            c = maxChance;
        }
        return c;
    }

    public CatalogEntry findCatalog(String itemId) {
        for (CatalogEntry e : catalog) {
            if (e.itemId.equals(itemId)) {
                return e;
            }
        }
        return null;
    }

    public void addOrUpdateCatalog(String itemId, double value) {
        if (itemId == null || itemId.isEmpty() || value <= 0) {
            return;
        }
        values.put(itemId, Double.valueOf(value));
        CatalogEntry existing = findCatalog(itemId);
        if (existing != null) {
            existing.value = value;
        } else {
            String base = itemId;
            int colon = base.indexOf(':');
            if (colon >= 0) {
                base = base.substring(colon + 1);
            }
            String id = base;
            int n = 2;
            while (catalogIdExists(id)) {
                id = base + "-" + n;
                n++;
            }
            catalog.add(new CatalogEntry(id, itemId, value));
        }
        save();
    }

    private boolean catalogIdExists(String id) {
        for (CatalogEntry e : catalog) {
            if (e.id.equalsIgnoreCase(id)) {
                return true;
            }
        }
        return false;
    }

    public void setCatalogValue(CatalogEntry entry, double value) {
        if (entry == null || value <= 0) {
            return;
        }
        entry.value = value;
        values.put(entry.itemId, Double.valueOf(value));
        save();
    }

    public void removeCatalog(CatalogEntry entry) {
        if (entry == null) {
            return;
        }
        catalog.remove(entry);
        values.put(entry.itemId, Double.valueOf(0.0));
        save();
    }

    public void syncItems() {
        if (ensureVanillaItems()) {
            save();
        }
    }

    private boolean ensureVanillaItems() {
        boolean changed = false;
        for (Item item : ForgeRegistries.ITEMS.getValues()) {
            ResourceLocation key = ForgeRegistries.ITEMS.getKey(item);
            if (key == null || item == Items.AIR) {
                continue;
            }
            if (!"minecraft".equals(key.getNamespace()) && !FortunaMod.MODID.equals(key.getNamespace())) {
                continue;
            }
            String id = key.toString();
            Double existing = values.get(id);
            if (existing == null) {
                existing = Double.valueOf(estimateValue(key.getPath()));
                values.put(id, existing);
                changed = true;
            }
            if (existing.doubleValue() > 0 && findCatalog(id) == null) {
                String base = key.getPath();
                String cid = base;
                int n = 2;
                while (catalogIdExists(cid)) {
                    cid = base + "-" + n;
                    n++;
                }
                catalog.add(new CatalogEntry(cid, id, existing.doubleValue()));
                changed = true;
            }
        }
        return changed;
    }

    private static double round2(double v) {
        return Math.max(1.0, Math.round(v * 100.0) / 100.0);
    }

    private static double estimateValue(String path) {
        if (path.equals("fortuna_token")) return 750.0;
        if (path.equals("fortuna_sword")) return 3500.0;
        if (path.equals("mint_pickaxe")) return 450.0;
        if (path.equals("emerald_pickaxe")) return 900.0;
        if (path.equals("amethyst_pickaxe")) return 1400.0;
        if (path.equals("solar_pickaxe")) return 2200.0;
        if (path.equals("fortuna_pickaxe")) return 5000.0;
        if (path.equals("dragon_egg")) return 20000.0;
        if (path.equals("beacon")) return 8000.0;
        if (path.equals("nether_star")) return 5000.0;
        if (path.equals("elytra")) return 3000.0;
        if (path.equals("totem_of_undying")) return 2500.0;
        if (path.equals("enchanted_golden_apple")) return 2000.0;
        if (path.equals("golden_apple")) return 150.0;
        if (path.equals("netherite_scrap")) return 100.0;
        if (path.equals("netherite_ingot")) return 500.0;
        if (path.equals("ancient_debris")) return 180.0;
        if (path.equals("trident")) return 1200.0;
        if (path.equals("heart_of_the_sea")) return 400.0;
        if (path.equals("enchanting_table")) return 500.0;
        if (path.endsWith("_spawn_egg")) return 30.0;
        if (path.startsWith("music_disc_")) return 60.0;
        if (path.endsWith("_smithing_template")) return 150.0;
        if (path.endsWith("_shulker_box")) return 300.0;
        String[][] tokens = {
            {"netherite", "500"}, {"diamond", "100"}, {"emerald", "110"}, {"gold", "35"}, {"iron", "18"},
            {"copper", "10"}, {"redstone", "5"}, {"lapis", "8"}, {"amethyst", "25"}, {"quartz", "8"},
            {"coal", "4"}, {"obsidian", "8"}, {"stone", "3"}, {"leather", "5"}, {"chainmail", "15"},
            {"turtle", "60"}, {"wood", "2"}, {"oak", "2"}, {"spruce", "2"}, {"birch", "2"},
            {"jungle", "2"}, {"acacia", "2"}, {"mangrove", "2"}, {"cherry", "2"}, {"bamboo", "2"},
            {"crimson", "3"}, {"warped", "3"}, {"deepslate", "3"}, {"cobbled", "3"}
        };
        double mat = -1.0;
        for (String[] t : tokens) {
            if (path.contains(t[0])) {
                mat = Double.parseDouble(t[1]);
                break;
            }
        }
        if (mat < 0.0) {
            if (path.contains("log") || path.contains("planks") || path.contains("sapling") || path.contains("leaves") || path.contains("wood")) {
                return 2.0;
            }
            if (path.contains("wool") || path.contains("carpet") || path.contains("flower") || path.contains("seed") || path.contains("dirt") || path.contains("sand") || path.contains("gravel")) {
                return 4.0;
            }
            if (path.contains("ore")) {
                return 25.0;
            }
            return 12.0;
        }
        if (path.contains("ore")) return round2(mat * 0.8);
        if (path.equals("raw_iron") || path.equals("raw_gold") || path.equals("raw_copper")) return round2(mat * 0.85);
        if (path.endsWith("_block") && !path.endsWith("_slab") && !path.endsWith("_stairs") && !path.contains("bookshelf")) return round2(mat * 9.0);
        if (path.endsWith("_nugget")) return round2(mat / 9.0);
        if (path.endsWith("_ingot")) return round2(mat);
        if (path.endsWith("_sword")) return round2(mat * 2.0);
        if (path.endsWith("_pickaxe")) return round2(mat * 3.0);
        if (path.endsWith("_axe") || path.endsWith("_shovel") || path.endsWith("_hoe")) return round2(mat * 2.0);
        if (path.endsWith("_helmet")) return round2(mat * 5.0);
        if (path.endsWith("_chestplate")) return round2(mat * 8.0);
        if (path.endsWith("_leggings")) return round2(mat * 7.0);
        if (path.endsWith("_boots")) return round2(mat * 4.0);
        if (path.contains("horse_armor")) return round2(mat * 4.0);
        return round2(mat);
    }

    public CaseDef getCase(String id) {
        if (id == null) {
            return null;
        }
        for (CaseDef c : cases) {
            if (c.id.equalsIgnoreCase(id)) {
                return c;
            }
        }
        return null;
    }

    public RewardDef roll(CaseDef c) {
        if (c == null || c.rewards.isEmpty()) {
            return null;
        }
        int roll = random.nextInt(c.totalWeight());
        for (RewardDef r : c.rewards) {
            roll -= r.weight;
            if (roll < 0) {
                return r;
            }
        }
        return c.rewards.get(c.rewards.size() - 1);
    }

    public List<CatalogEntry> sortedCatalog() {
        List<CatalogEntry> list = new ArrayList<CatalogEntry>(catalog);
        list.sort(new Comparator<CatalogEntry>() {
            public int compare(CatalogEntry a, CatalogEntry b) {
                return Double.compare(a.value, b.value);
            }
        });
        return list;
    }

    private void applyDefaults() {
        currency = "$";
        startBalance = 100.0;
        buyMultiplier = 1.5;
        sellMultiplier = 0.6;
        animationTicks = 60;
        minChance = 10.0;
        maxChance = 90.0;
        exponent = 1.25;
        multiplier = 1.0;
        maxValueRatio = 8.0;
        failRefund = 0.10;
        rarityUncommon = 75.0;
        rarityRare = 250.0;
        rarityEpic = 1000.0;
        rarityMythic = 4500.0;
        rarityLegendary = 15000.0;

        values.clear();
        values.putAll(defaultValues());

        catalog.clear();
        int i = 0;
        for (Map.Entry<String, Double> e : values.entrySet()) {
            if (e.getValue().doubleValue() < 20.0) {
                continue;
            }
            String id = e.getKey();
            int colon = id.indexOf(':');
            if (colon >= 0) {
                id = id.substring(colon + 1);
            }
            catalog.add(new CatalogEntry(id, e.getKey(), e.getValue().doubleValue()));
            i++;
        }

        cases.clear();
        CaseDef starter = new CaseDef("starter", "&aСтартовый кейс", "minecraft:chest", 250.0);
        starter.rewards.add(new RewardDef("minecraft:iron_ingot", 16, 40));
        starter.rewards.add(new RewardDef("minecraft:gold_ingot", 8, 25));
        starter.rewards.add(new RewardDef("minecraft:diamond", 2, 15));
        starter.rewards.add(new RewardDef("minecraft:emerald", 2, 10));
        starter.rewards.add(new RewardDef("minecraft:golden_apple", 2, 7));
        starter.rewards.add(new RewardDef("minecraft:totem_of_undying", 1, 3));
        cases.add(starter);

        CaseDef elite = new CaseDef("elite", "&bЭлитный кейс", "minecraft:ender_chest", 2500.0);
        elite.rewards.add(new RewardDef("minecraft:diamond", 8, 35));
        elite.rewards.add(new RewardDef("minecraft:emerald", 8, 25));
        elite.rewards.add(new RewardDef("minecraft:netherite_ingot", 1, 15));
        elite.rewards.add(new RewardDef("minecraft:enchanted_golden_apple", 1, 12));
        elite.rewards.add(new RewardDef("minecraft:elytra", 1, 8));
        elite.rewards.add(new RewardDef("minecraft:netherite_ingot", 2, 4));
        elite.rewards.add(new RewardDef("minecraft:nether_star", 1, 1));
        cases.add(elite);

        CaseDef legendary = new CaseDef("legendary", "&6&lЛегендарный кейс", "minecraft:nether_star", 15000.0);
        legendary.rewards.add(new RewardDef("minecraft:netherite_block", 1, 30));
        legendary.rewards.add(new RewardDef("minecraft:nether_star", 2, 25));
        legendary.rewards.add(new RewardDef("minecraft:beacon", 1, 20));
        legendary.rewards.add(new RewardDef("minecraft:enchanted_golden_apple", 8, 15));
        legendary.rewards.add(new RewardDef("minecraft:elytra", 1, 8));
        legendary.rewards.add(new RewardDef("minecraft:dragon_egg", 1, 2));
        cases.add(legendary);
    }

    public static Map<String, Double> defaultValues() {
        Map<String, Double> m = new LinkedHashMap<String, Double>();
        m.put("minecraft:dirt", 1.0);
        m.put("minecraft:cobblestone", 1.0);
        m.put("minecraft:oak_log", 2.0);
        m.put("minecraft:stick", 0.5);
        m.put("minecraft:wheat", 1.0);
        m.put("minecraft:bread", 2.0);
        m.put("minecraft:apple", 3.0);
        m.put("minecraft:coal", 4.0);
        m.put("minecraft:charcoal", 3.0);
        m.put("minecraft:redstone", 5.0);
        m.put("minecraft:lapis_lazuli", 8.0);
        m.put("minecraft:quartz", 8.0);
        m.put("minecraft:obsidian", 6.0);
        m.put("minecraft:string", 4.0);
        m.put("minecraft:leather", 8.0);
        m.put("minecraft:bone", 4.0);
        m.put("minecraft:feather", 3.0);
        m.put("minecraft:gunpowder", 12.0);
        m.put("minecraft:slime_ball", 15.0);
        m.put("minecraft:ender_pearl", 25.0);
        m.put("minecraft:blaze_rod", 30.0);
        m.put("minecraft:ghast_tear", 50.0);
        m.put("minecraft:experience_bottle", 40.0);
        m.put("minecraft:iron_ingot", 18.0);
        m.put("minecraft:gold_ingot", 35.0);
        m.put("minecraft:diamond", 100.0);
        m.put("minecraft:emerald", 120.0);
        m.put("minecraft:netherite_ingot", 500.0);
        m.put("minecraft:ancient_debris", 180.0);
        m.put("minecraft:iron_block", 160.0);
        m.put("minecraft:gold_block", 315.0);
        m.put("minecraft:diamond_block", 900.0);
        m.put("minecraft:emerald_block", 1080.0);
        m.put("minecraft:lapis_block", 72.0);
        m.put("minecraft:netherite_block", 4500.0);
        m.put("minecraft:shulker_box", 800.0);
        m.put("minecraft:golden_apple", 150.0);
        m.put("minecraft:enchanted_golden_apple", 2000.0);
        m.put("minecraft:totem_of_undying", 2500.0);
        m.put("minecraft:elytra", 3000.0);
        m.put("minecraft:nether_star", 5000.0);
        m.put("minecraft:beacon", 8000.0);
        m.put("minecraft:dragon_egg", 20000.0);
        m.put("minecraft:end_crystal", 150.0);
        m.put("minecraft:trident", 1200.0);
        m.put("minecraft:name_tag", 100.0);
        m.put("minecraft:saddle", 120.0);
        m.put("minecraft:diamond_sword", 200.0);
        m.put("minecraft:diamond_pickaxe", 300.0);
        m.put("minecraft:diamond_chestplate", 800.0);
        m.put("minecraft:netherite_sword", 1500.0);
        m.put("minecraft:netherite_pickaxe", 2000.0);
        m.put("minecraft:netherite_chestplate", 4000.0);
        m.put("minecraft:bow", 40.0);
        m.put("minecraft:crossbow", 60.0);
        m.put("minecraft:shield", 80.0);
        m.put("minecraft:tnt", 30.0);
        m.put("minecraft:enchanting_table", 500.0);
        m.put("minecraft:anvil", 150.0);
        m.put("minecraft:brewing_stand", 80.0);
        m.put("minecraft:cauldron", 60.0);
        m.put("minecraft:hopper", 80.0);
        m.put("minecraft:nether_wart", 4.0);
        m.put("minecraft:blaze_powder", 15.0);
        m.put("minecraft:magma_cream", 25.0);
        m.put("minecraft:spider_eye", 5.0);
        m.put("minecraft:fermented_spider_eye", 20.0);
        m.put("minecraft:glistering_melon_slice", 30.0);
        m.put("minecraft:rabbit_foot", 60.0);
        m.put("minecraft:phantom_membrane", 80.0);
        m.put("minecraft:heart_of_the_sea", 400.0);
        m.put("minecraft:nautilus_shell", 150.0);
        m.put("minecraft:prismarine_shard", 20.0);
        m.put("minecraft:prismarine_crystals", 25.0);
        m.put("minecraft:amethyst_shard", 30.0);
        m.put("minecraft:copper_ingot", 10.0);
        m.put("minecraft:honey_bottle", 20.0);
        m.put("minecraft:honeycomb", 15.0);
        return m;
    }

    private static FortunaData load() {
        FortunaData d = new FortunaData();
        Path dir = FMLPaths.CONFIGDIR.get();
        d.file = dir.resolve("fortuna-data.json");
        d.applyDefaults();
        if (!Files.exists(d.file)) {
            d.ensureVanillaItems();
            d.save();
            return d;
        }
        try {
            String json = new String(Files.readAllBytes(d.file), StandardCharsets.UTF_8);
            JsonObject root = JsonParser.parseString(json).getAsJsonObject();
            JsonObject s = root.has("settings") && root.get("settings").isJsonObject()
                    ? root.getAsJsonObject("settings") : new JsonObject();
            if (s.has("currency")) {
                d.currency = s.get("currency").getAsString();
            }
            if (s.has("startBalance")) {
                d.startBalance = s.get("startBalance").getAsDouble();
            }
            if (s.has("buyMultiplier")) {
                d.buyMultiplier = s.get("buyMultiplier").getAsDouble();
            }
            if (s.has("sellMultiplier")) {
                d.sellMultiplier = s.get("sellMultiplier").getAsDouble();
            }
            if (s.has("animationTicks")) {
                d.animationTicks = s.get("animationTicks").getAsInt();
            }
            if (s.has("minChance")) {
                d.minChance = s.get("minChance").getAsDouble();
            }
            if (s.has("maxChance")) {
                d.maxChance = s.get("maxChance").getAsDouble();
            }
            if (s.has("exponent")) {
                d.exponent = s.get("exponent").getAsDouble();
            }
            if (s.has("multiplier")) {
                d.multiplier = s.get("multiplier").getAsDouble();
            }
            if (s.has("maxValueRatio")) {
                d.maxValueRatio = s.get("maxValueRatio").getAsDouble();
            }
            if (s.has("failRefund")) {
                d.failRefund = s.get("failRefund").getAsDouble();
            }
            if (s.has("rarity") && s.get("rarity").isJsonObject()) {
                JsonObject r = s.getAsJsonObject("rarity");
                if (r.has("uncommon")) d.rarityUncommon = r.get("uncommon").getAsDouble();
                if (r.has("rare")) d.rarityRare = r.get("rare").getAsDouble();
                if (r.has("epic")) d.rarityEpic = r.get("epic").getAsDouble();
                if (r.has("mythic")) d.rarityMythic = r.get("mythic").getAsDouble();
                if (r.has("legendary")) d.rarityLegendary = r.get("legendary").getAsDouble();
            }
            if (root.has("values") && root.get("values").isJsonObject()) {
                d.values.clear();
                for (Map.Entry<String, JsonElement> en : root.getAsJsonObject("values").entrySet()) {
                    try {
                        d.values.put(en.getKey(), Double.valueOf(en.getValue().getAsDouble()));
                    } catch (Exception ignored) {
                    }
                }
            }
            if (root.has("catalog") && root.get("catalog").isJsonArray()) {
                JsonArray arr = root.getAsJsonArray("catalog");
                if (arr.size() > 0) {
                    d.catalog.clear();
                }
                for (JsonElement el : arr) {
                    try {
                        JsonObject o = el.getAsJsonObject();
                        d.catalog.add(new CatalogEntry(o.get("id").getAsString(), o.get("item").getAsString(), o.get("value").getAsDouble()));
                    } catch (Exception ignored) {
                    }
                }
            }
            if (root.has("cases") && root.get("cases").isJsonArray()) {
                JsonArray arr = root.getAsJsonArray("cases");
                if (arr.size() > 0) {
                    d.cases.clear();
                }
                for (JsonElement el : arr) {
                    try {
                        JsonObject o = el.getAsJsonObject();
                        CaseDef c = new CaseDef(o.get("id").getAsString(), o.get("name").getAsString(),
                                o.get("icon").getAsString(), o.get("cost").getAsDouble());
                        if (o.has("rewards") && o.get("rewards").isJsonArray()) {
                            for (JsonElement re : o.getAsJsonArray("rewards")) {
                                JsonObject ro = re.getAsJsonObject();
                                c.rewards.add(new RewardDef(ro.get("item").getAsString(),
                                        ro.has("count") ? ro.get("count").getAsInt() : 1,
                                        ro.has("weight") ? ro.get("weight").getAsInt() : 1));
                            }
                        }
                        d.cases.add(c);
                    } catch (Exception ignored) {
                    }
                }
            }
        } catch (Exception e) {
            d.applyDefaults();
        }
        boolean changed = d.ensureVanillaItems();
        int economyVersion = 2;
        try {
            JsonObject root = JsonParser.parseString(new String(Files.readAllBytes(d.file), StandardCharsets.UTF_8)).getAsJsonObject();
            JsonObject s = root.has("settings") && root.get("settings").isJsonObject()
                    ? root.getAsJsonObject("settings") : new JsonObject();
            economyVersion = s.has("economyVersion") ? s.get("economyVersion").getAsInt() : 1;
        } catch (Exception ignored) {
            economyVersion = 1;
        }
        if (economyVersion < ECONOMY_VERSION) {
            d.minChance = 10.0;
            d.maxChance = 90.0;
            d.exponent = 1.25;
            d.multiplier = 1.0;
            d.failRefund = 0.10;
            changed = true;
        }
        if (changed) {
            d.save();
        }
        return d;
    }

    public void save() {
        if (file == null) {
            file = FMLPaths.CONFIGDIR.get().resolve("fortuna-data.json");
        }
        JsonObject root = new JsonObject();
        JsonObject s = new JsonObject();
        s.addProperty("currency", currency);
        s.addProperty("startBalance", startBalance);
        s.addProperty("buyMultiplier", buyMultiplier);
        s.addProperty("sellMultiplier", sellMultiplier);
        s.addProperty("animationTicks", animationTicks);
        s.addProperty("minChance", minChance);
        s.addProperty("maxChance", maxChance);
        s.addProperty("exponent", exponent);
        s.addProperty("multiplier", multiplier);
        s.addProperty("maxValueRatio", maxValueRatio);
        s.addProperty("failRefund", failRefund);
        s.addProperty("economyVersion", ECONOMY_VERSION);
        JsonObject r = new JsonObject();
        r.addProperty("uncommon", rarityUncommon);
        r.addProperty("rare", rarityRare);
        r.addProperty("epic", rarityEpic);
        r.addProperty("mythic", rarityMythic);
        r.addProperty("legendary", rarityLegendary);
        s.add("rarity", r);
        root.add("settings", s);

        JsonObject vals = new JsonObject();
        for (Map.Entry<String, Double> e : values.entrySet()) {
            vals.addProperty(e.getKey(), e.getValue());
        }
        root.add("values", vals);

        JsonArray cat = new JsonArray();
        for (CatalogEntry e : catalog) {
            JsonObject o = new JsonObject();
            o.addProperty("id", e.id);
            o.addProperty("item", e.itemId);
            o.addProperty("value", e.value);
            cat.add(o);
        }
        root.add("catalog", cat);

        JsonArray cs = new JsonArray();
        for (CaseDef c : cases) {
            JsonObject o = new JsonObject();
            o.addProperty("id", c.id);
            o.addProperty("name", c.displayName);
            o.addProperty("icon", c.iconId);
            o.addProperty("cost", c.cost);
            JsonArray rw = new JsonArray();
            for (RewardDef rwd : c.rewards) {
                JsonObject ro = new JsonObject();
                ro.addProperty("item", rwd.itemId);
                ro.addProperty("count", rwd.count);
                ro.addProperty("weight", rwd.weight);
                rw.add(ro);
            }
            o.add("rewards", rw);
            cs.add(o);
        }
        root.add("cases", cs);

        try {
            if (file.getParent() != null) {
                Files.createDirectories(file.getParent());
            }
            Files.write(file, new GsonBuilder().setPrettyPrinting().create().toJson(root).getBytes(StandardCharsets.UTF_8));
        } catch (IOException e) {
            // ignore
        }
    }
}
