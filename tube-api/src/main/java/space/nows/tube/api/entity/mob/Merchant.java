package space.nows.tube.api.entity.mob;

import space.nows.tube.api.entity.mob.trade.TradeOffer;
import space.nows.tube.api.entity.player.Player;

import java.util.List;
import java.util.Optional;

public interface Merchant extends Mob {

    List<TradeOffer> offers();

    void setOffers(List<TradeOffer> offers);

    int level();

    void setLevel(int level);

    int experience();

    void setExperience(int experience);

    int reputation(Player player);

    void setReputation(Player player, int reputation);

    boolean isTrading();

    Optional<Player> tradingPlayer();

    boolean openTrade(Player player);

    void closeTrade();

    void restock();
}
