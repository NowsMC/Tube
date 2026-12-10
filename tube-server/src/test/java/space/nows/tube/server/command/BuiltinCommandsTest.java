package space.nows.tube.server.command;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import net.minestom.server.command.builder.suggestion.SuggestionEntry;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.listener.TabCompleteListener;
import net.minestom.testing.Env;
import net.minestom.testing.EnvTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import space.nows.tube.api.Server;
import space.nows.tube.api.command.CommandSender;
import space.nows.tube.api.inventory.ItemStack;
import space.nows.tube.api.permission.PermissionDefault;
import space.nows.tube.api.plugin.PluginStatus;
import space.nows.tube.api.world.Block;
import space.nows.tube.api.world.World;
import space.nows.tube.server.access.PermissionService;
import space.nows.tube.server.command.builtin.BuiltinCommands;
import space.nows.tube.server.command.support.ExperiencePoints;
import space.nows.tube.server.player.PlayerAdapter;
import space.nows.tube.server.player.PlayerService;
import space.nows.tube.server.world.WorldAdapter;
import space.nows.tube.server.world.WorldService;

import java.lang.reflect.Proxy;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;

@EnvTest
class BuiltinCommandsTest {

    @TempDir
    Path directory;

    private record Setup(CommandService commands, PlayerAdapter player, World world) {
    }

    private Setup setup(Env env, boolean operator) {
        return setup(env, operator, List.of());
    }

    private Setup setup(Env env, boolean operator, Collection<PluginStatus> pluginStatuses) {
        WorldService worlds = new WorldService(directory, "main");
        PermissionService permissions = new PermissionService(directory);
        permissions.define("bukkit.command.plugins", PermissionDefault.TRUE, Map.of());
        PlayerService players = new PlayerService(worlds, permissions);
        CommandService commands = new CommandService(players);
        World world = worlds.defaultWorld();
        PlayerAdapter player = players.wrap(env.createPlayer(((WorldAdapter) world).instance(), new Pos(10, 42, 10)));
        if (operator) {
            permissions.setOp(player.uuid(), player.name(), true);
        }
        Server server = (Server) Proxy.newProxyInstance(Server.class.getClassLoader(), new Class<?>[] {Server.class}, (proxy, method, args) -> switch (method.getName()) {
            case "players" -> List.copyOf(players.online());
            case "worlds" -> worlds;
            case "pluginStatuses" -> List.copyOf(pluginStatuses);
            default -> null;
        });
        new BuiltinCommands(server, commands, null, null, null, null, false).registerAll();
        return new Setup(commands, player, world);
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

    private static List<Component> runComponents(Setup setup, String line) {
        List<Component> messages = new ArrayList<>();
        PlayerAdapter player = setup.player();
        CommandSender recorder = (CommandSender) Proxy.newProxyInstance(CommandSender.class.getClassLoader(),
                new Class<?>[] {CommandSender.class, space.nows.tube.api.entity.player.Player.class}, (proxy, method, args) -> {
                    if (method.getName().equals("sendMessage") && args[0] instanceof Component component) {
                        messages.add(component);
                        return null;
                    }
                    return method.invoke(player, args);
                });
        setup.commands().dispatch(recorder, line);
        return messages;
    }

    private static TextComponent findText(Component component, String content) {
        if (component instanceof TextComponent text && text.content().equals(content)) {
            return text;
        }
        return component.children().stream().map(child -> findText(child, content))
                .filter(java.util.Objects::nonNull).findFirst().orElse(null);
    }

    @Test
    void suggestsGameModesWhileTyping(Env env) {
        Setup setup = setup(env, true);

        assertEquals(List.of("creative"), setup.commands().suggest(setup.player(), "gamemode cr"));
    }

    @Test
    void suggestsItemsByPathWithoutTheNamespace(Env env) {
        Setup setup = setup(env, true);

        List<String> options = setup.commands().suggest(setup.player(), "give " + setup.player().name() + " diamond_sw");

        assertEquals(List.of("minecraft:diamond_sword"), options);
    }

    @Test
    void suggestsOnlinePlayersAndSelectors(Env env) {
        Setup setup = setup(env, true);

        List<String> options = setup.commands().suggest(setup.player(), "tp ");

        assertTrue(options.contains(setup.player().name()));
        assertTrue(options.contains("@s"));
    }

    @Test
    void clientTabCompletionReplacesTheWordBeingTyped(Env env) {
        WorldService worlds = new WorldService(directory, "main");
        PermissionService permissions = new PermissionService(directory);
        PlayerService players = new PlayerService(worlds, permissions);
        CommandService commands = new CommandService(players);
        var minestomPlayer = env.createPlayer(((WorldAdapter) worlds.defaultWorld()).instance(), new Pos(0, 42, 0));
        permissions.setOp(minestomPlayer.getUuid(), minestomPlayer.getUsername(), true);
        Server server = (Server) Proxy.newProxyInstance(Server.class.getClassLoader(), new Class<?>[] {Server.class},
                (proxy, method, args) -> method.getName().equals("players") ? List.copyOf(players.online()) : null);
        new BuiltinCommands(server, commands, null, null, null, null, false).registerAll();

        var suggestion = TabCompleteListener.getSuggestion(minestomPlayer, "/gamemode cr");

        assertEquals(List.of("creative"), suggestion.getEntries().stream().map(SuggestionEntry::getEntry).toList());
        assertEquals(10, suggestion.getStart());
        assertEquals(2, suggestion.getLength());
    }

    @Test
    void suggestsNothingWithoutThePermission(Env env) {
        Setup setup = setup(env, false);

        assertEquals(List.of(), setup.commands().suggest(setup.player(), "gamemode cr"));
    }

    @Test
    void pluginsListsBukkitAndTubeSeparatelyWithStatusAndProvidedNames(Env env) {
        Setup setup = setup(env, false, List.of(
                new PluginStatus("Demo", "1.2.3", PluginStatus.Api.BUKKIT, false, List.of("DemoAlias", "OldDemo")),
                new PluginStatus("SideGate", "2.0.1-tube.1", PluginStatus.Api.TUBE, true, List.of()),
                new PluginStatus("NativeMore", "1.0", PluginStatus.Api.TUBE, true, List.of())));
        List<String> expected = List.of(
                "Bukkit Plugins (1): Demo (DemoAlias, OldDemo)",
                "Tube Plugins (2): NativeMore, SideGate");

        assertEquals(expected, run(setup, "plugins"));
        assertEquals(expected, run(setup, "pl"));

        List<Component> messages = runComponents(setup, "plugins");
        assertEquals(NamedTextColor.RED, findText(messages.getFirst(), "Demo").color());
        assertEquals(NamedTextColor.GREEN, findText(messages.getLast(), "SideGate").color());
    }

    @Test
    void pluginsShowsBothGroupsWhenThereAreNoPlugins(Env env) {
        Setup setup = setup(env, false);

        assertEquals(List.of("Bukkit Plugins (0): ", "Tube Plugins (0): "), run(setup, "plugins"));
    }

    @Test
    void timeSetUsesNamedTimes(Env env) {
        Setup setup = setup(env, true);

        run(setup, "time set night");

        assertEquals(13000, setup.world().time());
    }

    @Test
    void fillCountsChangedBlocks(Env env) {
        Setup setup = setup(env, true);

        List<String> messages = run(setup, "fill 0 70 0 2 70 2 stone");

        assertEquals(List.of("Successfully filled 9 block(s)"), messages);
        assertEquals("minecraft:stone", setup.world().block(1, 70, 1).key());
    }

    @Test
    void fillRefusesHugeAreas(Env env) {
        Setup setup = setup(env, true);

        List<String> messages = run(setup, "fill 0 0 0 100 100 100 stone");

        assertTrue(messages.getFirst().startsWith("Too many blocks"));
    }

    @Test
    void cloneCopiesBlocks(Env env) {
        Setup setup = setup(env, true);
        setup.world().setBlock(0, 80, 0, Block.of("gold_block"));

        run(setup, "clone 0 80 0 0 80 0 5 80 5");

        assertEquals("minecraft:gold_block", setup.world().block(5, 80, 5).key());
    }

    @Test
    void clearRemovesMatchingItems(Env env) {
        Setup setup = setup(env, true);
        setup.player().inventory().add(ItemStack.of("apple", 5));
        setup.player().inventory().add(ItemStack.of("stick", 3));

        List<String> messages = run(setup, "clear @s apple");

        assertEquals(List.of("Removed 5 item(s) from " + setup.player().name()), messages);
        assertEquals("minecraft:stick", setup.player().inventory().item(1).type());
    }

    @Test
    void experiencePointsCarryIntoLevels(Env env) {
        Setup setup = setup(env, true);

        run(setup, "xp add @s 20 points");

        assertEquals(2, setup.player().level());
        assertEquals(20, ExperiencePoints.total(setup.player()));
    }

    @Test
    void experienceQuerySaturatesForVeryHighLevels(Env env) {
        Setup setup = setup(env, true);
        setup.player().setLevel(22_000);

        assertEquals(List.of(setup.player().name() + " has " + Integer.MAX_VALUE + " experience points"),
                run(setup, "xp query @s points"));
    }

    @Test
    void addingLevelsDoesNotOverflowToZero(Env env) {
        Setup setup = setup(env, true);
        setup.player().setLevel(Integer.MAX_VALUE);

        run(setup, "xp add @s 1 levels");

        assertEquals(Integer.MAX_VALUE, setup.player().level());
    }

    @Test
    void giveSplitsAmountsAcrossStacks(Env env) {
        Setup setup = setup(env, true);

        assertEquals(List.of("Gave 65 minecraft:stone to " + setup.player().name()), run(setup, "give @s stone 65"));
        assertEquals(64, setup.player().inventory().item(0).amount());
        assertEquals(1, setup.player().inventory().item(1).amount());
    }

    @Test
    void giveRejectsAmountsAboveOneHundredStacks(Env env) {
        Setup setup = setup(env, true);

        assertEquals(List.of("Amount must be between 1 and 6400"), run(setup, "give @s stone 6401"));
        assertTrue(setup.player().inventory().item(0).isAir());
    }

    @Test
    void giveUsesTheItemsStackSizeForItsLimit(Env env) {
        Setup setup = setup(env, true);

        assertEquals(List.of("Gave 17 minecraft:ender_pearl to " + setup.player().name()),
                run(setup, "give @s ender_pearl 17"));
        assertEquals(16, setup.player().inventory().item(0).amount());
        assertEquals(1, setup.player().inventory().item(1).amount());
        assertEquals(List.of("Amount must be between 1 and 1600"),
                run(setup, "give @s ender_pearl 1601"));
    }

    @Test
    void effectGiveAppliesTheEffect(Env env) {
        Setup setup = setup(env, true);

        run(setup, "effect give @s speed 10 1");

        assertTrue(setup.player().effects().stream().anyMatch(effect -> effect.type().equals("minecraft:speed") && effect.amplifier() == 1));
    }

    @Test
    void setWorldSpawnMovesTheSpawn(Env env) {
        Setup setup = setup(env, true);

        run(setup, "setworldspawn 3 64 4");

        assertEquals(3.5, setup.world().spawn().x());
        assertEquals(64.0, setup.world().spawn().y());
    }

    @Test
    void helpShowsUsageAndAliases(Env env) {
        Setup setup = setup(env, true);

        assertEquals(List.of("/gm", "Usage: /gamemode <survival|creative|adventure|spectator> [player]", "Aliases: gm"), run(setup, "help gm"));
        assertTrue(run(setup, "help").contains("/gamemode"));
        assertEquals(List.of("Unknown command: nothing"), run(setup, "help nothing"));
    }

    @Test
    void helpHidesCommandsWithoutPermission(Env env) {
        Setup setup = setup(env, false);

        assertEquals(List.of("Unknown command: gamemode"), run(setup, "help gamemode"));
        assertTrue(!run(setup, "help").contains("/gamemode"));
    }
}
