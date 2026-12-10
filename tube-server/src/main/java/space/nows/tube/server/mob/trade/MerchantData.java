package space.nows.tube.server.mob.trade;

import space.nows.tube.api.entity.mob.trade.TradeOffer;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class MerchantData {

    private List<TradeOffer> offers = List.of();
    private final Map<UUID, Integer> reputation = new HashMap<>();
    private boolean offersInitialized;
    private boolean generatedOffers;
    private int level = 1;
    private int experience;
    private TradeSession session;
    private long restockDay = Long.MIN_VALUE;
    private int restocksToday;
    private long lastRestockTime = Long.MIN_VALUE;
    private Runnable refreshAction;

    public synchronized List<TradeOffer> offers() {
        return offers;
    }

    public synchronized void setOffers(List<TradeOffer> offers) {
        this.offers = List.copyOf(offers);
        offersInitialized = true;
        generatedOffers = false;
    }

    public synchronized boolean offersInitialized() {
        return offersInitialized;
    }

    public synchronized boolean generatedOffers() {
        return generatedOffers;
    }

    public synchronized void setGeneratedOffers(List<TradeOffer> offers) {
        this.offers = List.copyOf(offers);
        offersInitialized = true;
        generatedOffers = true;
    }

    public synchronized void resetGeneratedOffers() {
        if (generatedOffers) {
            offers = List.of();
            offersInitialized = false;
            generatedOffers = false;
        }
    }

    public synchronized int level() {
        return level;
    }

    public synchronized void setLevel(int level) {
        if (level < 1 || level > 5) {
            throw new IllegalArgumentException("Merchant level must be between one and five");
        }
        this.level = level;
    }

    public synchronized int experience() {
        return experience;
    }

    public synchronized void setExperience(int experience) {
        if (experience < 0) {
            throw new IllegalArgumentException("Merchant experience must not be negative");
        }
        this.experience = experience;
        this.level = levelForExperience(experience);
    }

    public synchronized void addExperience(int experience) {
        if (experience < 0) {
            throw new IllegalArgumentException("Merchant experience must not be negative");
        }
        setExperience(Math.addExact(this.experience, experience));
    }

    public synchronized int reputation(UUID player) {
        return reputation.getOrDefault(player, 0);
    }

    public synchronized void setReputation(UUID player, int reputation) {
        if (reputation < -100 || reputation > 100) {
            throw new IllegalArgumentException("Reputation must be between -100 and 100");
        }
        if (reputation == 0) {
            this.reputation.remove(player);
        } else {
            this.reputation.put(player, reputation);
        }
    }

    public synchronized void increaseReputation(UUID player, int amount) {
        long updated = (long) reputation(player) + amount;
        setReputation(player, (int) Math.max(-100, Math.min(100, updated)));
    }

    public synchronized TradeSession session() {
        return session;
    }

    public synchronized void setSession(TradeSession session) {
        this.session = session;
    }

    public synchronized void setRefreshAction(Runnable refreshAction) {
        this.refreshAction = refreshAction;
    }

    public synchronized void restock() {
        offers = offers.stream().map(TradeOffer::restocked).toList();
    }

    public boolean restock(long day, long time) {
        Runnable refresh;
        synchronized (this) {
            if (day != restockDay) {
                restockDay = day;
                restocksToday = 0;
            }
            if (restocksToday >= 2 || lastRestockTime != Long.MIN_VALUE && time - lastRestockTime < 6000) {
                return false;
            }
            restocksToday++;
            lastRestockTime = time;
            restock();
            refresh = refreshAction;
        }
        if (refresh != null) {
            refresh.run();
        }
        return true;
    }

    private static int levelForExperience(int experience) {
        if (experience >= 250) {
            return 5;
        }
        if (experience >= 150) {
            return 4;
        }
        if (experience >= 70) {
            return 3;
        }
        if (experience >= 10) {
            return 2;
        }
        return 1;
    }
}
