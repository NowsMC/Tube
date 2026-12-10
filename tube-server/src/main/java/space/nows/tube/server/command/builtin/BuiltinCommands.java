package space.nows.tube.server.command.builtin;

import space.nows.tube.api.Server;
import space.nows.tube.server.access.BanList;
import space.nows.tube.server.access.Profiles;
import space.nows.tube.server.access.Whitelist;
import space.nows.tube.server.command.CommandService;
import space.nows.tube.server.command.builtin.access.AccessCommands;
import space.nows.tube.server.command.builtin.chat.ChatCommands;
import space.nows.tube.server.command.builtin.display.DisplayCommands;
import space.nows.tube.server.command.builtin.entity.EntityCommands;
import space.nows.tube.server.command.builtin.info.InfoCommands;
import space.nows.tube.server.command.builtin.player.PlayerCommands;
import space.nows.tube.server.command.builtin.scoreboard.ScoreboardCommands;
import space.nows.tube.server.command.builtin.server.ServerCommands;
import space.nows.tube.server.command.builtin.server.ServerControls;
import space.nows.tube.server.command.builtin.world.WorldCommands;
import space.nows.tube.server.command.support.ServerCommand;
import space.nows.tube.server.command.support.Targets;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public final class BuiltinCommands {

    private final Server server;
    private final CommandService commands;
    private final Profiles profiles;
    private final BanList bans;
    private final Whitelist whitelist;
    private final Path settingsFile;
    private final boolean enforceWhitelist;
    private final ServerControls controls;

    public BuiltinCommands(Server server, CommandService commands, Profiles profiles, BanList bans, Whitelist whitelist, Path settingsFile,
                           boolean enforceWhitelist) {
        this(server, commands, profiles, bans, whitelist, settingsFile, enforceWhitelist, ServerControls.inert(whitelist, bans));
    }

    public BuiltinCommands(Server server, CommandService commands, Profiles profiles, BanList bans, Whitelist whitelist, Path settingsFile,
                           boolean enforceWhitelist, ServerControls controls) {
        this.server = server;
        this.commands = commands;
        this.profiles = profiles;
        this.bans = bans;
        this.whitelist = whitelist;
        this.settingsFile = settingsFile;
        this.enforceWhitelist = enforceWhitelist;
        this.controls = controls;
    }

    public void registerAll() {
        all().forEach(command -> commands.register(command.name(), command, command.aliases()));
    }

    List<ServerCommand> all() {
        Targets targets = new Targets(server);
        List<ServerCommand> all = new ArrayList<>();
        all.addAll(InfoCommands.create(server, commands));
        all.addAll(ServerCommands.create(server, controls, settingsFile));
        all.addAll(AccessCommands.create(server, targets, profiles, bans, whitelist, server.permissions(), settingsFile, enforceWhitelist));
        all.addAll(ChatCommands.create(server, targets));
        all.addAll(PlayerCommands.create(targets));
        all.addAll(EntityCommands.create(targets));
        all.addAll(WorldCommands.create(targets));
        all.addAll(DisplayCommands.create(targets));
        all.addAll(ScoreboardCommands.create(server.scoreboards(), targets));
        return all;
    }
}
