package space.nows.tube.server.access;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import space.nows.tube.api.permission.PermissionDefault;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.UUID;

class PermissionServiceTest {

    private static final UUID ALICE = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final UUID BOB = UUID.fromString("00000000-0000-0000-0000-000000000002");
    private static final UUID CAROL = UUID.fromString("00000000-0000-0000-0000-000000000003");

    @TempDir
    Path directory;

    @Test
    void operatorsHaveEveryPermission() {
        PermissionService service = new PermissionService(directory);
        assertFalse(service.has(ALICE, "any.thing"));

        service.setOp(ALICE, "Alice", true);

        assertTrue(service.isOp(ALICE));
        assertTrue(service.has(ALICE, "any.thing"));
        assertFalse(service.has(BOB, "any.thing"));
    }

    @Test
    void grantsSupportExactAndWildcardNodes() {
        PermissionService service = new PermissionService(directory);
        service.grant(ALICE, "shop.buy");
        service.grant(BOB, "shop.*");

        assertTrue(service.has(ALICE, "shop.buy"));
        assertFalse(service.has(ALICE, "shop.sell"));
        assertTrue(service.has(BOB, "shop.sell"));
        assertFalse(service.has(BOB, "other.sell"));

        service.revoke(ALICE, "shop.buy");
        assertFalse(service.has(ALICE, "shop.buy"));
    }

    @Test
    void survivesARestart() {
        PermissionService first = new PermissionService(directory);
        first.setOp(ALICE, "Alice", true);
        first.grant(BOB, "shop.buy");

        PermissionService second = new PermissionService(directory);

        assertTrue(second.isOp(ALICE));
        assertTrue(second.has(BOB, "shop.buy"));
        second.setOp(ALICE, "Alice", false);
        assertFalse(new PermissionService(directory).isOp(ALICE));
    }

    @Test
    void preservesConfiguredOperatorMetadataWhenSaving() throws IOException {
        Path opsFile = directory.resolve("ops.json");
        Files.writeString(opsFile, """
                [{"uuid":"00000000-0000-0000-0000-000000000001","name":"Alice","level":1,"bypassesPlayerLimit":true}]
                """);

        PermissionService service = new PermissionService(directory);
        service.setOp(BOB, "Bob", true);

        JsonArray savedOps = JsonParser.parseString(Files.readString(opsFile)).getAsJsonArray();
        JsonObject alice = savedOps.get(0).getAsJsonObject();
        assertEquals(1, alice.get("level").getAsInt());
        assertTrue(alice.get("bypassesPlayerLimit").getAsBoolean());
    }

    @Test
    void operatorLevelRestrictsOperatorAndAdminPermissions() throws IOException {
        Files.writeString(directory.resolve("ops.json"), """
                [
                  {"uuid":"00000000-0000-0000-0000-000000000001","name":"Alice","level":2},
                  {"uuid":"00000000-0000-0000-0000-000000000002","name":"Bob","level":3},
                  {"uuid":"00000000-0000-0000-0000-000000000003","name":"Carol","level":4}
                ]
                """);
        PermissionService service = new PermissionService(directory);

        assertFalse(service.has(ALICE, "tube.op"));
        assertFalse(service.has(ALICE, "tube.kick"));
        assertFalse(service.has(ALICE, "tube.ban"));
        assertFalse(service.has(ALICE, "tube.whitelist"));
        assertFalse(service.has(ALICE, "tube.admin"));
        assertTrue(service.has(BOB, "tube.op"));
        assertTrue(service.has(BOB, "tube.kick"));
        assertTrue(service.has(BOB, "tube.ban"));
        assertTrue(service.has(BOB, "tube.whitelist"));
        assertFalse(service.has(BOB, "tube.admin"));
        assertTrue(service.has(CAROL, "tube.op"));
        assertTrue(service.has(CAROL, "tube.admin"));
    }

    @Test
    void definedPermissionsFollowTheirDefault() {
        PermissionService service = new PermissionService(directory);
        service.define("shop.use", PermissionDefault.TRUE, Map.of());
        service.define("shop.admin", PermissionDefault.OP, Map.of());
        service.define("shop.guest", PermissionDefault.NOT_OP, Map.of());
        service.setOp(BOB, "Bob", true);

        assertTrue(service.has(ALICE, "shop.use"));
        assertFalse(service.has(ALICE, "shop.admin"));
        assertTrue(service.has(ALICE, "shop.guest"));
        assertTrue(service.has(BOB, "shop.admin"));

        service.undefine("shop.use");
        assertFalse(service.has(ALICE, "shop.use"));
    }

    @Test
    void childrenFollowTheirParent() {
        PermissionService service = new PermissionService(directory);
        service.define("shop.staff", PermissionDefault.FALSE, Map.of("shop.sell", true, "shop.close", false));
        service.define("shop.everyone", PermissionDefault.TRUE, Map.of("shop.buy", true));

        assertTrue(service.has(ALICE, "shop.buy"));
        assertFalse(service.has(ALICE, "shop.sell"));
        service.grant(ALICE, "shop.staff");
        assertTrue(service.has(ALICE, "shop.sell"));
        assertFalse(service.has(ALICE, "shop.close"));
    }
}
