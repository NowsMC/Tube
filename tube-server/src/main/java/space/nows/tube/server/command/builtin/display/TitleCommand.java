package space.nows.tube.server.command.builtin.display;

import space.nows.tube.api.command.CommandInput;
import space.nows.tube.api.command.CommandSender;
import space.nows.tube.api.command.argument.Suggestions;
import space.nows.tube.api.command.argument.Typing;
import space.nows.tube.api.entity.player.Player;
import space.nows.tube.server.command.builtin.Permissions;
import space.nows.tube.server.command.support.ServerCommand;
import space.nows.tube.server.command.support.Targets;
import space.nows.tube.server.config.Markup;

import java.util.List;

final class TitleCommand extends ServerCommand {

    private static final List<String> ACTIONS = List.of("actionbar", "clear", "reset", "subtitle", "title", "times");

    private final Targets targets;

    TitleCommand(Targets targets) {
        super("title", Permissions.command("title"), "title <targets> <clear|reset|title|subtitle|actionbar|times>");
        this.targets = targets;
    }

    @Override
    protected void run(CommandSender sender, CommandInput input) {
        List<Player> players = targets.players(sender, input.word());
        String action = input.keyword();
        switch (action) {
            case "clear" -> {
                input.end();
                players.forEach(Player::clearTitle);
            }
            case "reset" -> {
                input.end();
                players.forEach(Player::resetTitle);
            }
            case "title" -> {
                var text = Markup.parse(input.rest());
                players.forEach(player -> player.setTitleText(text));
            }
            case "subtitle" -> {
                var text = Markup.parse(input.rest());
                players.forEach(player -> player.setSubtitleText(text));
            }
            case "actionbar" -> {
                var text = Markup.parse(input.rest());
                players.forEach(player -> player.sendActionBar(text));
            }
            case "times" -> {
                int fadeIn = input.integer();
                int stay = input.integer();
                int fadeOut = input.integer();
                input.end();
                players.forEach(player -> player.setTitleTimes(fadeIn, stay, fadeOut));
            }
            default -> throw input.usage();
        }
        sender.sendMessage("Updated title for " + players.size() + (players.size() == 1 ? " player" : " players"));
    }

    @Override
    public List<String> suggest(CommandSender sender, List<String> args) {
        String typed = Typing.current(args);
        return switch (Typing.position(args)) {
            case 0 -> Suggestions.matching(typed, targets.playerOptions());
            case 1 -> Suggestions.matching(typed, ACTIONS);
            default -> List.of();
        };
    }
}
