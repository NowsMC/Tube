package space.nows.tube.server.mob.trade;

import net.minestom.server.entity.Player;
import net.minestom.server.inventory.Inventory;
import space.nows.tube.server.mob.Creature;

public final class TradeSession {

    private final Creature merchant;
    private final Player player;
    private final Inventory inventory;
    private int selectedOffer = -1;

    TradeSession(Creature merchant, Player player, Inventory inventory) {
        this.merchant = merchant;
        this.player = player;
        this.inventory = inventory;
    }

    public Creature merchant() {
        return merchant;
    }

    public Player player() {
        return player;
    }

    public Inventory inventory() {
        return inventory;
    }

    public int selectedOffer() {
        return selectedOffer;
    }

    public void setSelectedOffer(int selectedOffer) {
        this.selectedOffer = selectedOffer;
    }
}
