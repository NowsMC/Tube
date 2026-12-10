package space.nows.tube.api.plugin;

import java.util.List;
import java.util.Objects;

public record PluginStatus(String name, String version, Api api, boolean enabled, List<String> provides) {

    public enum Api {
        TUBE("Tube API"),
        BUKKIT("Bukkit API");

        private final String label;

        Api(String label) {
            this.label = label;
        }

        public String label() {
            return label;
        }
    }

    public PluginStatus {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(version, "version");
        Objects.requireNonNull(api, "api");
        provides = List.copyOf(provides);
    }
}
