package space.nows.tube.server.command.builtin.scoreboard;

import net.kyori.adventure.text.format.NamedTextColor;
import space.nows.tube.api.command.CommandFailure;
import space.nows.tube.api.command.CommandInput;
import space.nows.tube.api.command.CommandSender;
import space.nows.tube.api.command.argument.Suggestions;
import space.nows.tube.api.command.argument.Typing;
import space.nows.tube.api.scoreboard.ScoreHolder;
import space.nows.tube.api.scoreboard.Scoreboards;
import space.nows.tube.api.scoreboard.team.CollisionRule;
import space.nows.tube.api.scoreboard.team.NameTagVisibility;
import space.nows.tube.api.scoreboard.team.Team;
import space.nows.tube.server.command.builtin.Permissions;
import space.nows.tube.server.command.support.ServerCommand;
import space.nows.tube.server.command.support.Targets;
import space.nows.tube.server.config.Markup;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

final class TeamCommand extends ServerCommand {

    private static final List<String> ACTIONS = List.of("add", "empty", "join", "leave", "list", "modify", "remove");
    private static final List<String> OPTIONS = List.of(
            "color", "collisionRule", "displayName", "friendlyFire", "nameTagVisibility", "prefix", "seeFriendlyInvisibles", "suffix");
    private static final List<String> BOOLEAN_VALUES = List.of("false", "true");
    private static final List<String> NAME_TAG_VALUES = List.of("always", "hideForOtherTeams", "hideForOwnTeam", "never");
    private static final List<String> COLLISION_VALUES = List.of("always", "never", "pushOtherTeams", "pushOwnTeam");

    private final Scoreboards scoreboards;
    private final Targets targets;

    TeamCommand(Scoreboards scoreboards, Targets targets) {
        super("team", Permissions.command("team"), "team <add|empty|join|leave|list|modify|remove>");
        this.scoreboards = scoreboards;
        this.targets = targets;
    }

    @Override
    protected void run(CommandSender sender, CommandInput input) {
        switch (input.keyword()) {
            case "add" -> add(sender, input);
            case "empty" -> empty(sender, input);
            case "join" -> join(sender, input);
            case "leave" -> leave(sender, input);
            case "list" -> list(sender, input);
            case "modify" -> modify(sender, input);
            case "remove" -> remove(sender, input);
            default -> throw input.usage();
        }
    }

    private void add(CommandSender sender, CommandInput input) {
        String name = input.word();
        Team team = scoreboards.createTeam(name);
        if (input.hasNext()) {
            team.setDisplayName(Markup.parse(input.rest()));
        }
        sender.sendMessage("Created team " + name);
    }

    private void empty(CommandSender sender, CommandInput input) {
        Team team = requireTeam(input.word());
        input.end();
        int count = team.members().size();
        team.members().forEach(team::removeMember);
        sender.sendMessage("Removed " + count + " members from team " + team.name());
    }

    private void join(CommandSender sender, CommandInput input) {
        Team team = requireTeam(input.word());
        Set<String> entries = readEntries(sender, input);
        entries.forEach(team::addMember);
        sender.sendMessage("Added " + entries.size() + " members to team " + team.name());
    }

    private void leave(CommandSender sender, CommandInput input) {
        Set<String> entries = readEntries(sender, input);
        int count = 0;
        for (String entry : entries) {
            for (Team team : scoreboards.teams()) {
                if (team.members().contains(entry)) {
                    team.removeMember(entry);
                    count++;
                }
            }
        }
        sender.sendMessage("Removed " + count + " members from their teams");
    }

    private Set<String> readEntries(CommandSender sender, CommandInput input) {
        if (!input.hasNext()) {
            throw input.usage();
        }
        Set<String> entries = new LinkedHashSet<>();
        while (input.hasNext()) {
            String target = input.word();
            if (target.startsWith("@")) {
                targets.entities(sender, target).stream().map(ScoreHolder::of).forEach(entries::add);
            } else {
                entries.add(targets.online(target).map(ScoreHolder::of).orElse(target));
            }
        }
        return entries;
    }

    private void list(CommandSender sender, CommandInput input) {
        if (!input.hasNext()) {
            input.end();
            List<String> names = scoreboards.teams().stream().map(Team::name).sorted().toList();
            sender.sendMessage(names.isEmpty() ? "There are no teams" : "There are " + names.size() + " teams: " + String.join(", ", names));
            return;
        }
        Team team = requireTeam(input.word());
        input.end();
        List<String> members = team.members().stream().sorted().toList();
        sender.sendMessage(members.isEmpty()
                ? "Team " + team.name() + " has no members"
                : "Team " + team.name() + " has " + members.size() + " members: " + String.join(", ", members));
    }

    private void modify(CommandSender sender, CommandInput input) {
        Team team = requireTeam(input.word());
        String option = input.keyword();
        switch (option) {
            case "color" -> {
                String colorName = input.keyword();
                NamedTextColor color = NamedTextColor.NAMES.value(colorName);
                if (color == null) {
                    throw new CommandFailure("Unknown team color " + colorName);
                }
                input.end();
                team.setColor(color);
            }
            case "collisionrule" -> {
                CollisionRule rule = collisionRule(input.keyword());
                input.end();
                team.setCollisionRule(rule);
            }
            case "displayname" -> team.setDisplayName(Markup.parse(input.rest()));
            case "friendlyfire" -> {
                boolean enabled = bool(input.keyword());
                input.end();
                team.setFriendlyFire(enabled);
            }
            case "nametagvisibility" -> {
                NameTagVisibility visibility = nameTagVisibility(input.keyword());
                input.end();
                team.setNameTagVisibility(visibility);
            }
            case "prefix" -> team.setPrefix(Markup.parse(input.rest()));
            case "seefriendlyinvisibles" -> {
                boolean enabled = bool(input.keyword());
                input.end();
                team.setSeeInvisibleMembers(enabled);
            }
            case "suffix" -> team.setSuffix(Markup.parse(input.rest()));
            default -> throw new CommandFailure("Unknown team option " + option);
        }
        sender.sendMessage("Updated team " + team.name());
    }

    private void remove(CommandSender sender, CommandInput input) {
        Team team = requireTeam(input.word());
        input.end();
        scoreboards.removeTeam(team);
        sender.sendMessage("Removed team " + team.name());
    }

    private Team requireTeam(String name) {
        return scoreboards.team(name).orElseThrow(() -> new CommandFailure("Unknown team " + name));
    }

    private static boolean bool(String value) {
        return switch (value) {
            case "true" -> true;
            case "false" -> false;
            default -> throw new CommandFailure("Expected true or false, got " + value);
        };
    }

    private static NameTagVisibility nameTagVisibility(String value) {
        return switch (value) {
            case "always" -> NameTagVisibility.ALWAYS;
            case "hideforotherteams" -> NameTagVisibility.HIDE_FOR_OTHER_TEAMS;
            case "hideforownteam" -> NameTagVisibility.HIDE_FOR_OWN_TEAM;
            case "never" -> NameTagVisibility.NEVER;
            default -> throw new CommandFailure("Unknown name tag visibility " + value);
        };
    }

    private static CollisionRule collisionRule(String value) {
        return switch (value) {
            case "always" -> CollisionRule.ALWAYS;
            case "never" -> CollisionRule.NEVER;
            case "pushotherteams" -> CollisionRule.PUSH_OTHER_TEAMS;
            case "pushownteam" -> CollisionRule.PUSH_OWN_TEAM;
            default -> throw new CommandFailure("Unknown collision rule " + value);
        };
    }

    @Override
    public List<String> suggest(CommandSender sender, List<String> args) {
        int position = Typing.position(args);
        String typed = Typing.current(args);
        String action = Typing.word(args, 0).toLowerCase(Locale.ROOT);
        return switch (position) {
            case 0 -> Suggestions.matching(typed, ACTIONS);
            case 1 -> switch (action) {
                case "empty", "join", "list", "modify", "remove" -> Suggestions.matching(typed, teamNames());
                case "leave" -> targets.suggestEntities(typed);
                default -> List.of();
            };
            case 2 -> switch (action) {
                case "join", "leave" -> targets.suggestEntities(typed);
                case "modify" -> Suggestions.matching(typed, OPTIONS);
                default -> List.of();
            };
            case 3 -> switch (action) {
                case "modify" -> suggestValues(args, typed);
                case "join", "leave" -> targets.suggestEntities(typed);
                default -> List.of();
            };
            default -> action.equals("join") || action.equals("leave") ? targets.suggestEntities(typed) : List.of();
        };
    }

    private List<String> suggestValues(List<String> args, String typed) {
        return switch (Typing.word(args, 2).toLowerCase(Locale.ROOT)) {
            case "color" -> Suggestions.matching(typed, NamedTextColor.NAMES.keys());
            case "collisionrule" -> Suggestions.matching(typed, COLLISION_VALUES);
            case "friendlyfire", "seefriendlyinvisibles" -> Suggestions.matching(typed, BOOLEAN_VALUES);
            case "nametagvisibility" -> Suggestions.matching(typed, NAME_TAG_VALUES);
            default -> List.of();
        };
    }

    private List<String> teamNames() {
        return scoreboards.teams().stream().map(Team::name).sorted().toList();
    }
}
