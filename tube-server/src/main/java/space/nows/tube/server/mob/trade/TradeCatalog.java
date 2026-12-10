package space.nows.tube.server.mob.trade;

import space.nows.tube.api.entity.mob.VillagerProfession;
import space.nows.tube.api.entity.mob.trade.TradeOffer;
import space.nows.tube.api.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.random.RandomGenerator;

final class TradeCatalog {

    private static final Map<VillagerProfession, Catalog> VILLAGER = Map.ofEntries(
            Map.entry(VillagerProfession.ARMORER, catalog(
                    new String[]{"coal", "iron_ingot", "lava_bucket", "diamond", "iron_ingot"},
                    new int[]{15, 4, 1, 1, 1},
                    new String[]{"iron_helmet", "iron_chestplate", "iron_leggings", "iron_boots", "diamond_chestplate"},
                    new int[]{5, 9, 7, 4, 20})),
            Map.entry(VillagerProfession.BUTCHER, catalog(
                    new String[]{"chicken", "porkchop", "mutton", "beef", "sweet_berries"},
                    new int[]{14, 7, 7, 10, 10},
                    new String[]{"cooked_chicken", "cooked_porkchop", "cooked_mutton", "cooked_beef", "rabbit_stew"},
                    new int[]{1, 1, 1, 1, 5})),
            Map.entry(VillagerProfession.CARTOGRAPHER, catalog(
                    new String[]{"paper", "glass_pane", "compass", "paper", "map"},
                    new int[]{24, 11, 1, 24, 1},
                    new String[]{"map", "item_frame", "map", "map", "globe_banner_pattern"},
                    new int[]{7, 3, 7, 8, 8})),
            Map.entry(VillagerProfession.CLERIC, catalog(
                    new String[]{"rotten_flesh", "gold_ingot", "rabbit_foot", "turtle_scute", "glass_bottle"},
                    new int[]{32, 3, 2, 4, 3},
                    new String[]{"redstone", "lapis_lazuli", "glowstone", "ender_pearl", "experience_bottle"},
                    new int[]{1, 1, 1, 5, 3})),
            Map.entry(VillagerProfession.FARMER, catalog(
                    new String[]{"wheat", "potato", "carrot", "pumpkin", "melon"},
                    new int[]{20, 26, 22, 6, 4},
                    new String[]{"bread", "pumpkin_pie", "cookie", "golden_carrot", "golden_apple"},
                    new int[]{1, 1, 18, 3, 6})),
            Map.entry(VillagerProfession.FISHERMAN, catalog(
                    new String[]{"string", "coal", "cod", "salmon", "tropical_fish"},
                    new int[]{20, 10, 6, 6, 6},
                    new String[]{"cooked_cod", "cooked_salmon", "cod_bucket", "fishing_rod", "oak_boat"},
                    new int[]{1, 1, 3, 7, 1})),
            Map.entry(VillagerProfession.FLETCHER, catalog(
                    new String[]{"stick", "flint", "string", "feather", "tripwire_hook"},
                    new int[]{32, 26, 14, 24, 8},
                    new String[]{"arrow", "bow", "crossbow", "tipped_arrow", "spectral_arrow"},
                    new int[]{1, 2, 3, 2, 2})),
            Map.entry(VillagerProfession.LEATHERWORKER, catalog(
                    new String[]{"leather", "flint", "rabbit_hide", "leather", "turtle_scute"},
                    new int[]{6, 26, 9, 6, 4},
                    new String[]{"leather_leggings", "leather_chestplate", "leather_horse_armor", "saddle", "leather_boots"},
                    new int[]{3, 7, 6, 6, 4})),
            Map.entry(VillagerProfession.LIBRARIAN, catalog(
                    new String[]{"paper", "book", "ink_sac", "book", "written_book"},
                    new int[]{24, 4, 5, 4, 1},
                    new String[]{"bookshelf", "lantern", "clock", "compass", "enchanted_book"},
                    new int[]{9, 1, 5, 4, 15})),
            Map.entry(VillagerProfession.MASON, catalog(
                    new String[]{"clay_ball", "stone", "granite", "andesite", "quartz"},
                    new int[]{10, 20, 16, 16, 12},
                    new String[]{"brick", "polished_granite", "terracotta", "orange_glazed_terracotta", "quartz_block"},
                    new int[]{1, 1, 1, 1, 1})),
            Map.entry(VillagerProfession.SHEPHERD, catalog(
                    new String[]{"white_wool", "black_wool", "gray_wool", "brown_wool", "dandelion"},
                    new int[]{18, 18, 18, 18, 3},
                    new String[]{"shears", "white_carpet", "white_wool", "white_bed", "painting"},
                    new int[]{3, 1, 1, 3, 2})),
            Map.entry(VillagerProfession.TOOLSMITH, catalog(
                    new String[]{"coal", "iron_ingot", "flint", "diamond", "iron_ingot"},
                    new int[]{15, 4, 30, 1, 4},
                    new String[]{"stone_pickaxe", "iron_pickaxe", "iron_axe", "diamond_pickaxe", "diamond_axe"},
                    new int[]{1, 1, 1, 13, 11})),
            Map.entry(VillagerProfession.WEAPONSMITH, catalog(
                    new String[]{"coal", "iron_ingot", "flint", "diamond", "iron_ingot"},
                    new int[]{15, 4, 24, 1, 4},
                    new String[]{"iron_axe", "iron_sword", "bell", "diamond_axe", "diamond_sword"},
                    new int[]{1, 1, 36, 12, 14})));

    private static final String[] TRADER_STOCK = {
            "oak_sapling", "spruce_sapling", "birch_sapling", "jungle_sapling", "acacia_sapling",
            "dark_oak_sapling", "mangrove_propagule", "cherry_sapling", "blue_ice", "packed_ice",
            "slime_ball", "lily_pad", "cactus", "sugar_cane", "sea_pickle", "glowstone"
    };

    private TradeCatalog() {
    }

    static List<TradeOffer> villager(VillagerProfession profession, RandomGenerator random) {
        Catalog catalog = VILLAGER.get(profession);
        if (catalog == null) {
            return List.of();
        }
        List<TradeOffer> offers = new ArrayList<>(10);
        for (int level = 1; level <= 5; level++) {
            int index = level - 1;
            int uses = level == 5 ? 3 : 16;
            int experience = switch (level) {
                case 1 -> 2;
                case 2 -> 5;
                case 3 -> 10;
                case 4 -> 15;
                default -> 30;
            };
            offers.add(new TradeOffer(
                    item(catalog.buyItems()[index], catalog.buyAmounts()[index]), ItemStack.AIR, item("emerald", 1),
                    0, uses, experience, level, true, 0.05f, 0, 0));
            int emeralds = Math.max(1, catalog.sellPrices()[index] + random.nextInt(3));
            offers.add(new TradeOffer(
                    item("emerald", emeralds), ItemStack.AIR, item(catalog.sellItems()[index], 1),
                    0, uses, experience, level, true, 0.05f, 0, 0));
        }
        return List.copyOf(offers);
    }

    static List<TradeOffer> villager(VillagerProfession profession, String variant, RandomGenerator random,
                                     TradeRebalanceCatalog rebalanced) {
        return rebalanced != null && rebalanced.supports(profession)
                ? rebalanced.villager(profession, variant, random) : villager(profession, random);
    }

    static List<TradeOffer> wanderingTrader(RandomGenerator random) {
        List<TradeOffer> offers = new ArrayList<>(6);
        java.util.Set<Integer> chosen = new java.util.HashSet<>();
        while (chosen.size() < 6) {
            chosen.add(random.nextInt(TRADER_STOCK.length));
        }
        for (int index : chosen) {
            int price = random.nextInt(1, 6);
            offers.add(new TradeOffer(
                    item("emerald", price), ItemStack.AIR, item(TRADER_STOCK[index], random.nextInt(1, 4)),
                    0, 12, 0, 1, false, 0, 0, 0));
        }
        return List.copyOf(offers);
    }

    private static Catalog catalog(String[] buyItems, int[] buyAmounts, String[] sellItems, int[] sellPrices) {
        return new Catalog(buyItems, buyAmounts, sellItems, sellPrices);
    }

    private static ItemStack item(String type, int amount) {
        return ItemStack.of(type, amount);
    }

    private record Catalog(String[] buyItems, int[] buyAmounts, String[] sellItems, int[] sellPrices) {
    }
}
