package space.nows.tube.api.plugin;

import java.util.Collection;

@FunctionalInterface
public interface PluginStatusProvider {

    Collection<PluginStatus> pluginStatuses();
}
