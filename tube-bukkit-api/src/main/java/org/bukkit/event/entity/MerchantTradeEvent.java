package org.bukkit.event.entity;

import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.HandlerList;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.Merchant;
import org.bukkit.inventory.MerchantRecipe;

import java.util.Objects;

public class MerchantTradeEvent extends EntityEvent implements Cancellable {

    private static final HandlerList HANDLERS = new HandlerList();

    private final Player player;
    private final MerchantRecipe recipe;
    private ItemStack result;
    private boolean cancelled;

    public MerchantTradeEvent(Player player, Merchant merchant, MerchantRecipe recipe) {
        super((org.bukkit.entity.Entity) merchant);
        this.player = Objects.requireNonNull(player, "player");
        this.recipe = Objects.requireNonNull(recipe, "recipe");
        this.result = recipe.getResult();
    }

    public Player getPlayer() {
        return player;
    }

    public MerchantRecipe getRecipe() {
        return recipe;
    }

    public ItemStack getResult() {
        return result.clone();
    }

    public void setResult(ItemStack result) {
        this.result = Objects.requireNonNull(result, "result").clone();
    }

    @Override
    public boolean isCancelled() {
        return cancelled;
    }

    @Override
    public void setCancelled(boolean cancelled) {
        this.cancelled = cancelled;
    }

    @Override
    public HandlerList getHandlers() {
        return HANDLERS;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }
}
