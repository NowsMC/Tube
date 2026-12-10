package space.nows.tube.server.mob.trade;

import net.minestom.server.MinecraftServer;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.entity.EntityType;
import net.minestom.server.event.EventDispatcher;
import net.minestom.server.event.inventory.InventoryPreClickEvent;
import net.minestom.server.inventory.Inventory;
import net.minestom.server.inventory.click.Click;
import net.minestom.testing.Env;
import net.minestom.testing.EnvTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import space.nows.tube.api.entity.mob.VillagerProfession;
import space.nows.tube.api.entity.mob.trade.TradeOffer;
import space.nows.tube.api.event.entity.MerchantTradeEvent;
import space.nows.tube.api.inventory.ItemStack;
import space.nows.tube.server.access.PermissionService;
import space.nows.tube.server.event.DefaultEventBus;
import space.nows.tube.server.mob.Creature;
import space.nows.tube.server.mob.CreatureKinds;
import space.nows.tube.server.player.MinestomPlayer;
import space.nows.tube.server.player.PlayerService;
import space.nows.tube.server.world.MinestomWorld;
import space.nows.tube.server.world.WorldService;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

@EnvTest
class MerchantTradesTest {

    @TempDir
    Path directory;

    @Test
    void selectedOfferConsumesCostsAndDeliversResult(Env env) {
        Fixture fixture = fixture(env);
        TradeOffer offer = new TradeOffer(ItemStack.of("emerald"), ItemStack.of("bread"), ItemStack.of("diamond", 2),
                0, 4, 2, 1, true, 0.05f, 0, 0);
        fixture.merchant.setOffers(List.of(offer));
        fixture.player.inventory().add(ItemStack.of("emerald", 2));
        fixture.player.inventory().add(ItemStack.of("bread", 2));

        assertTrue(fixture.merchant.openTrade(fixture.player));
        var inventory = assertInstanceOf(space.nows.tube.api.inventory.MerchantInventory.class,
                fixture.player.openedInventory().orElseThrow());
        assertTrue(inventory.select(offer));
        assertEquals("minecraft:diamond", inventory.item(2).type());

        InventoryPreClickEvent click = new InventoryPreClickEvent(
                fixture.player.handle().getOpenInventory(),
                fixture.player.handle(), new Click.Left(2));
        EventDispatcher.call(click);

        assertTrue(click.isCancelled());
        assertEquals(1, fixture.merchant.offers().getFirst().uses());
        assertEquals("minecraft:diamond", inventory.item(2).type());
        assertEquals(2, cursor(fixture.player).amount());
        assertTrue(fixture.player.inventory().item(0).isAir());
        assertTrue(fixture.player.inventory().item(1).isAir());

        EventDispatcher.call(new InventoryPreClickEvent(fixture.player.handle().getOpenInventory(),
                fixture.player.handle(), new Click.Left(2)));

        assertEquals(2, fixture.merchant.offers().getFirst().uses());
        assertEquals(4, cursor(fixture.player).amount());
        assertTrue(inventory.item(2).isAir());
    }

    @Test
    void cancelledTradeDoesNotConsumeInputsOrIncreaseUses(Env env) {
        Fixture fixture = fixture(env);
        TradeOffer offer = new TradeOffer(ItemStack.of("emerald"), ItemStack.of("bread"));
        fixture.merchant.setOffers(List.of(offer));
        fixture.player.inventory().add(ItemStack.of("emerald"));
        fixture.events.subscribe(MerchantTradeEvent.class, event -> event.setCancelled(true));

        assertTrue(fixture.merchant.openTrade(fixture.player));
        var inventory = assertInstanceOf(space.nows.tube.api.inventory.MerchantInventory.class,
                fixture.player.openedInventory().orElseThrow());
        assertTrue(inventory.select(offer));
        EventDispatcher.call(new InventoryPreClickEvent(
                fixture.player.handle().getOpenInventory(),
                fixture.player.handle(), new Click.Left(2)));

        assertEquals(0, fixture.merchant.offers().getFirst().uses());
        assertEquals("minecraft:emerald", inventory.item(0).type());
        assertTrue(cursor(fixture.player).isAir());
        assertFalse(inventory.item(2).isAir());
    }

    @Test
    void closingTradeReturnsUnusedInput(Env env) {
        Fixture fixture = fixture(env);
        TradeOffer offer = new TradeOffer(ItemStack.of("emerald"), ItemStack.of("bread"));
        fixture.merchant.setOffers(List.of(offer));
        fixture.player.inventory().add(ItemStack.of("emerald"));

        assertTrue(fixture.merchant.openTrade(fixture.player));
        var inventory = assertInstanceOf(space.nows.tube.api.inventory.MerchantInventory.class,
                fixture.player.openedInventory().orElseThrow());
        assertTrue(inventory.select(offer));
        assertTrue(fixture.player.inventory().item(0).isAir());

        fixture.merchant.closeTrade();

        assertFalse(fixture.merchant.isTrading());
        assertEquals("minecraft:emerald", fixture.player.inventory().item(0).type());
    }

    private Fixture fixture(Env env) {
        DefaultEventBus events = new DefaultEventBus();
        WorldService worlds = new WorldService(directory, "main");
        PlayerService players = new PlayerService(worlds, new PermissionService(directory));
        MinestomPlayer player = players.wrap(env.createPlayer(((MinestomWorld) worlds.defaultWorld()).instance(), new Pos(0, 42, 0)));
        MerchantTrades trades = new MerchantTrades(events, worlds);
        trades.install(MinecraftServer.getGlobalEventHandler());
        Creature creature = new Creature(CreatureKinds.of(EntityType.VILLAGER).orElseThrow());
        CreatureKinds.spawn(creature, ((MinestomWorld) worlds.defaultWorld()).instance(), new Pos(2, 42, 0)).join();
        var merchant = (space.nows.tube.api.entity.mob.Villager) worlds.wrap(creature);
        merchant.setProfession(VillagerProfession.FARMER);
        return new Fixture(events, player, merchant);
    }

    private static net.minestom.server.item.ItemStack cursor(MinestomPlayer player) {
        return ((Inventory) player.handle().getOpenInventory()).getCursorItem(player.handle());
    }

    private record Fixture(DefaultEventBus events, MinestomPlayer player,
                          space.nows.tube.api.entity.mob.Villager merchant) {
    }
}
