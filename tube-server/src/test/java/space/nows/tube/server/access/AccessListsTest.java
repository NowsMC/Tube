package space.nows.tube.server.access;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.net.Inet6Address;
import java.net.InetSocketAddress;
import java.net.UnknownHostException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.ZonedDateTime;
import java.util.UUID;

class AccessListsTest {

    private static final UUID ALICE = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final UUID BOB = UUID.fromString("00000000-0000-0000-0000-000000000002");

    @TempDir
    Path directory;

    @Test
    void userCacheFindsNamesIgnoringCaseAndSurvivesRestarts() throws IOException {
        new UserCache(directory).remember(ALICE, "Alice");

        UserCache reloaded = new UserCache(directory);

        assertEquals(ALICE, reloaded.find("aLiCe").orElseThrow());
        assertEquals("Alice", reloaded.name(ALICE).orElseThrow());
        assertTrue(reloaded.find("Nobody").isEmpty());
        assertTrue(Files.readString(directory.resolve("usercache.json")).contains("expiresOn"));
    }

    @Test
    void userCacheIgnoresExpiredEntries() throws IOException {
        String expired = JsonFiles.TIMESTAMP.format(ZonedDateTime.now().minusDays(1));
        Files.writeString(directory.resolve("usercache.json"),
                "[{\"uuid\":\"" + ALICE + "\",\"name\":\"Alice\",\"expiresOn\":\"" + expired + "\"}]");

        assertTrue(new UserCache(directory).find("Alice").isEmpty());
    }

    @Test
    void userCachePrefersTheMostRecentlyRememberedDuplicateName() {
        UserCache cache = new UserCache(directory);
        cache.remember(ALICE, "Bob");
        cache.remember(BOB, "Bob");

        assertEquals(BOB, cache.find("bob").orElseThrow());
    }

    @Test
    void userCacheRemovesExpiredEntriesFromDisk() throws IOException {
        String expired = JsonFiles.TIMESTAMP.format(ZonedDateTime.now().minusDays(1));
        Path file = directory.resolve("usercache.json");
        Files.writeString(file,
                "[{\"uuid\":\"" + ALICE + "\",\"name\":\"Alice\",\"expiresOn\":\"" + expired + "\"}]");

        new UserCache(directory);

        assertFalse(Files.readString(file).contains(ALICE.toString()));
    }

    @Test
    void whitelistPersistsEntries() {
        Whitelist whitelist = new Whitelist(directory, true);
        assertTrue(whitelist.add(ALICE, "Alice"));
        assertFalse(whitelist.add(ALICE, "Alice"));

        Whitelist reloaded = new Whitelist(directory, true);
        assertTrue(reloaded.contains(ALICE));
        assertTrue(reloaded.remove(ALICE));
        assertFalse(new Whitelist(directory, true).contains(ALICE));
    }

    @Test
    void whitelistReloadKeepsExistingEntriesWhenFileIsMalformed() throws IOException {
        Whitelist whitelist = new Whitelist(directory, true);
        whitelist.add(ALICE, "Alice");
        Files.writeString(directory.resolve("whitelist.json"), "{");

        assertThrows(IllegalStateException.class, whitelist::reload);
        assertTrue(whitelist.contains(ALICE));
    }

    @Test
    void bansUseTheVanillaFileFormat() throws IOException {
        BanList bans = new BanList(directory);
        bans.banPlayer(ALICE, "Alice", "griefing", "Console");
        bans.banIp("203.0.113.9", "spam", "Console");

        String players = Files.readString(directory.resolve("banned-players.json"));
        assertTrue(players.contains("\"uuid\": \"" + ALICE + "\""));
        assertTrue(players.contains("\"expires\": \"forever\""));
        assertTrue(players.contains("\"reason\": \"griefing\""));
        assertTrue(Files.readString(directory.resolve("banned-ips.json")).contains("\"ip\": \"203.0.113.9\""));

        BanList reloaded = new BanList(directory);
        assertEquals("griefing", reloaded.player(ALICE).orElseThrow().reason());
        assertTrue(reloaded.ip("203.0.113.9").isPresent());
        assertTrue(reloaded.pardonPlayer(ALICE));
        assertTrue(new BanList(directory).player(ALICE).isEmpty());
    }

    @Test
    void banReloadKeepsExistingEntriesWhenAFileIsMalformed() throws IOException {
        BanList bans = new BanList(directory);
        bans.banPlayer(ALICE, "Alice", "griefing", "Console");
        bans.banIp("203.0.113.9", "spam", "Console");
        Files.writeString(directory.resolve("banned-ips.json"), "{");

        assertThrows(IllegalStateException.class, bans::reload);
        assertTrue(bans.player(ALICE).isPresent());
        assertTrue(bans.ip("203.0.113.9").isPresent());
    }

    @Test
    void expiredBansNoLongerApply() throws IOException {
        String past = JsonFiles.TIMESTAMP.format(ZonedDateTime.now().minusHours(1));
        Files.writeString(directory.resolve("banned-players.json"),
                "[{\"uuid\":\"" + ALICE + "\",\"name\":\"Alice\",\"created\":\"" + past + "\",\"source\":\"Server\",\"expires\":\"" + past + "\",\"reason\":\"old\"}]");

        assertTrue(new BanList(directory).player(ALICE).isEmpty());
    }

    @Test
    void accessControlAppliesBansThenTheWhitelist() {
        BanList bans = new BanList(directory);
        Whitelist whitelist = new Whitelist(directory, false);
        AccessControl access = new AccessControl(whitelist, bans);

        assertTrue(access.deny(ALICE, "198.51.100.1").isEmpty());

        bans.banPlayer(ALICE, "Alice", "griefing", "Console");
        assertEquals("You are banned from this server.\nReason: griefing", text(access, ALICE, "198.51.100.1"));

        bans.banIp("198.51.100.2", "spam", "Console");
        assertEquals("Your IP address is banned from this server.\nReason: spam", text(access, BOB, "198.51.100.2"));

        whitelist.setEnabled(true);
        assertEquals("You are not white-listed on this server!", text(access, BOB, "198.51.100.3"));
        whitelist.add(BOB, "Bob");
        assertTrue(access.deny(BOB, "198.51.100.3").isEmpty());
    }

    @Test
    void ipv6BansMatchEquivalentAddressRepresentations() {
        BanList bans = new BanList(directory);
        AccessControl access = new AccessControl(new Whitelist(directory, false), bans);
        String expandedLoopback = "0:0:0:0:0:0:0:1";

        bans.banIp("::1", "spam", "Console");

        assertEquals("Your IP address is banned from this server.\nReason: spam",
                text(access, BOB, expandedLoopback));
        assertTrue(bans.pardonIp(expandedLoopback));
        assertTrue(bans.ips().isEmpty());
    }

    @Test
    void ipv6BansIgnoreScopeIdentifiersWhenMatching() {
        BanList bans = new BanList(directory);
        AccessControl access = new AccessControl(new Whitelist(directory, false), bans);
        bans.banIp("fe80::1%eth0", "spam", "Console");

        assertEquals("Your IP address is banned from this server.\nReason: spam",
                text(access, BOB, "fe80:0:0:0:0:0:0:1%7"));
    }

    @Test
    void hostStripsScopeIdFromScopedIpv6SocketAddress() throws UnknownHostException {
        byte[] addressBytes = new byte[16];
        addressBytes[0] = (byte) 0xfe;
        addressBytes[1] = (byte) 0x80;
        addressBytes[15] = 1;
        Inet6Address address = Inet6Address.getByAddress(null, addressBytes, 7);

        assertEquals("fe80:0:0:0:0:0:0:1", AccessControl.host(new InetSocketAddress(address, 25565)));
    }

    @Test
    void rejectsMalformedIpBanTargets() {
        BanList bans = new BanList(directory);

        assertThrows(IllegalArgumentException.class, () -> bans.banIp("abc", "spam", "Console"));
        assertThrows(IllegalArgumentException.class, () -> bans.banIp(":::", "spam", "Console"));
    }

    @Test
    void loadedCompressedIpv6BanMatchesExpandedAddress() throws IOException {
        Files.writeString(directory.resolve("banned-ips.json"), "[{\"ip\":\"::1\",\"reason\":\"spam\"}]");
        BanList bans = new BanList(directory);
        AccessControl access = new AccessControl(new Whitelist(directory, false), bans);

        assertEquals("Your IP address is banned from this server.\nReason: spam",
                text(access, BOB, "0:0:0:0:0:0:0:1"));
    }

    private static String text(AccessControl access, UUID uuid, String ip) {
        return PlainTextComponentSerializer.plainText().serialize(access.deny(uuid, ip).orElseThrow());
    }
}
