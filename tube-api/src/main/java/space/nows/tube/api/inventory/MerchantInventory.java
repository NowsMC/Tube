package space.nows.tube.api.inventory;

import space.nows.tube.api.entity.mob.Merchant;
import space.nows.tube.api.entity.mob.trade.TradeOffer;

import java.util.List;
import java.util.Optional;

public interface MerchantInventory extends Inventory {

    Merchant merchant();

    List<TradeOffer> offers();

    Optional<TradeOffer> selectedOffer();

    boolean select(TradeOffer offer);
}
