package org.bukkit.inventory;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class MerchantRecipe implements Recipe, Cloneable {

    private ItemStack result;
    private int uses;
    private int maxUses;
    private boolean experienceReward;
    private int villagerExperience;
    private float priceMultiplier;
    private int demand;
    private int specialPrice;
    private boolean ignoreDiscounts;
    private final List<ItemStack> ingredients = new ArrayList<>();

    public MerchantRecipe(ItemStack result, int maxUses) {
        this(result, 0, maxUses, true, 1, 0.05f, 0, 0);
    }

    public MerchantRecipe(ItemStack result, int uses, int maxUses, boolean experienceReward) {
        this(result, uses, maxUses, experienceReward, 1, 0.05f, 0, 0);
    }

    public MerchantRecipe(ItemStack result, int uses, int maxUses, boolean experienceReward,
                          int villagerExperience, float priceMultiplier) {
        this(result, uses, maxUses, experienceReward, villagerExperience, priceMultiplier, 0, 0);
    }

    public MerchantRecipe(ItemStack result, int uses, int maxUses, boolean experienceReward,
                          int villagerExperience, float priceMultiplier, int demand) {
        this(result, uses, maxUses, experienceReward, villagerExperience, priceMultiplier, demand, 0);
    }

    public MerchantRecipe(ItemStack result, int uses, int maxUses, boolean experienceReward,
                          int villagerExperience, float priceMultiplier, int demand, int specialPrice) {
        this.result = Objects.requireNonNull(result, "result").clone();
        if (maxUses < 1 || uses < 0 || uses > maxUses) {
            throw new IllegalArgumentException("uses must be between zero and a positive maxUses");
        }
        if (villagerExperience < 0) {
            throw new IllegalArgumentException("villagerExperience must not be negative");
        }
        if (!Float.isFinite(priceMultiplier) || priceMultiplier < 0) {
            throw new IllegalArgumentException("priceMultiplier must be finite and not negative");
        }
        this.uses = uses;
        this.maxUses = maxUses;
        this.villagerExperience = villagerExperience;
        this.priceMultiplier = priceMultiplier;
        this.experienceReward = experienceReward;
        this.demand = demand;
        this.specialPrice = specialPrice;
    }

    public ItemStack getResult() {
        return result.clone();
    }

    public void setResult(ItemStack result) {
        this.result = Objects.requireNonNull(result, "result").clone();
    }

    public int getUses() {
        return uses;
    }

    public void setUses(int uses) {
        if (uses < 0 || uses > maxUses) {
            throw new IllegalArgumentException("uses must be between zero and maxUses");
        }
        this.uses = uses;
    }

    public int getMaxUses() {
        return maxUses;
    }

    public void setMaxUses(int maxUses) {
        if (maxUses < 1 || uses > maxUses) {
            throw new IllegalArgumentException("maxUses must be positive and not less than uses");
        }
        this.maxUses = maxUses;
    }

    public boolean hasExperienceReward() {
        return experienceReward;
    }

    public void setExperienceReward(boolean experienceReward) {
        this.experienceReward = experienceReward;
    }

    public int getVillagerExperience() {
        return villagerExperience;
    }

    public void setVillagerExperience(int villagerExperience) {
        if (villagerExperience < 0) {
            throw new IllegalArgumentException("villagerExperience must not be negative");
        }
        this.villagerExperience = villagerExperience;
    }

    public float getPriceMultiplier() {
        return priceMultiplier;
    }

    public void setPriceMultiplier(float priceMultiplier) {
        if (!Float.isFinite(priceMultiplier) || priceMultiplier < 0) {
            throw new IllegalArgumentException("priceMultiplier must be finite and not negative");
        }
        this.priceMultiplier = priceMultiplier;
    }

    public int getDemand() {
        return demand;
    }

    public void setDemand(int demand) {
        this.demand = demand;
    }

    public int getSpecialPrice() {
        return specialPrice;
    }

    public void setSpecialPrice(int specialPrice) {
        this.specialPrice = specialPrice;
    }

    public List<ItemStack> getIngredients() {
        return ingredients.stream().map(ItemStack::clone).toList();
    }

    public void setIngredients(List<ItemStack> ingredients) {
        Objects.requireNonNull(ingredients, "ingredients");
        if (ingredients.size() > 2 || ingredients.stream().anyMatch(Objects::isNull)) {
            throw new IllegalArgumentException("A merchant recipe supports one or two non-null ingredients");
        }
        this.ingredients.clear();
        for (ItemStack ingredient : ingredients) {
            addIngredient(ingredient);
        }
    }

    public void addIngredient(ItemStack ingredient) {
        if (ingredients.size() >= 2) {
            throw new IllegalArgumentException("A merchant recipe supports at most two ingredients");
        }
        ingredients.add(Objects.requireNonNull(ingredient, "ingredient").clone());
    }

    public boolean shouldIgnoreDiscounts() {
        return ignoreDiscounts;
    }

    public void setIgnoreDiscounts(boolean ignoreDiscounts) {
        this.ignoreDiscounts = ignoreDiscounts;
    }

    @Override
    public MerchantRecipe clone() {
        MerchantRecipe copy = new MerchantRecipe(result, uses, maxUses, experienceReward,
                villagerExperience, priceMultiplier, demand, specialPrice);
        copy.setIngredients(ingredients);
        copy.setIgnoreDiscounts(ignoreDiscounts);
        return copy;
    }
}
