package org.bukkit.inventory;

import org.bukkit.entity.HumanEntity;

import java.util.List;

public interface Merchant {

    List<MerchantRecipe> getRecipes();

    void setRecipes(List<MerchantRecipe> recipes);

    boolean isTrading();

    HumanEntity getTrader();

    void setTradingPlayer(HumanEntity trader);

    MerchantInventory getInventory();
}
