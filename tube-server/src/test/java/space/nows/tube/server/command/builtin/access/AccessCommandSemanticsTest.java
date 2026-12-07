package space.nows.tube.server.command.builtin.access;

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
import space.nows.tube.server.access.BanList;
import space.nows.tube.server.access.PermissionService;
import space.nows.tube.server.access.Profiles;
import space.nows.tube.server.access.UserCache;
import space.nows.tube.server.command.support.Targets;
import space.nows.tube.server.player.MinestomPlayer;
import space.nows.tube.server.player.PlayerService;
import space.nows.tube.server.world.MinestomWorld;
import space.nows.tube.server.world.WorldService;

import java.lang.reflect.Proxy;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@EnvTest
class AccessCommandSemanticsTest {

    @TempDir
    Path directory;

    @Test
    void pardonResolvesRepeatedNamesThroughTheProfileCache() {
        UUID olderProfile = UUID.fromString("00000000-0000-0000-0000-000000000001");
        UUID latestProfile = UUID.fromString("00000000-0000-0000-0000-000000000002");
        UserCache cache = new UserCache(directory);
        cache.remember(olderProfile, "Alex");
        cache.remember(latestProfile, "Alex");
        Profiles profiles = new Profiles(List::of, cache);
        BanList bans = new BanList(directory);
        bans.banPlayer(olderProfile, "Alex", "old ban", "Console");
        bans.banPlayer(latestProfile, "Alex", "current ban", "Console");
        TestSender console = new TestSender("Console");

        new PardonCommand(bans, profiles).execute(console, List.of("Alex"));

        assertTrue(bans.players().stream().anyMatch(ban -> ban.key().equals(olderProfile.toString())));
        assertFalse(bans.players().stream().anyMatch(ban -> ban.key().equals(latestProfile.toString())));
        assertEquals(List.of("Unbanned Alex"), console.messages);
    }

    @Test
    void pardonUsesTheOnlyBanWhenItsProfileIsNotCached() {
        UUID profile = UUID.fromString("00000000-0000-0000-0000-000000000001");
        BanList bans = new BanList(directory);
        bans.banPlayer(profile, "Alex", "old ban", "Console");
        TestSender console = new TestSender("Console");

        new PardonCommand(bans, new Profiles(List::of, new UserCache(directory))).execute(console, List.of("Alex"));

        assertTrue(bans.players().isEmpty());
        assertEquals(List.of("Unbanned Alex"), console.messages);
    }

    @Test
    void pardonDoesNotChooseArbitrarilyBetweenUncachedDuplicateNames() {
        UUID firstProfile = UUID.fromString("00000000-0000-0000-0000-000000000001");
        UUID secondProfile = UUID.fromString("00000000-0000-0000-0000-000000000002");
        BanList bans = new BanList(directory);
        bans.banPlayer(firstProfile, "Alex", "old ban", "Console");
        bans.banPlayer(secondProfile, "Alex", "current ban", "Console");
        TestSender console = new TestSender("Console");

        new PardonCommand(bans, new Profiles(List::of, new UserCache(directory))).execute(console, List.of("Alex"));

        assertEquals(2, bans.players().size());
        assertEquals(List.of("More than one banned profile matches Alex"), console.messages);
    }

    @Test
    void consoleCanBanAllOnlinePlayersWithASelector(Env env) {
        WorldService worlds = new WorldService(directory, "main");
        PlayerService players = new PlayerService(worlds, new PermissionService(directory));
        MinestomWorld world = (MinestomWorld) worlds.defaultWorld();
        MinestomPlayer first = players.wrap(env.createPlayer(world.instance(), new Pos(0, 40, 0)));
        MinestomPlayer second = players.wrap(env.createPlayer(world.instance(), new Pos(2, 40, 0)));
        Server server = (Server) Proxy.newProxyInstance(Server.class.getClassLoader(), new Class<?>[]{Server.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "players" -> List.copyOf(players.online());
                    case "worlds" -> worlds;
                    default -> null;
                });
        BanList bans = new BanList(directory);
        TestSender console = new TestSender("Console");
        Profiles profiles = new Profiles(players::online, new UserCache(directory));

        new BanCommand(bans, profiles, new Targets(server)).execute(console, List.of("@a"));

        assertEquals(2, bans.players().size());
        assertTrue(bans.players().stream().anyMatch(ban -> ban.key().equals(first.uuid().toString())));
        assertTrue(bans.players().stream().anyMatch(ban -> ban.key().equals(second.uuid().toString())));
        assertEquals(List.of("Banned 2 players: " + BanList.DEFAULT_REASON), console.messages);
    }

    private static final class TestSender implements CommandSender {

        private final String name;
        private final List<String> messages = new ArrayList<>();

        private TestSender(String name) {
            this.name = name;
        }

        @Override
        public String name() {
            return name;
        }

        @Override
        public boolean hasPermission(String node) {
            return true;
        }

        @Override
        public void sendMessage(Component message) {
            messages.add(PlainTextComponentSerializer.plainText().serialize(message));
        }
    }
}
