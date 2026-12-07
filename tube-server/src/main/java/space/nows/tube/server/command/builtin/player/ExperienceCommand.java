package space.nows.tube.server.command.builtin.player;

import space.nows.tube.api.command.CommandInput;
import space.nows.tube.api.command.CommandSender;
import space.nows.tube.api.command.argument.Suggestions;
import space.nows.tube.api.command.argument.Typing;
import space.nows.tube.api.entity.player.Player;
import space.nows.tube.server.command.builtin.Permissions;
import space.nows.tube.server.command.support.ExperiencePoints;
import space.nows.tube.server.command.support.ServerCommand;
import space.nows.tube.server.command.support.Targets;

import java.util.List;

final class ExperienceCommand extends ServerCommand {

    private static final List<String> ACTIONS = List.of("add", "query", "set");
    private static final List<String> UNITS = List.of("levels", "points");

    private final Targets targets;

    ExperienceCommand(Targets targets) {
        super("xp", Permissions.command("xp"), "xp <add|set> <player> <amount> [points|levels] | xp query <player> [points|levels]", "experience");
        this.targets = targets;
    }

    @Override
    protected void run(CommandSender sender, CommandInput input) {
        String action = input.keyword();
        if (action.equals("query")) {
            Player player = targets.player(sender, input.word());
            boolean levels = levels(input);
            sender.sendMessage(player.name() + " has " + (levels ? player.level() + " levels" : ExperiencePoints.total(player) + " experience points"));
            return;
        }
        if (!action.equals("add") && !action.equals("set")) {
            throw input.usage();
        }
        List<Player> players = targets.players(sender, input.word());
        int amount = input.integer();
        boolean levels = levels(input);
        for (Player player : players) {
            change(player, action.equals("add"), amount, levels);
        }
        String unit = levels ? " levels" : " experience points";
        sender.sendMessage((action.equals("add") ? "Gave " + amount + unit + " to " : "Set" + unit + " to " + amount + " for ")
                + (players.size() == 1 ? players.getFirst().name() : players.size() + " players"));
    }

    private static boolean levels(CommandInput input) {
        String unit = input.wordOr("points").toLowerCase(java.util.Locale.ROOT);
        input.end();
        if (!UNITS.contains(unit)) {
            throw input.usage();
        }
        return unit.equals("levels");
    }

    private static void change(Player player, boolean add, int amount, boolean levels) {
        if (levels) {
            long level = add ? (long) player.level() + amount : amount;
            player.setLevel((int) Math.clamp(level, 0L, Integer.MAX_VALUE));
            return;
        }
        long points = add ? (long) ExperiencePoints.total(player) + amount : amount;
        ExperiencePoints.setTotal(player, (int) Math.clamp(points, 0L, Integer.MAX_VALUE));
    }

    @Override
    public List<String> suggest(CommandSender sender, List<String> args) {
        String typed = Typing.current(args);
        boolean query = Typing.word(args, 0).equalsIgnoreCase("query");
        return switch (Typing.position(args)) {
            case 0 -> Suggestions.matching(typed, ACTIONS);
            case 1 -> query ? Suggestions.matching(typed, targets.playerNames()) : targets.suggestPlayers(typed);
            case 2 -> query ? Suggestions.matching(typed, UNITS) : List.of();
            case 3 -> query ? List.of() : Suggestions.matching(typed, UNITS);
            default -> List.of();
        };
    }
}
