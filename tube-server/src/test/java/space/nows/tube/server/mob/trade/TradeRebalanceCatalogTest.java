package space.nows.tube.server.mob.trade;

import net.minestom.server.Auth;
import net.minestom.server.MinecraftServer;
import net.minestom.server.component.DataComponents;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import space.nows.tube.api.entity.mob.VillagerProfession;
import space.nows.tube.api.entity.mob.trade.TradeOffer;
import space.nows.tube.server.inventory.ItemMapper;
import space.nows.tube.server.vanilla.MojangServerJar;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.List;
import java.util.Random;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class TradeRebalanceCatalogTest {

    @TempDir
    Path directory;

    @BeforeAll
    static void initMinestom() {
        MinecraftServer.init(new Auth.Offline());
    }

    @Test
    void selectsOffersByProfessionLevelAndVillagerVariant() throws IOException {
        Path file = directory.resolve("trade-rebalance.zip");
        try (ZipOutputStream zip = new ZipOutputStream(java.nio.file.Files.newOutputStream(file))) {
            trade(zip, "armorer/1/plains_one", "minecraft:iron_ingot", "minecraft:iron_helmet",
                    "plains");
            trade(zip, "armorer/1/plains_two", "minecraft:coal", "minecraft:iron_boots",
                    "plains");
            trade(zip, "armorer/1/desert", "minecraft:gold_ingot", "minecraft:iron_chestplate",
                    "desert");
            entry(zip, "data/minecraft/tags/villager_trade/armorer/level_1.json", """
                    {"replace":true,"values":["minecraft:armorer/1/plains_one",
                    "minecraft:armorer/1/plains_two","minecraft:armorer/1/desert"]}
                    """);
        }

        TradeRebalanceCatalog catalog = TradeRebalanceCatalog.read(file);
        List<TradeOffer> offers = catalog.villager(VillagerProfession.ARMORER, "plains", new Random(2));

        assertEquals(2, offers.size());
        assertEquals(2, offers.stream().filter(offer -> offer.requiredLevel() == 1).count());
        org.junit.jupiter.api.Assertions.assertTrue(offers.stream().allMatch(offer ->
                List.of("minecraft:iron_helmet", "minecraft:iron_boots").contains(offer.result().type())));
    }

    @Test
    void loadsMinecraft262TradeRebalanceDataWhenJarIsConfigured() throws Exception {
        String configuredJar = System.getProperty("tube.tradeRebalanceJar");
        assumeTrue(configuredJar != null && java.nio.file.Files.isRegularFile(Path.of(configuredJar)));
        Path extracted = directory.resolve("trade-rebalance.zip");
        Path vanilla = directory.resolve("vanilla-trades.zip");
        Path enchantmentTags = directory.resolve("enchantment-tags.zip");
        MojangServerJar.extract(Path.of(configuredJar), "26.2",
                "data/minecraft/datapacks/trade_rebalance/", extracted);
        MojangServerJar.extract(Path.of(configuredJar), "26.2",
                "data/minecraft/villager_trade/", vanilla);
        MojangServerJar.extract(Path.of(configuredJar), "26.2",
                "data/minecraft/tags/enchantment/", enchantmentTags);

        TradeRebalanceCatalog catalog = TradeRebalanceCatalog.read(extracted, vanilla, enchantmentTags);

        assertTrue(catalog.supports(VillagerProfession.ARMORER));
        assertTrue(catalog.supports(VillagerProfession.LIBRARIAN));
        assertEquals(10, catalog.villager(VillagerProfession.ARMORER, "plains", new Random(1)).size());
        List<TradeOffer> librarianOffers = catalog.villager(VillagerProfession.LIBRARIAN, "plains", new Random(1));
        assertEquals(10, librarianOffers.size());
        assertEquals(2, librarianOffers.stream().filter(offer -> offer.requiredLevel() == 5).count());
        List<TradeOffer> enchantedBooks = new java.util.ArrayList<>(librarianOffers.stream()
                .filter(offer -> offer.result().type().equals("minecraft:enchanted_book")).toList());
        for (int seed = 2; seed < 20 && enchantedBooks.isEmpty(); seed++) {
            enchantedBooks.addAll(catalog.villager(VillagerProfession.LIBRARIAN, "plains", new Random(seed)).stream()
                    .filter(offer -> offer.result().type().equals("minecraft:enchanted_book")).toList());
        }
        assertFalse(enchantedBooks.isEmpty());
        TradeOffer enchantedBook = enchantedBooks.getFirst();
        assertFalse(enchantedBook.result().enchantments().isEmpty());
        assertTrue(enchantedBook.firstCost().amount() > 0 && enchantedBook.firstCost().amount() <= 64);
        assertFalse(ItemMapper.toMinestom(enchantedBook.result())
                .get(DataComponents.STORED_ENCHANTMENTS).enchantments().isEmpty());
    }

    private static void trade(ZipOutputStream zip, String id, String cost, String result, String variant)
            throws IOException {
        entry(zip, "data/minecraft/villager_trade/" + id + ".json", """
                {
                  "wants":{"id":"%s","count":2},
                  "gives":{"id":"%s"},
                  "max_uses":12,
                  "reputation_discount":0.05,
                  "merchant_predicate":{"predicate":{"minecraft:villager/variant":"minecraft:%s"}}
                }
                """.formatted(cost, result, variant));
    }

    private static void entry(ZipOutputStream zip, String name, String content) throws IOException {
        zip.putNextEntry(new ZipEntry(name));
        zip.write(content.getBytes(StandardCharsets.UTF_8));
        zip.closeEntry();
    }
}
