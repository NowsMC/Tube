package space.nows.tube.server.mob.trade;

import net.minestom.server.item.Material;
import org.junit.jupiter.api.Test;
import space.nows.tube.api.entity.mob.VillagerProfession;
import space.nows.tube.api.entity.mob.trade.TradeOffer;
import space.nows.tube.api.inventory.ItemStack;

import java.util.List;
import java.util.Random;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MerchantDataTest {

    @Test
    void priceAdjustmentCombinesDemandSpecialPriceAndReputation() {
        TradeOffer offer = new TradeOffer(ItemStack.of("emerald", 5), ItemStack.AIR,
                ItemStack.of("bread"), 0, 10, 1, 1, true, 0.1f, 3, -2);

        assertEquals(3, offer.adjustedFirstCost(-1).amount());
    }

    @Test
    void restockResetsUsesAndIsLimitedToTwoSeparatedRestocksPerDay() {
        MerchantData data = new MerchantData();
        data.setOffers(List.of(new TradeOffer(ItemStack.of("emerald"), ItemStack.AIR, ItemStack.of("bread"),
                2, 10, 1, 1, true, 0.05f, 4, 0)));
        AtomicInteger refreshes = new AtomicInteger();
        data.setRefreshAction(refreshes::incrementAndGet);

        assertTrue(data.restock(0, 1000));
        TradeOffer restocked = data.offers().getFirst();
        assertEquals(0, restocked.uses());
        assertEquals(-2, restocked.demand());
        assertFalse(data.restock(0, 1001));
        assertTrue(data.restock(0, 7000));
        assertFalse(data.restock(0, 13000));
        assertTrue(data.restock(1, 24000));
        assertEquals(3, refreshes.get());
    }

    @Test
    void generatedOfferItemsExistInTheCurrentRegistry() {
        for (VillagerProfession profession : VillagerProfession.values()) {
            for (TradeOffer offer : TradeCatalog.villager(profession, new Random(1))) {
                assertItemExists(offer.firstCost());
                if (offer.hasSecondCost()) {
                    assertItemExists(offer.secondCost());
                }
                assertItemExists(offer.result());
            }
        }
        for (TradeOffer offer : TradeCatalog.wanderingTrader(new Random(1))) {
            assertItemExists(offer.firstCost());
            assertItemExists(offer.result());
        }
    }

    @Test
    void experienceAdvancesMerchantLevelsAtGameThresholds() {
        MerchantData data = new MerchantData();

        data.setExperience(10);
        assertEquals(2, data.level());
        data.setExperience(70);
        assertEquals(3, data.level());
        data.setExperience(150);
        assertEquals(4, data.level());
        data.setExperience(250);
        assertEquals(5, data.level());
    }

    private static void assertItemExists(ItemStack item) {
        assertNotNull(Material.fromKey(item.type()), item.type());
    }
}
