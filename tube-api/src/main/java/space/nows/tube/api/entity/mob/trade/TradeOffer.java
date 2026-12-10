package space.nows.tube.api.entity.mob.trade;

import space.nows.tube.api.inventory.ItemStack;

import java.util.Objects;

public record TradeOffer(
        ItemStack firstCost,
        ItemStack secondCost,
        ItemStack result,
        int uses,
        int maxUses,
        int experience,
        int requiredLevel,
        boolean rewardsExperience,
        float priceMultiplier,
        int demand,
        int specialPrice,
        boolean ignoreDiscounts) {

    public TradeOffer {
        Objects.requireNonNull(firstCost, "firstCost");
        Objects.requireNonNull(result, "result");
        secondCost = secondCost == null ? ItemStack.AIR : secondCost;
        if (firstCost.isAir() || result.isAir()) {
            throw new IllegalArgumentException("Trade costs and result must not be empty");
        }
        if (uses < 0 || maxUses < 1 || uses > maxUses) {
            throw new IllegalArgumentException("Trade uses must be between zero and maxUses");
        }
        if (experience < 0) {
            throw new IllegalArgumentException("experience must not be negative");
        }
        if (requiredLevel < 1 || requiredLevel > 5) {
            throw new IllegalArgumentException("requiredLevel must be between one and five");
        }
        if (!Float.isFinite(priceMultiplier) || priceMultiplier < 0) {
            throw new IllegalArgumentException("priceMultiplier must be finite and not negative");
        }
    }

    public TradeOffer(ItemStack firstCost, ItemStack result) {
        this(firstCost, ItemStack.AIR, result, 0, 12, 1, 1, true, 0.05f, 0, 0, false);
    }

    public TradeOffer(ItemStack firstCost, ItemStack secondCost, ItemStack result) {
        this(firstCost, secondCost, result, 0, 12, 1, 1, true, 0.05f, 0, 0, false);
    }

    public TradeOffer(ItemStack firstCost, ItemStack secondCost, ItemStack result, int uses, int maxUses,
                      int experience, int requiredLevel, boolean rewardsExperience, float priceMultiplier,
                      int demand, int specialPrice) {
        this(firstCost, secondCost, result, uses, maxUses, experience, requiredLevel, rewardsExperience,
                priceMultiplier, demand, specialPrice, false);
    }

    public boolean hasSecondCost() {
        return !secondCost.isAir();
    }

    public boolean exhausted() {
        return uses >= maxUses;
    }

    public ItemStack adjustedFirstCost(int playerAdjustment) {
        long demandAdjustment = (long) Math.floor(firstCost.amount() * (double) demand * priceMultiplier);
        long adjusted = firstCost.amount() + demandAdjustment + specialPrice + playerAdjustment;
        return firstCost.withAmount((int) Math.max(1, Math.min(64, adjusted)));
    }

    public TradeOffer withUses(int uses) {
        return new TradeOffer(firstCost, secondCost, result, uses, maxUses, experience, requiredLevel,
                rewardsExperience, priceMultiplier, demand, specialPrice, ignoreDiscounts);
    }

    public TradeOffer withDemand(int demand) {
        return new TradeOffer(firstCost, secondCost, result, uses, maxUses, experience, requiredLevel,
                rewardsExperience, priceMultiplier, demand, specialPrice, ignoreDiscounts);
    }

    public TradeOffer withSpecialPrice(int specialPrice) {
        return new TradeOffer(firstCost, secondCost, result, uses, maxUses, experience, requiredLevel,
                rewardsExperience, priceMultiplier, demand, specialPrice, ignoreDiscounts);
    }

    public TradeOffer withIgnoreDiscounts(boolean ignoreDiscounts) {
        return new TradeOffer(firstCost, secondCost, result, uses, maxUses, experience, requiredLevel,
                rewardsExperience, priceMultiplier, demand, specialPrice, ignoreDiscounts);
    }

    public TradeOffer restocked() {
        long updatedDemand = (long) demand + 2L * uses - maxUses;
        int boundedDemand = (int) Math.max(Integer.MIN_VALUE, Math.min(Integer.MAX_VALUE, updatedDemand));
        return new TradeOffer(firstCost, secondCost, result, 0, maxUses, experience, requiredLevel,
                rewardsExperience, priceMultiplier, boundedDemand, specialPrice, ignoreDiscounts);
    }
}
