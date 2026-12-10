package space.nows.tube.server.inventory;

import net.minestom.server.inventory.AbstractInventory;
import space.nows.tube.api.entity.mob.Merchant;
import space.nows.tube.api.entity.mob.trade.TradeOffer;
import space.nows.tube.api.inventory.MerchantInventory;
import space.nows.tube.server.mob.trade.MerchantTrades;
import space.nows.tube.server.mob.trade.TradeSession;
import space.nows.tube.server.world.WorldService;

import java.util.List;
import java.util.Optional;

public final class MinestomMerchantInventory extends MinestomInventory implements MerchantInventory {

    private final TradeSession session;
    private final WorldService worlds;

    public MinestomMerchantInventory(AbstractInventory inventory, TradeSession session, WorldService worlds) {
        super(inventory);
        this.session = session;
        this.worlds = worlds;
    }

    @Override
    public Merchant merchant() {
        return (Merchant) worlds.wrap(session.merchant());
    }

    @Override
    public List<TradeOffer> offers() {
        return session.merchant().merchantData().offers().stream()
                .filter(offer -> offer.requiredLevel() <= session.merchant().merchantData().level())
                .toList();
    }

    @Override
    public Optional<TradeOffer> selectedOffer() {
        List<TradeOffer> offers = offers();
        int selected = session.selectedOffer();
        return selected >= 0 && selected < offers.size() ? Optional.of(offers.get(selected)) : Optional.empty();
    }

    @Override
    public boolean select(TradeOffer offer) {
        return worlds.merchantTrades().selectOffer(session, offer);
    }
}
