package space.nows.tube.server.player;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import net.kyori.adventure.text.Component;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.network.player.GameProfile;
import net.minestom.testing.Env;
import net.minestom.testing.EnvTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import space.nows.tube.api.entity.player.GameMode;
import space.nows.tube.api.text.Text;
import space.nows.tube.api.world.Location;
import space.nows.tube.server.access.PermissionService;
import space.nows.tube.server.world.WorldAdapter;
import space.nows.tube.server.world.WorldService;

import java.nio.file.Path;
import java.util.UUID;

@EnvTest
class PlayerApiTest {

    @TempDir
    Path directory;

    @Test
    void changesGameModeAndHealth(Env env) {
        WorldService worlds = new WorldService(directory, "main");
        PlayerService players = new PlayerService(worlds, new PermissionService(directory));
        var handle = env.createPlayer(((WorldAdapter) worlds.defaultWorld()).instance(), new Pos(0, 42, 0));
        PlayerAdapter player = players.wrap(handle);

        player.setGameMode(GameMode.CREATIVE);
        player.setHealth(7);

        assertEquals(net.minestom.server.entity.GameMode.CREATIVE, handle.getGameMode());
        assertEquals(GameMode.CREATIVE, player.gameMode());
        assertEquals(7.0, player.health());
    }

    @Test
    void teleportsBetweenWorlds(Env env) {
        WorldService worlds = new WorldService(directory, "main");
        PlayerService players = new PlayerService(worlds, new PermissionService(directory));
        var handle = env.createPlayer(((WorldAdapter) worlds.defaultWorld()).instance(), new Pos(0, 42, 0));
        PlayerAdapter player = players.wrap(handle);
        var other = worlds.load("other");

        player.teleport(new Location(other, 5, 50, 5)).join();

        assertSame(other, player.world());
        assertEquals(5.0, player.location().x());
    }

    @Test
    void sendsRichTextWithoutFailing(Env env) {
        WorldService worlds = new WorldService(directory, "main");
        PlayerAdapter player = new PlayerService(worlds, new PermissionService(directory)).wrap(env.createPlayer(((WorldAdapter) worlds.defaultWorld()).instance(), new Pos(0, 42, 0)));
        player.sendMessage(Text.mini("<green>hello"));
        player.sendActionBar(Text.mini("<gold>bar"));
        player.showTitle(Text.mini("<red>title"), Text.plain("sub"));
    }

    @Test
    void setsIndividualTitlePartsAndTimes(Env env) {
        WorldService worlds = new WorldService(directory, "main");
        PlayerService players = new PlayerService(worlds, new PermissionService(directory));
        var connection = env.createConnection(new GameProfile(UUID.fromString("00000000-0000-0000-0000-0000000000d2"), "TitleTester"));
        var handle = connection.connect(((WorldAdapter) worlds.defaultWorld()).instance(), new Pos(0, 42, 0));
        PlayerAdapter player = players.wrap(handle);
        var titles = connection.trackIncoming(net.minestom.server.network.packet.server.play.SetTitleTextPacket.class);
        var subtitles = connection.trackIncoming(net.minestom.server.network.packet.server.play.SetTitleSubTitlePacket.class);
        var times = connection.trackIncoming(net.minestom.server.network.packet.server.play.SetTitleTimePacket.class);

        player.setTitleText(Component.text("Title"));
        player.setSubtitleText(Component.text("Subtitle"));
        player.setTitleTimes(5, 40, 10);
        env.tick();

        assertEquals(Component.text("Title"), titles.collect().getFirst().title());
        assertEquals(Component.text("Subtitle"), subtitles.collect().getFirst().subtitle());
        var timing = times.collect().getFirst();
        assertEquals(5, timing.fadeIn());
        assertEquals(40, timing.stay());
        assertEquals(10, timing.fadeOut());
    }
}
