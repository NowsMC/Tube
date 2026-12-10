package space.nows.tube.bukkit.inventory;

import org.bukkit.event.inventory.InventoryType;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.MerchantInventory;
import org.bukkit.inventory.MerchantRecipe;
import space.nows.tube.bukkit.entity.BukkitMerchant;

public final class BukkitMerchantInventory extends BukkitInventory implements MerchantInventory {

    private final space.nows.tube.api.inventory.MerchantInventory merchantInventory;
    private final BukkitMerchant merchant;

    public BukkitMerchantInventory(space.nows.tube.api.inventory.MerchantInventory inventory, BukkitMerchant merchant) {
        super(inventory);
        this.merchantInventory = inventory;
        this.merchant = merchant;
    }

    @Override
    public MerchantRecipe getSelectedRecipe() {
        return merchantInventory.selectedOffer().map(BukkitMerchant::toBukkit).orElse(null);
    }

    @Override
    public InventoryType getType() {
        return InventoryType.MERCHANT;
    }

    @Override
    public InventoryHolder getHolder() {
        return merchant;
    }

}
