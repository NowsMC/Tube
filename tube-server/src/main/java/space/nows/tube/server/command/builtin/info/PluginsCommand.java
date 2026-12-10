package space.nows.tube.server.command.builtin.info;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import space.nows.tube.api.Server;
import space.nows.tube.api.command.CommandInput;
import space.nows.tube.api.command.CommandSender;
import space.nows.tube.api.plugin.PluginStatus;
import space.nows.tube.server.command.support.ServerCommand;

import java.util.Comparator;
import java.util.List;

final class PluginsCommand extends ServerCommand {

    private final Server server;

    PluginsCommand(Server server) {
        super("plugins", "bukkit.command.plugins", "plugins", "pl");
        this.server = server;
    }

    @Override
    protected void run(CommandSender sender, CommandInput input) {
        List<PluginStatus> plugins = server.pluginStatuses().stream().toList();
        sendPluginList(sender, "Tube Plugins", plugins, PluginStatus.Api.TUBE);
        sendPluginList(sender, "Bukkit Compatibility", plugins, PluginStatus.Api.BUKKIT);
    }

    private static void sendPluginList(CommandSender sender, String label, List<PluginStatus> allPlugins, PluginStatus.Api api) {
        List<PluginStatus> plugins = allPlugins.stream()
                .filter(plugin -> plugin.api() == api)
                .sorted(Comparator.comparing(PluginStatus::name, String.CASE_INSENSITIVE_ORDER).thenComparing(PluginStatus::name))
                .toList();
        Component message = Component.text(label + " (" + plugins.size() + "): ", NamedTextColor.WHITE);
        for (int i = 0; i < plugins.size(); i++) {
            PluginStatus plugin = plugins.get(i);
            if (i > 0) {
                message = message.append(Component.text(", ", NamedTextColor.WHITE));
            }
            message = message.append(Component.text(plugin.name(), plugin.enabled() ? NamedTextColor.GREEN : NamedTextColor.RED));
            if (!plugin.provides().isEmpty()) {
                message = message.append(Component.text(" (" + String.join(", ", plugin.provides()) + ")", NamedTextColor.WHITE));
            }
        }
        sender.sendMessage(message);
    }
}
