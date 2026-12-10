package space.nows.tube.server.command;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import net.minestom.server.coordinate.Pos;
import net.minestom.testing.Env;
import net.minestom.testing.EnvTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import space.nows.tube.api.Server;
import space.nows.tube.api.command.CommandSender;
import space.nows.tube.server.access.PermissionService;
import space.nows.tube.server.command.builtin.BuiltinCommands;
import space.nows.tube.server.player.PlayerAdapter;
import space.nows.tube.server.player.PlayerService;
import space.nows.tube.server.scoreboard.ScoreboardService;
import space.nows.tube.server.world.WorldAdapter;
import space.nows.tube.server.world.WorldService;

import java.lang.reflect.Proxy;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

@EnvTest
class TitleTeamCommandsTest {

    @TempDir
    Path directory;

    private record Setup(CommandService commands, PlayerAdapter player, ScoreboardService scoreboards) {
    }

    private Setup setup(Env env) {
        WorldService worlds = new WorldService(directory, "main");
        PermissionService permissions = new PermissionService(directory);
        PlayerService players = new PlayerService(worlds, permissions);
        PlayerAdapter player = players.wrap(env.createPlayer(((WorldAdapter) worlds.defaultWorld()).instance(), new Pos(10, 42, 10)));
        permissions.setOp(player.uuid(), player.name(), true);
        ScoreboardService scoreboards = new ScoreboardService(players);
        Server server = (Server) Proxy.newProxyInstance(Server.class.getClassLoader(), new Class<?>[] {Server.class}, (proxy, method, args) -> switch (method.getName()) {
            case "players" -> List.copyOf(players.online());
            case "worlds" -> worlds;
            case "scoreboards" -> scoreboards;
            default -> null;
        });
        CommandService commands = new CommandService(players);
        new BuiltinCommands(server, commands, null, null, null, null, false).registerAll();
        return new Setup(commands, player, scoreboards);
    }

    private static List<String> run(Setup setup, String line) {
        List<String> messages = new ArrayList<>();
        PlayerAdapter player = setup.player();
        CommandSender recorder = (CommandSender) Proxy.newProxyInstance(CommandSender.class.getClassLoader(),
                new Class<?>[] {CommandSender.class, space.nows.tube.api.entity.player.Player.class}, (proxy, method, args) -> {
                    if (method.getName().equals("sendMessage") && args[0] instanceof Component component) {
                        messages.add(PlainTextComponentSerializer.plainText().serialize(component));
                        return null;
                    }
                    if (method.getName().equals("sendMessage")) {
                        messages.add(String.valueOf(args[0]));
                        return null;
                    }
                    return method.invoke(player, args);
                });
        setup.commands().dispatch(recorder, line);
        return messages;
    }

    @Test
    void titleCommandTargetsPlayersAndSuggestsActions(Env env) {
        Setup setup = setup(env);

        assertEquals(List.of("actionbar", "clear", "reset", "subtitle", "times", "title"),
                setup.commands().suggest(setup.player(), "title @s "));
        run(setup, "title @s title <red>Hello");
    }

    @Test
    void teamCommandCreatesConfiguresAndMovesMembers(Env env) {
        Setup setup = setup(env);

        run(setup, "team add helpers <gold>Helpers");
        var helpers = setup.scoreboards().team("helpers").orElseThrow();
        assertEquals("Helpers", PlainTextComponentSerializer.plainText().serialize(helpers.displayName()));
        run(setup, "team join helpers @s");
        assertTrue(helpers.hasMember(setup.player()));
        run(setup, "team modify helpers prefix <gray>[H] ");
        assertEquals("[H]", PlainTextComponentSerializer.plainText().serialize(helpers.prefix()));

        assertTrue(setup.commands().suggest(setup.player(), "team ").contains("add"));
        run(setup, "team add runners");
        var runners = setup.scoreboards().team("runners").orElseThrow();
        run(setup, "team join runners " + setup.player().name().toLowerCase(java.util.Locale.ROOT));
        assertFalse(helpers.hasMember(setup.player()));
        assertTrue(runners.hasMember(setup.player()));
        run(setup, "team leave @s");
        assertFalse(runners.hasMember(setup.player()));
        run(setup, "team remove helpers");
        assertTrue(setup.scoreboards().team("helpers").isEmpty());
    }
}
