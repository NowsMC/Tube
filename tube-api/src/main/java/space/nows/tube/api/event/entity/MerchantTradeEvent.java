package space.nows.tube.api.event.entity;

import space.nows.tube.api.entity.mob.Merchant;
import space.nows.tube.api.entity.mob.trade.TradeOffer;
import space.nows.tube.api.entity.player.Player;
import space.nows.tube.api.event.Cancellable;
import space.nows.tube.api.inventory.ItemStack;

import java.util.Objects;

public final class MerchantTradeEvent implements Cancellable {

    private final Player player;
    private final Merchant merchant;
    private final TradeOffer offer;
    private ItemStack result;
    private boolean cancelled;

    public MerchantTradeEvent(Player player, Merchant merchant, TradeOffer offer, ItemStack result) {
        this.player = Objects.requireNonNull(player, "player");
        this.merchant = Objects.requireNonNull(merchant, "merchant");
        this.offer = Objects.requireNonNull(offer, "offer");
        this.result = Objects.requireNonNull(result, "result");
    }

    public Player player() {
        return player;
    }

    public Merchant merchant() {
        return merchant;
    }

    public TradeOffer offer() {
        return offer;
    }

    public ItemStack result() {
        return result;
    }

    public void setResult(ItemStack result) {
        this.result = Objects.requireNonNull(result, "result");
    }

    @Override
    public boolean isCancelled() {
        return cancelled;
    }

    @Override
    public void setCancelled(boolean cancelled) {
        this.cancelled = cancelled;
    }
}
