package space.nows.tube.server.mob.trade;

import net.kyori.adventure.text.Component;
import net.minestom.server.entity.EntityType;
import net.minestom.server.entity.Player;
import net.minestom.server.entity.VillagerProfession;
import net.minestom.server.entity.metadata.villager.VillagerMeta;
import net.minestom.server.event.GlobalEventHandler;
import net.minestom.server.event.inventory.InventoryCloseEvent;
import net.minestom.server.event.inventory.InventoryItemChangeEvent;
import net.minestom.server.event.inventory.InventoryPreClickEvent;
import net.minestom.server.event.player.PlayerEntityInteractEvent;
import net.minestom.server.event.player.PlayerPacketEvent;
import net.minestom.server.inventory.Inventory;
import net.minestom.server.inventory.InventoryType;
import net.minestom.server.inventory.click.Click;
import net.minestom.server.item.ItemStack;
import net.minestom.server.network.packet.client.play.ClientSelectTradePacket;
import net.minestom.server.network.packet.server.play.TradeListPacket;
import net.minestom.server.tag.Tag;
import space.nows.tube.api.entity.mob.Merchant;
import space.nows.tube.api.entity.mob.trade.TradeOffer;
import space.nows.tube.api.event.EventBus;
import space.nows.tube.api.event.entity.MerchantTradeEvent;
import space.nows.tube.server.inventory.ItemMapper;
import space.nows.tube.server.mob.Creature;
import space.nows.tube.server.player.PlayerAdapter;
import space.nows.tube.server.world.WorldService;

import java.util.ArrayList;
import java.util.List;
import java.util.random.RandomGenerator;

public final class MerchantTrades {

    private static final Tag<TradeSession> SESSION = Tag.Transient("tube:merchant_trade_session");
    private static final int INPUT_FIRST = 0;
    private static final int INPUT_SECOND = 1;
    private static final int OUTPUT = 2;
    private static final int PLAYER_STORAGE_SIZE = 36;

    private final EventBus events;
    private final WorldService worlds;
    private final TradeRebalanceCatalog rebalancedTrades;

    public MerchantTrades(EventBus events, WorldService worlds) {
        this(events, worlds, null);
    }

    public MerchantTrades(EventBus events, WorldService worlds, TradeRebalanceCatalog rebalancedTrades) {
        this.events = events;
        this.worlds = worlds;
        this.rebalancedTrades = rebalancedTrades;
        worlds.attachMerchantTrades(this);
    }

    public void install(GlobalEventHandler handler) {
        handler.addListener(PlayerEntityInteractEvent.class, this::interact);
        handler.addListener(PlayerPacketEvent.class, this::packet);
        handler.addListener(InventoryItemChangeEvent.class, this::itemChanged);
        handler.addListener(InventoryPreClickEvent.class, this::click);
        handler.addListener(InventoryCloseEvent.class, this::close);
    }

    public boolean openTrade(Creature merchant, space.nows.tube.api.entity.player.Player player) {
        if (!(player instanceof PlayerAdapter wrapped)) {
            throw new IllegalArgumentException("Player is not managed by Tube");
        }
        Player handle = wrapped.handle();
        if (!canTrade(merchant) || merchant.getInstance() != handle.getInstance()) {
            return false;
        }
        MerchantData data = merchant.merchantData();
        ensureOffers(merchant);
        if (visibleOffers(merchant).isEmpty()) {
            return false;
        }
        TradeSession existing = data.session();
        if (existing != null) {
            if (existing.player() == handle) {
                return true;
            }
            existing.player().closeInventory();
        }

        Inventory inventory = new Inventory(InventoryType.MERCHANT, Component.translatable("merchant.trading"));
        TradeSession session = new TradeSession(merchant, handle, inventory);
        inventory.setTag(SESSION, session);
        data.setSession(session);
        if (!handle.openInventory(inventory)) {
            data.setSession(null);
            return false;
        }
        sendOffers(session);
        handle.swingMainHand();
        return true;
    }

    public void refresh(Creature merchant) {
        ensureOffers(merchant);
        TradeSession session = merchant.merchantData().session();
        if (session == null) {
            return;
        }
        sendOffers(session);
        updateOutput(session);
    }

    private void interact(PlayerEntityInteractEvent event) {
        if (event.getHand() != net.minestom.server.entity.PlayerHand.MAIN || !(event.getTarget() instanceof Creature creature)
                || !isMerchant(creature) || !canTrade(creature)) {
            return;
        }
        space.nows.tube.api.entity.player.Player player = (space.nows.tube.api.entity.player.Player) worlds.wrap(event.getPlayer());
        openTrade(creature, player);
    }

    private void packet(PlayerPacketEvent event) {
        if (!(event.getPacket() instanceof ClientSelectTradePacket selected)) {
            return;
        }
        TradeSession session = sessionOf(event.getPlayer().getOpenInventory());
        if (session == null || session.player() != event.getPlayer()) {
            return;
        }
        event.setCancelled(true);
        List<IndexedOffer> offers = visibleOffers(session.merchant());
        if (selected.selectedSlot() < 0 || selected.selectedSlot() >= offers.size()) {
            return;
        }
        session.setSelectedOffer(selected.selectedSlot());
        autoFill(session, offers.get(selected.selectedSlot()).offer());
        updateOutput(session);
    }

    private void itemChanged(InventoryItemChangeEvent event) {
        TradeSession session = sessionOf(event.getInventory());
        if (session != null && (event.getSlot() == INPUT_FIRST || event.getSlot() == INPUT_SECOND)) {
            updateOutput(session);
        }
    }

    private void click(InventoryPreClickEvent event) {
        TradeSession session = sessionOf(event.getInventory());
        if (session == null || event.getSlot() != OUTPUT || event.isCancelled()) {
            return;
        }
        event.setCancelled(true);
        Click click = event.getClick();
        switch (click) {
            case Click.Left ignored -> tradeOnce(session, Destination.CURSOR, -1);
            case Click.Right ignored -> tradeOnce(session, Destination.CURSOR, -1);
            case Click.LeftShift ignored -> {
                for (int i = 0; i < 64 && tradeOnce(session, Destination.INVENTORY, -1); i++) {
                }
            }
            case Click.RightShift ignored -> {
                for (int i = 0; i < 64 && tradeOnce(session, Destination.INVENTORY, -1); i++) {
                }
            }
            case Click.HotbarSwap swap -> tradeOnce(session, Destination.HOTBAR, swap.hotbarSlot());
            case Click.DropSlot ignored -> tradeOnce(session, Destination.DROP, -1);
            default -> {
            }
        }
        sendOffers(session);
        updateOutput(session);
    }

    private void close(InventoryCloseEvent event) {
        TradeSession session = sessionOf(event.getInventory());
        if (session == null) {
            return;
        }
        returnInputs(session);
        MerchantData data = session.merchant().merchantData();
        if (data.session() == session) {
            data.setSession(null);
        }
    }

    private void updateOutput(TradeSession session) {
        List<IndexedOffer> offers = visibleOffers(session.merchant());
        int selected = session.selectedOffer();
        ItemStack result = ItemStack.AIR;
        if (selected >= 0 && selected < offers.size()) {
            TradeOffer offer = offers.get(selected).offer();
            if (!offer.exhausted() && inputsMatch(session, offer)) {
                result = ItemMapper.toMinestom(offer.result());
            }
        }
        session.inventory().setItemStack(OUTPUT, result);
    }

    private void autoFill(TradeSession session, TradeOffer offer) {
        returnInputs(session);
        Player player = session.player();
        ItemStack[] contents = player.getInventory().getItemStacks().clone();
        ItemStack firstCost = adjustedFirstCost(session, offer);
        ItemStack firstInput = removeCost(contents, firstCost);
        ItemStack secondInput = offer.hasSecondCost()
                ? removeCost(contents, ItemMapper.toMinestom(offer.secondCost())) : ItemStack.AIR;
        if (firstInput == null || offer.hasSecondCost() && secondInput == null) {
            return;
        }
        for (int i = 0; i < contents.length; i++) {
            player.getInventory().setItemStack(i, contents[i]);
        }
        session.inventory().setItemStack(INPUT_FIRST, firstInput);
        session.inventory().setItemStack(INPUT_SECOND, secondInput);
    }

    private static ItemStack removeCost(ItemStack[] contents, ItemStack cost) {
        int available = 0;
        for (int slot = 0; slot < PLAYER_STORAGE_SIZE; slot++) {
            ItemStack item = contents[slot];
            if (!item.isAir() && item.isSimilar(cost)) {
                available += item.amount();
            }
        }
        if (available < cost.amount()) {
            return null;
        }
        int remaining = cost.amount();
        for (int slot = 0; slot < PLAYER_STORAGE_SIZE && remaining > 0; slot++) {
            ItemStack item = contents[slot];
            if (item.isAir() || !item.isSimilar(cost)) {
                continue;
            }
            int taken = Math.min(remaining, item.amount());
            contents[slot] = item.consume(taken);
            remaining -= taken;
        }
        return cost;
    }

    private boolean tradeOnce(TradeSession session, Destination destination, int hotbarSlot) {
        List<IndexedOffer> offers = visibleOffers(session.merchant());
        int selected = session.selectedOffer();
        if (selected < 0 || selected >= offers.size()) {
            return false;
        }
        IndexedOffer indexed = offers.get(selected);
        TradeOffer offer = indexed.offer();
        if (offer.exhausted() || !inputsMatch(session, offer)) {
            return false;
        }
        Merchant apiMerchant = (Merchant) worlds.wrap(session.merchant());
        MerchantTradeEvent tradeEvent = events.post(new MerchantTradeEvent(
                (space.nows.tube.api.entity.player.Player) worlds.wrap(session.player()),
                apiMerchant, offer, offer.result()));
        if (tradeEvent.isCancelled() || tradeEvent.result().isAir()) {
            return false;
        }
        ItemStack result = ItemMapper.toMinestom(tradeEvent.result());
        if (!canDeliver(session, result, destination, hotbarSlot)) {
            return false;
        }
        synchronized (session.merchant().merchantData()) {
            List<TradeOffer> currentOffers = session.merchant().merchantData().offers();
            if (indexed.index() >= currentOffers.size() || !currentOffers.get(indexed.index()).equals(offer)
                    || !inputsMatch(session, offer)) {
                return false;
            }
            if (!deliver(session, result, destination, hotbarSlot)) {
                return false;
            }
            consumeInputs(session, offer);
            List<TradeOffer> updated = new ArrayList<>(currentOffers);
            TradeOffer updatedOffer = offer.withUses(offer.uses() + 1);
            updated.set(indexed.index(), updatedOffer);
            session.merchant().merchantData().setOffers(updated);
            session.merchant().merchantData().increaseReputation(session.player().getUuid(), 1);
            if (offer.rewardsExperience()) {
                session.merchant().merchantData().addExperience(offer.experience());
            }
            if (!updatedOffer.exhausted()) {
                autoFill(session, updatedOffer);
            }
        }
        refresh(session.merchant());
        return true;
    }

    private boolean canDeliver(TradeSession session, ItemStack result, Destination destination, int hotbarSlot) {
        return switch (destination) {
            case INVENTORY -> canFit(session.player().getInventory().getItemStacks(), result);
            case CURSOR -> {
                ItemStack cursor = session.inventory().getCursorItem(session.player());
                yield cursor.isAir() || cursor.isSimilar(result) && cursor.amount() + result.amount() <= cursor.maxStackSize();
            }
            case HOTBAR -> {
                if (hotbarSlot < 0 || hotbarSlot > 8) {
                    yield false;
                }
                ItemStack item = session.player().getInventory().getItemStack(hotbarSlot);
                yield item.isAir() || item.isSimilar(result) && item.amount() + result.amount() <= item.maxStackSize();
            }
            case DROP -> true;
        };
    }

    private static boolean canFit(ItemStack[] contents, ItemStack result) {
        int remaining = result.amount();
        for (int slot = 0; slot < PLAYER_STORAGE_SIZE && remaining > 0; slot++) {
            ItemStack item = contents[slot];
            if (item.isAir()) {
                remaining -= result.maxStackSize();
            } else if (item.isSimilar(result)) {
                remaining -= Math.max(0, item.maxStackSize() - item.amount());
            }
        }
        return remaining <= 0;
    }

    private boolean deliver(TradeSession session, ItemStack result, Destination destination, int hotbarSlot) {
        Player player = session.player();
        return switch (destination) {
            case INVENTORY -> player.getInventory().addItemStack(result);
            case CURSOR -> {
                ItemStack cursor = session.inventory().getCursorItem(player);
                session.inventory().setCursorItem(player, cursor.isAir() ? result : cursor.withAmount(cursor.amount() + result.amount()));
                yield true;
            }
            case HOTBAR -> {
                ItemStack item = player.getInventory().getItemStack(hotbarSlot);
                player.getInventory().setItemStack(hotbarSlot, item.isAir() ? result : item.withAmount(item.amount() + result.amount()));
                yield true;
            }
            case DROP -> player.dropItem(result);
        };
    }

    private void consumeInputs(TradeSession session, TradeOffer offer) {
        ItemStack firstCost = adjustedFirstCost(session, offer);
        ItemStack first = session.inventory().getItemStack(INPUT_FIRST);
        session.inventory().setItemStack(INPUT_FIRST, first.consume(firstCost.amount()));
        if (offer.hasSecondCost()) {
            ItemStack second = session.inventory().getItemStack(INPUT_SECOND);
            session.inventory().setItemStack(INPUT_SECOND, second.consume(offer.secondCost().amount()));
        }
    }

    private boolean inputsMatch(TradeSession session, TradeOffer offer) {
        ItemStack first = session.inventory().getItemStack(INPUT_FIRST);
        ItemStack second = session.inventory().getItemStack(INPUT_SECOND);
        ItemStack firstCost = adjustedFirstCost(session, offer);
        ItemStack secondCost = offer.hasSecondCost() ? ItemMapper.toMinestom(offer.secondCost()) : ItemStack.AIR;
        return matches(first, firstCost) && (secondCost.isAir() ? second.isAir() : matches(second, secondCost));
    }

    private ItemStack adjustedFirstCost(TradeSession session, TradeOffer offer) {
        int reputation = offer.ignoreDiscounts() ? 0 : session.merchant().merchantData().reputation(session.player().getUuid());
        return ItemMapper.toMinestom(offer.adjustedFirstCost(-reputation));
    }

    private void returnInputs(TradeSession session) {
        for (int slot = INPUT_FIRST; slot <= INPUT_SECOND; slot++) {
            ItemStack input = session.inventory().getItemStack(slot);
            if (input.isAir()) {
                continue;
            }
            session.inventory().setItemStack(slot, ItemStack.AIR);
            if (!session.player().getInventory().addItemStack(input) && !session.player().dropItem(input)) {
                throw new IllegalStateException("Could not return merchant input to player " + session.player().getUuid());
            }
        }
    }

    private void sendOffers(TradeSession session) {
        List<TradeListPacket.Trade> trades = visibleOffers(session.merchant()).stream()
                .map(indexed -> packetTrade(session, indexed.offer()))
                .toList();
        Creature merchant = session.merchant();
        MerchantData data = merchant.merchantData();
        session.player().sendPacket(new TradeListPacket(session.inventory().getWindowId(), trades,
                data.level(), data.experience(), merchant.getEntityType() == EntityType.VILLAGER,
                merchant.getEntityType() == EntityType.VILLAGER));
    }

    private TradeListPacket.Trade packetTrade(TradeSession session, TradeOffer offer) {
        ItemStack first = ItemMapper.toMinestom(offer.firstCost());
        ItemStack second = offer.hasSecondCost() ? ItemMapper.toMinestom(offer.secondCost()) : ItemStack.AIR;
        ItemStack result = ItemMapper.toMinestom(offer.result());
        int reputation = offer.ignoreDiscounts() ? 0 : session.merchant().merchantData().reputation(session.player().getUuid());
        int specialPrice = offer.specialPrice() - reputation;
        return new TradeListPacket.Trade(new TradeListPacket.ItemCost(first), result,
                second.isAir() ? null : new TradeListPacket.ItemCost(second), offer.exhausted(),
                offer.uses(), offer.maxUses(), offer.rewardsExperience() ? offer.experience() : 0,
                specialPrice, offer.priceMultiplier(), offer.demand());
    }

    private List<IndexedOffer> visibleOffers(Creature merchant) {
        List<TradeOffer> offers = merchant.merchantData().offers();
        int level = merchant.merchantData().level();
        List<IndexedOffer> visible = new ArrayList<>();
        for (int i = 0; i < offers.size(); i++) {
            TradeOffer offer = offers.get(i);
            if (offer.requiredLevel() <= level) {
                visible.add(new IndexedOffer(i, offer));
            }
        }
        return visible;
    }

    private void ensureOffers(Creature merchant) {
        MerchantData data = merchant.merchantData();
        data.setRefreshAction(() -> refresh(merchant));
        if (data.offersInitialized()) {
            return;
        }
        List<TradeOffer> offers;
        if (merchant.getEntityType() == EntityType.WANDERING_TRADER) {
            offers = TradeCatalog.wanderingTrader(merchant.random());
        } else if (merchant.getEntityMeta() instanceof VillagerMeta meta) {
            String professionKey = meta.getVillagerData().profession().key().value();
            space.nows.tube.api.entity.mob.VillagerProfession profession =
                    space.nows.tube.api.entity.mob.VillagerProfession.fromKey(professionKey)
                            .orElseThrow(() -> new IllegalStateException("Unsupported villager profession: " + professionKey));
            String variant = meta.getVillagerData().type().key().value();
            offers = TradeCatalog.villager(profession, variant, merchant.random(), rebalancedTrades);
        } else {
            offers = List.of();
        }
        data.setGeneratedOffers(offers);
    }

    private static boolean matches(ItemStack present, ItemStack required) {
        return !present.isAir() && present.isSimilar(required) && present.amount() >= required.amount();
    }

    private boolean canTrade(Creature creature) {
        if (!isMerchant(creature) || creature.isBaby() || creature.isDead() || creature.isRemoved()) {
            return false;
        }
        if (creature.getEntityType() == EntityType.WANDERING_TRADER) {
            return true;
        }
        if (creature.getEntityMeta() instanceof VillagerMeta meta) {
            VillagerProfession profession = meta.getVillagerData().profession();
            return profession != VillagerProfession.NONE && profession != VillagerProfession.NITWIT;
        }
        return false;
    }

    private static boolean isMerchant(Creature creature) {
        EntityType type = creature.getEntityType();
        return type == EntityType.VILLAGER || type == EntityType.WANDERING_TRADER;
    }

    public static TradeSession sessionOf(net.minestom.server.inventory.AbstractInventory inventory) {
        return inventory == null ? null : inventory.getTag(SESSION);
    }

    public boolean selectOffer(TradeSession session, TradeOffer offer) {
        if (session.merchant().merchantData().session() != session) {
            return false;
        }
        List<IndexedOffer> offers = visibleOffers(session.merchant());
        for (int i = 0; i < offers.size(); i++) {
            if (offers.get(i).offer().equals(offer)) {
                session.setSelectedOffer(i);
                autoFill(session, offer);
                updateOutput(session);
                return true;
            }
        }
        return false;
    }

    private enum Destination {
        CURSOR,
        INVENTORY,
        HOTBAR,
        DROP
    }

    private record IndexedOffer(int index, TradeOffer offer) {
    }
}
