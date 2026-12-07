package space.nows.tube.server.command.builtin.access;

import space.nows.tube.api.command.CommandInput;
import space.nows.tube.api.command.CommandSender;
import space.nows.tube.api.command.argument.Suggestions;
import space.nows.tube.api.command.argument.Typing;
import space.nows.tube.server.access.BanList;
import space.nows.tube.server.access.Profiles;
import space.nows.tube.server.command.builtin.Permissions;
import space.nows.tube.server.command.support.ServerCommand;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

final class PardonCommand extends ServerCommand {

    private final BanList bans;
    private final Profiles profiles;

    PardonCommand(BanList bans, Profiles profiles) {
        super("pardon", Permissions.BAN, "pardon <player>");
        this.bans = bans;
        this.profiles = profiles;
    }

    @Override
    protected void run(CommandSender sender, CommandInput input) {
        String name = input.word();
        input.end();
        Optional<Profiles.Profile> profile = profiles.find(name);
        List<BanList.Ban> matchingBans = bans.players().stream()
                .filter(ban -> ban.name().equalsIgnoreCase(name))
                .toList();
        UUID uuid;
        String displayName;
        if (profile.isPresent()) {
            uuid = profile.get().uuid();
            displayName = profile.get().name();
        } else if (matchingBans.size() == 1) {
            BanList.Ban ban = matchingBans.getFirst();
            uuid = UUID.fromString(ban.key());
            displayName = ban.name();
        } else if (matchingBans.size() > 1) {
            sender.sendMessage("More than one banned profile matches " + name);
            return;
        } else {
            sender.sendMessage(name + " is not banned");
            return;
        }
        if (!bans.pardonPlayer(uuid)) {
            sender.sendMessage(name + " is not banned");
            return;
        }
        sender.sendMessage("Unbanned " + displayName);
    }

    @Override
    public List<String> suggest(CommandSender sender, List<String> args) {
        if (Typing.position(args) != 0) {
            return List.of();
        }
        return Suggestions.matching(Typing.current(args), bans.players().stream().map(BanList.Ban::name).toList());
    }
}
