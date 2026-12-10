package space.nows.tube.server.connection;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minestom.server.coordinate.Pos;
import net.minestom.server.event.player.AsyncPlayerConfigurationEvent;
import net.minestom.testing.Env;
import net.minestom.testing.EnvTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import space.nows.tube.api.entity.player.GameMode;
import space.nows.tube.server.access.AccessControl;
import space.nows.tube.server.access.BanList;
import space.nows.tube.server.access.PermissionService;
import space.nows.tube.server.access.Profiles;
import space.nows.tube.server.access.UserCache;
import space.nows.tube.server.access.Whitelist;
import space.nows.tube.server.config.ServerSettings;
import space.nows.tube.server.player.PlayerDataStore;
import space.nows.tube.server.player.PlayerService;
import space.nows.tube.server.world.WorldService;

import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

@EnvTest
class LoginHandlerTest {

    @TempDir
    Path directory;

    @Test
    void remembersProfilesForPlayersDeniedByWhitelist(Env env) {
        WorldService worlds = new WorldService(directory, "main");
        PlayerService players = new PlayerService(worlds, new PermissionService(directory));
        UserCache userCache = new UserCache(directory);
        AccessControl access = new AccessControl(new Whitelist(directory, true), new BanList(directory));
        LoginHandler handler = new LoginHandler(settings(), () -> GameMode.SURVIVAL, access, userCache, players,
                new PlayerDataStore(directory), worlds, Optional.empty(), ignored -> {
                });
        var player = env.createPlayer(env.createFlatInstance(), new Pos(0, 40, 0));
        Profiles profiles = new Profiles(List::of, userCache);

        assertFalse(profiles.find(player.getUsername()).isPresent());

        handler.configure(new AsyncPlayerConfigurationEvent(player, false));

        var profile = profiles.find(player.getUsername());
        assertTrue(profile.isPresent());
        assertEquals(player.getUuid(), profile.orElseThrow().uuid());
    }

    private static ServerSettings settings() {
        return new ServerSettings(
                new ServerSettings.Connection("", 25565, false, 20, false, false, false),
                new ServerSettings.Network(-1, 0, false),
                new ServerSettings.Status("Test", true, false),
                new ServerSettings.Level("main", "flat", "0", 10, 0, 60),
                new ServerSettings.Gameplay(GameMode.SURVIVAL, false, ServerSettings.Difficulty.NORMAL, false, 0, false),
                new ServerSettings.Access(true, true),
                new ServerSettings.Rcon(false, 25575, "", false),
                new ServerSettings.Query(false, 25565),
                new ServerSettings.ResourcePack("", "", "", "", false),
                new ServerSettings.Watchdog(60));
    }
}
