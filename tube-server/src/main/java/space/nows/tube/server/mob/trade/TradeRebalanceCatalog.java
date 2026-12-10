package space.nows.tube.server.mob.trade;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minestom.server.MinecraftServer;
import net.minestom.server.item.Material;
import net.minestom.server.item.enchant.Enchantment;
import net.minestom.server.registry.DynamicRegistry;
import net.minestom.server.registry.RegistryKey;
import space.nows.tube.api.entity.mob.VillagerProfession;
import space.nows.tube.api.entity.mob.trade.TradeOffer;
import space.nows.tube.api.inventory.ItemStack;
import space.nows.tube.server.vanilla.MojangServerJar;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.random.RandomGenerator;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

public final class TradeRebalanceCatalog {

    private static final String TRADE_PREFIX = "data/minecraft/villager_trade/";
    private static final String TRADE_TAG_PREFIX = "data/minecraft/tags/villager_trade/";
    private static final String ENCHANTMENT_TAG_PREFIX = "data/minecraft/tags/enchantment/";
    private static final String DOUBLE_PRICE_TAG = "minecraft:double_trade_price";
    private final Map<VillagerProfession, Map<Integer, List<String>>> selections;
    private final Map<String, Definition> trades;
    private final Map<String, Set<String>> enchantmentTags;

    private TradeRebalanceCatalog(Map<VillagerProfession, Map<Integer, List<String>>> selections,
                                  Map<String, Definition> trades, Map<String, Set<String>> enchantmentTags) {
        this.selections = selections;
        this.trades = trades;
        this.enchantmentTags = enchantmentTags;
    }

    public static TradeRebalanceCatalog load(Path cache, String version) {
        try {
            Path rebalance = MojangServerJar.extracted(cache, version, MojangServerJar.TRADE_REBALANCE);
            Path vanilla = MojangServerJar.extracted(cache, version, MojangServerJar.VILLAGER_TRADES);
            Path enchantments = MojangServerJar.extracted(cache, version, MojangServerJar.ENCHANTMENT_TAGS);
            return read(rebalance, vanilla, enchantments);
        } catch (IOException | InterruptedException e) {
            if (e instanceof InterruptedException) {
                Thread.currentThread().interrupt();
            }
            throw new IllegalStateException("Unable to load Minecraft " + version + " trade-rebalance data", e);
        }
    }

    static TradeRebalanceCatalog read(Path file) throws IOException {
        return read(file, null, null);
    }

    static TradeRebalanceCatalog read(Path rebalanceFile, Path vanillaFile) throws IOException {
        return read(rebalanceFile, vanillaFile, null);
    }

    static TradeRebalanceCatalog read(Path rebalanceFile, Path vanillaFile, Path vanillaEnchantmentTags)
            throws IOException {
        Map<String, Definition> trades = new HashMap<>();
        Map<VillagerProfession, Map<Integer, List<String>>> selections = new HashMap<>();
        Map<String, Set<String>> enchantmentTags = new HashMap<>();
        if (vanillaEnchantmentTags != null) {
            readVanillaEnchantmentTags(vanillaEnchantmentTags, enchantmentTags);
        }
        try (ZipFile zip = new ZipFile(rebalanceFile.toFile())) {
            var entries = zip.entries();
            while (entries.hasMoreElements()) {
                ZipEntry entry = entries.nextElement();
                if (entry.isDirectory() || !entry.getName().endsWith(".json")) {
                    continue;
                }
                String name = entry.getName();
                if (name.startsWith(TRADE_PREFIX)) {
                    String id = name.substring(TRADE_PREFIX.length(), name.length() - ".json".length());
                    trades.put(id, Definition.read(id, json(zip, entry)));
                } else if (name.startsWith(TRADE_TAG_PREFIX)) {
                    readSelection(name, json(zip, entry), selections);
                } else if (name.startsWith(ENCHANTMENT_TAG_PREFIX)) {
                    String id = "minecraft:" + name.substring(ENCHANTMENT_TAG_PREFIX.length(),
                            name.length() - ".json".length());
                    enchantmentTags.put(id, readTagValues(json(zip, entry)));
                }
            }
        }
        if (vanillaFile != null) {
            readVanillaTrades(vanillaFile, trades, selections);
        }
        if (trades.isEmpty() || selections.isEmpty()) {
            throw new IOException("Trade-rebalance datapack has no villager trade resources");
        }
        TradeRebalanceCatalog catalog = new TradeRebalanceCatalog(selections, trades, enchantmentTags);
        catalog.validateReferences();
        return catalog;
    }

    private static void readVanillaEnchantmentTags(Path file, Map<String, Set<String>> enchantmentTags)
            throws IOException {
        try (ZipFile zip = new ZipFile(file.toFile())) {
            var entries = zip.entries();
            while (entries.hasMoreElements()) {
                ZipEntry entry = entries.nextElement();
                if (!entry.isDirectory() && entry.getName().endsWith(".json")) {
                    String id = "minecraft:" + entry.getName().substring(0,
                            entry.getName().length() - ".json".length());
                    enchantmentTags.put(id, readTagValues(json(zip, entry)));
                }
            }
        }
    }

    private static void readVanillaTrades(Path file, Map<String, Definition> trades,
                                          Map<VillagerProfession, Map<Integer, List<String>>> selections) throws IOException {
        Set<String> required = new HashSet<>();
        selections.values().forEach(levels -> levels.values().forEach(required::addAll));
        required.removeAll(trades.keySet());
        try (ZipFile zip = new ZipFile(file.toFile())) {
            var entries = zip.entries();
            while (entries.hasMoreElements()) {
                ZipEntry entry = entries.nextElement();
                if (entry.isDirectory() || !entry.getName().endsWith(".json")) {
                    continue;
                }
                String id = entry.getName().substring(0, entry.getName().length() - ".json".length());
                if (required.contains(id)) {
                    trades.put(id, Definition.read(id, json(zip, entry)));
                }
            }
        }
    }

    boolean supports(VillagerProfession profession) {
        return selections.containsKey(profession);
    }

    List<TradeOffer> villager(VillagerProfession profession, String variant, RandomGenerator random) {
        Map<Integer, List<String>> levels = selections.get(profession);
        if (levels == null) {
            return List.of();
        }
        List<TradeOffer> offers = new ArrayList<>();
        for (int level = 1; level <= 5; level++) {
            List<Definition> candidates = new ArrayList<>();
            for (String id : levels.getOrDefault(level, List.of())) {
                Definition trade = trades.get(id);
                if (trade.variants().isEmpty() || trade.variants().contains(variant)) {
                    candidates.add(trade);
                }
            }
            if (candidates.isEmpty()) {
                continue;
            }
            int offerCount = Math.min(2, candidates.size());
            for (int index = 0; index < offerCount; index++) {
                Definition selected = candidates.remove(random.nextInt(candidates.size()));
                offers.add(selected.createOffer(level, random, enchantmentTags));
            }
        }
        return List.copyOf(offers);
    }

    private void validateReferences() throws IOException {
        for (Map.Entry<VillagerProfession, Map<Integer, List<String>>> profession : selections.entrySet()) {
            for (Map.Entry<Integer, List<String>> level : profession.getValue().entrySet()) {
                for (String id : level.getValue()) {
                    if (!trades.containsKey(id)) {
                        throw new IOException("Missing trade " + id + " selected by "
                                + profession.getKey() + " level " + level.getKey());
                    }
                }
            }
        }
    }

    private static void readSelection(String name, JsonObject json,
                                      Map<VillagerProfession, Map<Integer, List<String>>> selections) throws IOException {
        String path = name.substring(TRADE_TAG_PREFIX.length(), name.length() - ".json".length());
        int separator = path.indexOf('/');
        if (separator < 1 || !path.substring(separator + 1).matches("level_[1-5]")) {
            return;
        }
        VillagerProfession profession;
        try {
            profession = VillagerProfession.valueOf(path.substring(0, separator).toUpperCase(java.util.Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new IOException("Unknown villager profession in trade tag: " + name, e);
        }
        int level = Character.digit(path.charAt(path.length() - 1), 10);
        JsonArray values = json.getAsJsonArray("values");
        List<String> ids = new ArrayList<>(values.size());
        for (JsonElement value : values) {
            ids.add(resourcePath(value.getAsString()));
        }
        selections.computeIfAbsent(profession, ignored -> new HashMap<>()).put(level, List.copyOf(ids));
    }

    private static Set<String> readTagValues(JsonObject json) {
        Set<String> values = new HashSet<>();
        JsonArray array = json.getAsJsonArray("values");
        if (array != null) {
            for (JsonElement value : array) {
                values.add(value.getAsString());
            }
        }
        return Set.copyOf(values);
    }

    private static JsonObject json(ZipFile zip, ZipEntry entry) throws IOException {
        try (var input = zip.getInputStream(entry)) {
            return JsonParser.parseReader(new java.io.InputStreamReader(input, java.nio.charset.StandardCharsets.UTF_8))
                    .getAsJsonObject();
        }
    }

    private static String resourcePath(String id) throws IOException {
        String normalized = id.startsWith("#") ? id.substring(1) : id;
        if (normalized.startsWith("minecraft:")) {
            return normalized.substring("minecraft:".length());
        }
        if (normalized.contains(":")) {
            throw new IOException("Unsupported trade-rebalance resource namespace: " + id);
        }
        return normalized;
    }

    private static String enchantmentTagId(String id) {
        return id.startsWith("#") ? id.substring(1) : null;
    }

    private record Modifier(String function, Map<String, Integer> enchantments, String options,
                            boolean onlyCompatible) {
        private static Modifier read(JsonObject json) throws IOException {
            String function = json.get("function").getAsString();
            if (function.equals("minecraft:set_enchantments")) {
                Map<String, Integer> enchantments = new HashMap<>();
                JsonObject values = json.getAsJsonObject("enchantments");
                for (Map.Entry<String, JsonElement> entry : values.entrySet()) {
                    enchantments.put(entry.getKey(), entry.getValue().getAsInt());
                }
                return new Modifier(function, Map.copyOf(enchantments), null, false);
            }
            if (function.equals("minecraft:enchant_randomly")) {
                return new Modifier(function, Map.of(), json.get("options").getAsString(),
                        json.has("only_compatible") && json.get("only_compatible").getAsBoolean());
            }
            if (function.equals("minecraft:filtered")) {
                JsonObject filter = json.getAsJsonObject("item_filter");
                if (!filter.has("items") || !json.has("on_fail")
                        || !json.getAsJsonObject("on_fail").get("function").getAsString().equals("minecraft:discard")) {
                    throw new IOException("Unsupported filtered trade-item modifier");
                }
                return new Modifier(function, Map.of(), null, false);
            }
            throw new IOException("Unsupported trade item modifier: " + function);
        }
    }

    private record Definition(String id, String wantsId, Amount wantsCount, String additionalWantsId,
                              Amount additionalWantsCount, String givesId, Amount givesCount, int maxUses,
                              int experience, float reputationDiscount, Set<String> variants,
                              String doublePriceTag, List<Modifier> modifiers) {
        private static Definition read(String id, JsonObject json) throws IOException {
            JsonObject wants = json.getAsJsonObject("wants");
            JsonObject gives = json.getAsJsonObject("gives");
            JsonObject additional = json.has("additional_wants") ? json.getAsJsonObject("additional_wants") : null;
            List<Modifier> modifiers = new ArrayList<>();
            if (json.has("given_item_modifiers")) {
                for (JsonElement modifier : json.getAsJsonArray("given_item_modifiers")) {
                    modifiers.add(Modifier.read(modifier.getAsJsonObject()));
                }
            }
            Set<String> variants = new HashSet<>();
            if (json.has("merchant_predicate")) {
                collectVariants(json.get("merchant_predicate"), variants);
            }
            return new Definition(
                    id,
                    wants.get("id").getAsString(),
                    Amount.read(wants.get("count"), 1),
                    additional == null ? null : additional.get("id").getAsString(),
                    additional == null ? Amount.constant(0) : Amount.read(additional.get("count"), 1),
                    gives.get("id").getAsString(),
                    Amount.read(gives.get("count"), 1),
                    count(json, "max_uses", 12),
                    count(json, "xp", 0),
                    json.get("reputation_discount").getAsFloat(),
                    Set.copyOf(variants),
                    json.has("double_trade_price_enchantments")
                            ? enchantmentTagId(json.get("double_trade_price_enchantments").getAsString()) : null,
                    List.copyOf(modifiers));
        }

        private TradeOffer createOffer(int level, RandomGenerator random, Map<String, Set<String>> tags) {
            Map<String, Integer> enchantments = new HashMap<>();
            for (Modifier modifier : modifiers) {
                if (modifier.function().equals("minecraft:set_enchantments")) {
                    enchantments.putAll(modifier.enchantments());
                } else if (modifier.function().equals("minecraft:enchant_randomly")) {
                    String selected = selectEnchantment(modifier, givesId, random, tags);
                    Enchantment enchantment = enchantment(selected);
                    enchantments.put(selected, random.nextInt(1, enchantment.maxLevel() + 1));
                }
            }
            ItemStack result = ItemStack.of(givesId, givesCount.sample(random));
            if (!enchantments.isEmpty()) {
                result = result.withEnchantments(enchantments);
            }
            int firstCount = wantsCount.sample(random);
            if (firstCount == 0) {
                firstCount = enchantedBookPrice(enchantments, random, tags);
            }
            ItemStack firstCost = ItemStack.of(wantsId, firstCount);
            ItemStack secondCost = additionalWantsId == null
                    ? ItemStack.AIR : ItemStack.of(additionalWantsId, additionalWantsCount.sample(random));
            return new TradeOffer(firstCost, secondCost, result, 0, maxUses, experience, level,
                    experience > 0, reputationDiscount, 0, 0);
        }

        private int enchantedBookPrice(Map<String, Integer> enchantments, RandomGenerator random,
                                       Map<String, Set<String>> tags) {
            if (enchantments.isEmpty()) {
                throw new IllegalStateException("Trade " + id + " has a dynamic cost but no enchantment result");
            }
            Map.Entry<String, Integer> enchantment = enchantments.entrySet().iterator().next();
            int level = enchantment.getValue();
            int price = 2 + random.nextInt(5 + level * 10) + 3 * level;
            Set<String> doublePrice = tags.getOrDefault(doublePriceTag == null ? DOUBLE_PRICE_TAG : doublePriceTag, Set.of());
            if (doublePrice.contains(enchantment.getKey())) {
                price *= 2;
            }
            return Math.min(64, price);
        }
    }

    private record Amount(String type, int value, int min, int max, List<Amount> summands) {
        private static Amount constant(int value) {
            return new Amount("constant", value, 0, 0, List.of());
        }

        private static Amount read(JsonElement element, int fallback) throws IOException {
            if (element == null) {
                return constant(fallback);
            }
            if (element.isJsonPrimitive()) {
                return constant(element.getAsInt());
            }
            JsonObject json = element.getAsJsonObject();
            String type = json.get("type").getAsString();
            if (type.equals("minecraft:uniform")) {
                return new Amount(type, 0, json.get("min").getAsInt(), json.get("max").getAsInt(), List.of());
            }
            if (type.equals("minecraft:sum")) {
                List<Amount> summands = new ArrayList<>();
                for (JsonElement summand : json.getAsJsonArray("summands")) {
                    summands.add(read(summand, 0));
                }
                return new Amount(type, 0, 0, 0, List.copyOf(summands));
            }
            throw new IOException("Unsupported trade amount provider: " + type);
        }

        private int sample(RandomGenerator random) {
            return switch (type) {
                case "constant" -> value;
                case "minecraft:uniform" -> random.nextInt(min, max + 1);
                case "minecraft:sum" -> summands.stream().mapToInt(amount -> amount.sample(random)).sum();
                default -> throw new IllegalStateException("Unsupported trade amount provider: " + type);
            };
        }
    }

    private static int count(JsonObject json, String key, int fallback) {
        return json.has(key) ? json.get(key).getAsInt() : fallback;
    }

    private static void collectVariants(JsonElement element, Set<String> variants) {
        if (element.isJsonObject()) {
            for (Map.Entry<String, JsonElement> entry : element.getAsJsonObject().entrySet()) {
                if (entry.getKey().equals("minecraft:villager/variant")) {
                    JsonElement value = entry.getValue();
                    if (value.isJsonArray()) {
                        for (JsonElement variant : value.getAsJsonArray()) {
                            variants.add(resourcePathUnchecked(variant.getAsString()));
                        }
                    } else {
                        variants.add(resourcePathUnchecked(value.getAsString()));
                    }
                } else {
                    collectVariants(entry.getValue(), variants);
                }
            }
        } else if (element.isJsonArray()) {
            for (JsonElement child : element.getAsJsonArray()) {
                collectVariants(child, variants);
            }
        }
    }

    private static String resourcePathUnchecked(String id) {
        try {
            return resourcePath(id);
        } catch (IOException e) {
            throw new IllegalArgumentException(e.getMessage(), e);
        }
    }

    private static String selectEnchantment(Modifier modifier, String givesId, RandomGenerator random,
                                            Map<String, Set<String>> tags) {
        Set<String> options;
        String tagId = modifier.options().startsWith("#") ? modifier.options().substring(1) : null;
        if (tagId != null) {
            options = tags.get(tagId);
            if (options == null) {
                throw new IllegalStateException("Missing enchantment tag " + tagId + " for trade data");
            }
        } else {
            options = Set.of(modifier.options());
        }
        List<String> candidates = new ArrayList<>();
        for (String option : options) {
            Enchantment enchantment = enchantment(option);
            Material material = Material.fromKey(givesId);
            if (!modifier.onlyCompatible() || material == Material.ENCHANTED_BOOK
                    || enchantment.supportedItems().contains(material)) {
                candidates.add(option);
            }
        }
        if (candidates.isEmpty()) {
            throw new IllegalStateException("No compatible enchantments for trade item " + givesId);
        }
        return candidates.get(random.nextInt(candidates.size()));
    }

    private static Enchantment enchantment(String id) {
        DynamicRegistry<Enchantment> registry = MinecraftServer.getEnchantmentRegistry();
        Enchantment enchantment = registry.get(RegistryKey.of(id));
        if (enchantment == null) {
            throw new IllegalStateException("Unknown enchantment in trade data: " + id);
        }
        return enchantment;
    }
}
