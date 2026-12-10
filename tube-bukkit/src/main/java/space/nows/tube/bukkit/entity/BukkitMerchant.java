package space.nows.tube.bukkit.entity;

import org.bukkit.entity.HumanEntity;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.MerchantInventory;
import org.bukkit.inventory.MerchantRecipe;
import space.nows.tube.api.entity.mob.Merchant;
import space.nows.tube.api.entity.mob.trade.TradeOffer;
import space.nows.tube.bukkit.BukkitRuntime;
import space.nows.tube.bukkit.inventory.BukkitMerchantInventory;
import space.nows.tube.bukkit.inventory.ItemConverter;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class BukkitMerchant extends BukkitMob implements org.bukkit.inventory.Merchant, InventoryHolder {

    protected final Merchant merchant;

    public BukkitMerchant(BukkitRuntime runtime, Merchant merchant) {
        super(runtime, merchant);
        this.merchant = merchant;
    }

    @Override
    public List<MerchantRecipe> getRecipes() {
        return merchant.offers().stream().map(BukkitMerchant::toBukkit).toList();
    }

    @Override
    public void setRecipes(List<MerchantRecipe> recipes) {
        Objects.requireNonNull(recipes, "recipes");
        List<TradeOffer> offers = new ArrayList<>(recipes.size());
        for (MerchantRecipe recipe : recipes) {
            List<org.bukkit.inventory.ItemStack> ingredients = recipe.getIngredients();
            if (ingredients.isEmpty()) {
                throw new IllegalArgumentException("Merchant recipes must have at least one ingredient");
            }
            if (ingredients.size() > 2) {
                throw new IllegalArgumentException("Tube merchant recipes support at most two ingredients");
            }
            var first = ItemConverter.toTube(ingredients.getFirst());
            var second = ingredients.size() == 2 ? ItemConverter.toTube(ingredients.get(1)) : space.nows.tube.api.inventory.ItemStack.AIR;
            offers.add(new TradeOffer(first, second, ItemConverter.toTube(recipe.getResult()), recipe.getUses(),
                    recipe.getMaxUses(), recipe.getVillagerExperience(), 1, recipe.hasExperienceReward(),
                    recipe.getPriceMultiplier(), recipe.getDemand(), recipe.getSpecialPrice(),
                    recipe.shouldIgnoreDiscounts()));
        }
        merchant.setOffers(offers);
    }

    @Override
    public boolean isTrading() {
        return merchant.isTrading();
    }

    @Override
    public HumanEntity getTrader() {
        return merchant.tradingPlayer().map(runtime.adapters()::player).orElse(null);
    }

    @Override
    public void setTradingPlayer(HumanEntity trader) {
        if (trader == null) {
            merchant.closeTrade();
            return;
        }
        if (!(trader instanceof BukkitPlayer player)) {
            throw new IllegalArgumentException("Trader must be a player managed by Tube");
        }
        if (!merchant.openTrade((space.nows.tube.api.entity.player.Player) player.tube())) {
            throw new IllegalStateException("Could not open merchant inventory for " + player.getName());
        }
    }

    @Override
    public MerchantInventory getInventory() {
        var trader = merchant.tradingPlayer().orElse(null);
        if (trader == null) {
            return null;
        }
        return trader.openedInventory()
                .filter(space.nows.tube.api.inventory.MerchantInventory.class::isInstance)
                .map(space.nows.tube.api.inventory.MerchantInventory.class::cast)
                .map(inventory -> new BukkitMerchantInventory(inventory, this))
                .orElse(null);
    }

    public static MerchantRecipe toBukkit(TradeOffer offer) {
        MerchantRecipe recipe = new MerchantRecipe(ItemConverter.fromTube(offer.result()), offer.uses(),
                offer.maxUses(), offer.rewardsExperience(), offer.experience(), offer.priceMultiplier(),
                offer.demand(), offer.specialPrice());
        recipe.addIngredient(ItemConverter.fromTube(offer.firstCost()));
        if (offer.hasSecondCost()) {
            recipe.addIngredient(ItemConverter.fromTube(offer.secondCost()));
        }
        recipe.setIgnoreDiscounts(offer.ignoreDiscounts());
        return recipe;
    }
}
