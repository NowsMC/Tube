package space.nows.tube.server.access;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.nio.file.Path;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class Whitelist {

    private final Path file;
    private final Map<UUID, String> entries = new LinkedHashMap<>();
    private boolean enabled;

    public Whitelist(Path directory, boolean enabled) {
        this.file = directory.resolve("whitelist.json");
        this.enabled = enabled;
        reload();
    }

    public synchronized void reload() {
        Map<UUID, String> reloadedEntries = new LinkedHashMap<>();
        for (JsonElement element : JsonFiles.readArray(file)) {
            JsonObject entry = element.getAsJsonObject();
            reloadedEntries.put(UUID.fromString(entry.get("uuid").getAsString()), entry.get("name").getAsString());
        }
        entries.clear();
        entries.putAll(reloadedEntries);
    }

    public synchronized boolean enabled() {
        return enabled;
    }

    public synchronized void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public synchronized boolean contains(UUID uuid) {
        return entries.containsKey(uuid);
    }

    public synchronized boolean add(UUID uuid, String name) {
        boolean added = entries.put(uuid, name) == null;
        save();
        return added;
    }

    public synchronized boolean remove(UUID uuid) {
        boolean removed = entries.remove(uuid) != null;
        if (removed) {
            save();
        }
        return removed;
    }

    public synchronized Collection<String> names() {
        return List.copyOf(entries.values());
    }

    private void save() {
        JsonArray array = new JsonArray();
        entries.forEach((uuid, name) -> {
            JsonObject json = new JsonObject();
            json.addProperty("uuid", uuid.toString());
            json.addProperty("name", name);
            array.add(json);
        });
        JsonFiles.write(file, array);
    }
}
