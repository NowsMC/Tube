package space.nows.tube.server.entity;

import space.nows.tube.api.entity.mob.Merchant;
import space.nows.tube.api.entity.mob.trade.TradeOffer;
import space.nows.tube.api.entity.player.Player;
import space.nows.tube.server.mob.Creature;
import space.nows.tube.server.mob.trade.TradeSession;
import space.nows.tube.server.world.WorldService;

import java.util.List;
import java.util.Optional;

public class MinestomMerchant extends MinestomMob implements Merchant {

    public MinestomMerchant(Creature creature, WorldService worlds) {
        super(creature, worlds);
    }

    @Override
    public List<TradeOffer> offers() {
        return creature.merchantData().offers();
    }

    @Override
    public void setOffers(List<TradeOffer> offers) {
        creature.merchantData().setOffers(offers);
        worlds.merchantTrades().refresh(creature);
    }

    @Override
    public int level() {
        return creature.merchantData().level();
    }

    @Override
    public void setLevel(int level) {
        creature.merchantData().setLevel(level);
        worlds.merchantTrades().refresh(creature);
    }

    @Override
    public int experience() {
        return creature.merchantData().experience();
    }

    @Override
    public void setExperience(int experience) {
        creature.merchantData().setExperience(experience);
        worlds.merchantTrades().refresh(creature);
    }

    @Override
    public int reputation(Player player) {
        return creature.merchantData().reputation(player.uuid());
    }

    @Override
    public void setReputation(Player player, int reputation) {
        creature.merchantData().setReputation(player.uuid(), reputation);
        worlds.merchantTrades().refresh(creature);
    }

    @Override
    public boolean isTrading() {
        return creature.merchantData().session() != null;
    }

    @Override
    public Optional<Player> tradingPlayer() {
        TradeSession session = creature.merchantData().session();
        return session == null ? Optional.empty() : Optional.of((Player) worlds.wrap(session.player()));
    }

    @Override
    public boolean openTrade(Player player) {
        return worlds.merchantTrades().openTrade(creature, player);
    }

    @Override
    public void closeTrade() {
        TradeSession session = creature.merchantData().session();
        if (session != null) {
            session.player().closeInventory();
        }
    }

    @Override
    public void restock() {
        creature.merchantData().restock();
        worlds.merchantTrades().refresh(creature);
    }
}
