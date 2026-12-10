package space.nows.tube.bukkit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.kyori.adventure.text.Component;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import space.nows.tube.api.event.player.PlayerChatEvent;
import space.nows.tube.api.event.player.PlayerJoinEvent;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

class BukkitLayerTest {

    private static final String PLUGIN = """
            package demo;

            import org.bukkit.command.Command;
            import org.bukkit.command.CommandSender;
            import org.bukkit.event.EventHandler;
            import org.bukkit.event.EventPriority;
            import org.bukkit.event.Listener;
            import org.bukkit.event.block.BlockBreakEvent;
            import org.bukkit.event.entity.EntityPickupItemEvent;
            import org.bukkit.event.inventory.InventoryClickEvent;
            import org.bukkit.event.player.AsyncPlayerChatEvent;
            import org.bukkit.event.player.AsyncPlayerPreLoginEvent;
            import org.bukkit.event.player.PlayerDropItemEvent;
            import org.bukkit.event.player.PlayerMoveEvent;
            import org.bukkit.event.player.PlayerJoinEvent;
            import org.bukkit.event.player.PlayerRespawnEvent;
            import org.bukkit.Location;
            import org.bukkit.Material;
            import org.bukkit.plugin.java.JavaPlugin;

            import java.io.IOException;
            import java.nio.file.Files;
            import java.nio.file.StandardOpenOption;

            public final class Demo extends JavaPlugin implements Listener {

                private void log(String line) {
                    try {
                        getDataFolder().mkdirs();
                        Files.writeString(getDataFolder().toPath().resolve("log.txt"), line + "\\n", StandardOpenOption.CREATE, StandardOpenOption.APPEND);
                    } catch (IOException e) {
                        throw new IllegalStateException(e);
                    }
                }

                @Override
                public void onLoad() {
                    log("load");
                }

                @Override
                public void onEnable() {
                    saveDefaultConfig();
                    log("enable:" + getConfig().getString("greeting") + ":" + getServer().getName());
                    getServer().getPluginManager().registerEvents(this, this);
                    getServer().getMessenger().registerOutgoingPluginChannel(this, "BungeeCord");
                    getServer().getMessenger().registerIncomingPluginChannel(this, "demo:chan", (channel, player, message) -> log("message:" + channel + ":" + player.getName() + ":" + new String(message)));
                    getCommand("demo").setExecutor((CommandSender sender, Command command, String label, String[] args) -> {
                        sender.sendMessage("demo " + label + " " + String.join(",", args));
                        return true;
                    });
                    getServer().getScheduler().runTaskLater(this, () -> log("scheduled"), 1L);
                }

                @Override
                public void onDisable() {
                    log("disable");
                }

                @EventHandler
                public void onJoin(PlayerJoinEvent event) {
                    log("join:" + event.getPlayer().getName() + ":" + event.getPlayer().getUniqueId().equals(event.getPlayer().getUniqueId()));
                }

                @EventHandler
                public void onBreak(BlockBreakEvent event) {
                    log("break:" + event.getBlock().getX() + "," + event.getBlock().getY() + "," + event.getBlock().getZ() + ":" + event.getPlayer().getName());
                    if (event.getBlock().getX() == 13) {
                        event.setCancelled(true);
                    }
                    if (event.getBlock().getX() == 7) {
                        event.setDropItems(false);
                    }
                }

                @EventHandler
                public void onDeath(org.bukkit.event.entity.PlayerDeathEvent event) {
                    log("death:" + event.getDrops().size() + ":" + event.getDroppedExp());
                    event.getDrops().clear();
                    event.getDrops().add(new org.bukkit.inventory.ItemStack(org.bukkit.Material.DIAMOND));
                    event.setDroppedExp(3);
                }

                @EventHandler
                public void onDamage(org.bukkit.event.entity.EntityDamageEvent event) {
                    event.setDamage(event.getDamage() + 1);
                }

                @EventHandler
                public void onSneak(org.bukkit.event.player.PlayerToggleSneakEvent event) {
                    log("sneak:" + event.getPlayer().getName() + ":" + event.isSneaking() + ":" + event.getPlayer().isSneaking());
                }

                @EventHandler
                public void onSprint(org.bukkit.event.player.PlayerToggleSprintEvent event) {
                    log("sprint:" + event.isSprinting());
                }

                @EventHandler
                public void onGlide(org.bukkit.event.entity.EntityToggleGlideEvent event) {
                    log("glide:" + event.getEntity().getName() + ":" + event.isGliding());
                }

                @EventHandler
                public void onMove(PlayerMoveEvent event) {
                    event.setCancelled(event.getTo().getX() > 100);
                }

                @EventHandler
                public void onClick(InventoryClickEvent event) {
                    event.setCancelled(event.getSlot() == 5 && event.getCurrentItem() != null && event.getCurrentItem().getAmount() == 3);
                }

                @EventHandler
                public void onPreLogin(AsyncPlayerPreLoginEvent event) {
                    if (event.getName().startsWith("Bad")) {
                        event.disallow(AsyncPlayerPreLoginEvent.Result.KICK_OTHER, "Go away " + event.getName());
                    }
                }

                @EventHandler
                public void onDrop(PlayerDropItemEvent event) {
                    event.setCancelled(event.getItemDrop().getItemStack().getAmount() == 64);
                }

                @EventHandler
                public void onPickup(EntityPickupItemEvent event) {
                    event.setCancelled(event.getItem().getItemStack().getType() == Material.DIAMOND);
                }

                @EventHandler
                public void onRespawn(PlayerRespawnEvent event) {
                    event.setRespawnLocation(new Location(event.getRespawnLocation().getWorld(), 10, 70, 10));
                }

                @EventHandler(priority = EventPriority.HIGH)
                public void onChat(AsyncPlayerChatEvent event) {
                    if (event.getMessage().contains("blocked")) {
                        event.setCancelled(true);
                    } else {
                        event.setMessage(event.getMessage().toUpperCase());
                    }
                }
            }
            """;

    private static final String DESCRIPTOR = """
            name: Demo
            version: 1.2.3
            main: demo.Demo
            api-version: '1.13'
            provides: [DemoAlias]
            commands:
              demo:
                description: demo command
                aliases: [dm]
            """;

    @TempDir
    Path directory;

    private StubServer stub;
    private BukkitRuntime runtime;

    @BeforeEach
    void startLayer() throws IOException {
        BukkitRuntime.forgetInstalledServer();
        Path plugins = Files.createDirectories(directory.resolve("plugins"));
        PluginJars.build(plugins, "demo.jar", DESCRIPTOR, "demo.Demo", PLUGIN, "config.yml", "greeting: hello\n");
        stub = new StubServer();
        runtime = BukkitRuntime.install(stub.server, plugins);
        runtime.loadPlugins();
        runtime.useCurrentThreadAsTickThread();
    }

    @AfterEach
    void stopLayer() {
        if (runtime != null) {
            runtime.shutdown();
        }
    }

    private List<String> log() throws IOException {
        return Files.readAllLines(directory.resolve("plugins/Demo/log.txt"));
    }

    @Test
    void loadsAndEnablesPluginsWithTheirConfig() throws IOException {
        assertEquals(List.of("load", "enable:hello:Tube"), log());
        assertEquals(1, runtime.pluginManager().getPlugins().length);
        assertTrue(runtime.pluginManager().getPlugin("Demo").isEnabled());
        assertEquals("1.2.3", runtime.pluginManager().getPlugin("Demo").getDescription().getVersion());
        assertEquals(List.of("DemoAlias"), runtime.pluginManager().getPlugin("Demo").getDescription().getProvides());
        assertEquals(List.of(new space.nows.tube.api.plugin.PluginStatus("Demo", "1.2.3",
                space.nows.tube.api.plugin.PluginStatus.Api.BUKKIT, true, List.of("DemoAlias"))),
                stub.server.pluginStatuses());
    }

    @Test
    void bukkitWorldReadsAndWritesRandomTickSpeed() {
        java.util.concurrent.atomic.AtomicInteger speed = new java.util.concurrent.atomic.AtomicInteger(3);
        var tubeWorld = (space.nows.tube.api.world.World) java.lang.reflect.Proxy.newProxyInstance(getClass().getClassLoader(),
                new Class<?>[] {space.nows.tube.api.world.World.class}, (proxy, method, args) -> switch (method.getName()) {
                    case "randomTickSpeed" -> speed.get();
                    case "setRandomTickSpeed" -> {
                        speed.set((int) args[0]);
                        yield null;
                    }
                    case "name" -> "world";
                    default -> null;
                });
        var world = new space.nows.tube.bukkit.world.BukkitWorld(runtime, tubeWorld);

        assertEquals("3", world.getGameRuleValue("randomTickSpeed"));
        assertTrue(world.setGameRuleValue("randomTickSpeed", "12"));
        assertEquals("12", world.getGameRuleValue("randomTickSpeed"));
        assertFalse(world.setGameRuleValue("randomTickSpeed", "fast"));
    }

    @Test
    void pluginCommandsAreExposedThroughTubeCommands() {
        assertTrue(stub.commands.names().contains("demo"));
        assertTrue(stub.commands.names().contains("dm"));

        List<String> replies = new ArrayList<>();
        stub.commands.commands.get("dm").execute(StubServer.consoleLike(replies), List.of("a", "b"));

        assertEquals(List.of("demo dm a,b"), replies);
    }

    @Test
    void schedulerTasksRunOnTheTubeScheduler() throws IOException {
        assertEquals(2, log().size());
        stub.scheduler.tick();
        assertEquals("scheduled", log().getLast());
    }

    @Test
    void tubeEventsReachBukkitListeners() throws IOException {
        var player = stub.player("Steve");

        stub.events.post(new PlayerJoinEvent(player));

        assertEquals("join:Steve:true", log().getLast());
    }

    @Test
    void sneakSprintAndGlideChangesReachBukkitListeners() throws IOException {
        var player = stub.player("Steve");

        stub.events.post(new space.nows.tube.api.event.player.PlayerSneakEvent(player, true));
        stub.events.post(new space.nows.tube.api.event.player.PlayerSprintEvent(player, false));
        stub.events.post(new space.nows.tube.api.event.entity.EntityGlideEvent(player, true));

        assertEquals(List.of("sneak:Steve:true:false", "sprint:false", "glide:Steve:true"), log().subList(log().size() - 3, log().size()));
    }

    @Test
    void chatCanBeRewrittenAndCancelledByPlugins() {
        var player = stub.player("Alex");

        PlayerChatEvent rewritten = stub.events.post(new PlayerChatEvent(player, "hello"));
        assertEquals("HELLO", rewritten.message());

        PlayerChatEvent blocked = stub.events.post(new PlayerChatEvent(player, "this is blocked"));
        assertTrue(blocked.isCancelled());
    }

    @Test
    void blockBreaksReachBukkitListenersAndCanBeCancelled() throws IOException {
        var player = stub.player("Steve");
        var world = (space.nows.tube.api.world.World) java.lang.reflect.Proxy.newProxyInstance(getClass().getClassLoader(),
                new Class<?>[] {space.nows.tube.api.world.World.class}, (proxy, method, args) -> method.getName().equals("name") ? "world" : null);

        var allowed = stub.events.post(new space.nows.tube.api.event.block.BlockBreakEvent(player, world, 1, 64, 2, space.nows.tube.api.world.Block.of("stone")));
        var denied = stub.events.post(new space.nows.tube.api.event.block.BlockBreakEvent(player, world, 13, 64, 2, space.nows.tube.api.world.Block.of("stone")));

        assertTrue(!allowed.isCancelled());
        assertTrue(denied.isCancelled());
        assertEquals("break:13,64,2:Steve", log().getLast());
    }

    @Test
    void pluginsChangeDropsDamageAndBlockDrops() throws IOException {
        var player = stub.player("Steve");
        var world = (space.nows.tube.api.world.World) java.lang.reflect.Proxy.newProxyInstance(getClass().getClassLoader(),
                new Class<?>[] {space.nows.tube.api.world.World.class}, (proxy, method, args) -> method.getName().equals("name") ? "world" : null);

        var death = stub.events.post(new space.nows.tube.api.event.entity.EntityDeathEvent(player,
                java.util.List.of(space.nows.tube.api.inventory.ItemStack.of("stone", 3)), 10));
        assertEquals("death:1:10", log().getLast());
        assertEquals(java.util.List.of("minecraft:diamond"), death.drops().stream().map(space.nows.tube.api.inventory.ItemStack::type).toList());
        assertEquals(3, death.experience());

        var damage = stub.events.post(new space.nows.tube.api.event.entity.EntityDamageEvent(player, 4));
        assertEquals(5, damage.damage());

        var noDrops = stub.events.post(new space.nows.tube.api.event.block.BlockBreakEvent(player, world, 7, 64, 2, space.nows.tube.api.world.Block.of("stone")));
        assertTrue(!noDrops.dropItems());
    }

    @Test
    void playerMovesCanBeCancelled() {
        var player = stub.player("Steve");
        var world = (space.nows.tube.api.world.World) java.lang.reflect.Proxy.newProxyInstance(getClass().getClassLoader(),
                new Class<?>[] {space.nows.tube.api.world.World.class}, (proxy, method, args) -> method.getName().equals("name") ? "world" : null);
        var from = new space.nows.tube.api.world.Location(world, 0, 64, 0);

        var allowed = stub.events.post(new space.nows.tube.api.event.player.PlayerMoveEvent(player, from, new space.nows.tube.api.world.Location(world, 5, 64, 0)));
        var denied = stub.events.post(new space.nows.tube.api.event.player.PlayerMoveEvent(player, from, new space.nows.tube.api.world.Location(world, 200, 64, 0)));

        assertTrue(!allowed.isCancelled());
        assertTrue(denied.isCancelled());
    }

    @Test
    void itemDropsAndPickupsCanBeCancelled() {
        var player = stub.player("Steve");

        var keptDrop = stub.events.post(new space.nows.tube.api.event.player.PlayerDropItemEvent(player, droppedItem(space.nows.tube.api.inventory.ItemStack.of("stone", 3))));
        var cancelledDrop = stub.events.post(new space.nows.tube.api.event.player.PlayerDropItemEvent(player, droppedItem(space.nows.tube.api.inventory.ItemStack.of("stone", 64))));
        var keptPickup = stub.events.post(new space.nows.tube.api.event.entity.EntityPickupItemEvent(player, droppedItem(space.nows.tube.api.inventory.ItemStack.of("stone", 1))));
        var cancelledPickup = stub.events.post(new space.nows.tube.api.event.entity.EntityPickupItemEvent(player, droppedItem(space.nows.tube.api.inventory.ItemStack.of("diamond", 1))));

        assertTrue(!keptDrop.isCancelled());
        assertTrue(cancelledDrop.isCancelled());
        assertTrue(!keptPickup.isCancelled());
        assertTrue(cancelledPickup.isCancelled());
    }

    @Test
    void preLoginCanBeDeniedByPlugins() {
        var allowed = stub.events.post(new space.nows.tube.api.event.player.PlayerPreLoginEvent("Steve", java.util.UUID.randomUUID(), null, space.nows.tube.api.entity.player.LoginMode.ONLINE));
        var denied = stub.events.post(new space.nows.tube.api.event.player.PlayerPreLoginEvent("BadGuy", java.util.UUID.randomUUID(), null, space.nows.tube.api.entity.player.LoginMode.OFFLINE));

        assertTrue(allowed.denyReason().isEmpty());
        assertEquals("Go away BadGuy", net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer.plainText().serialize(denied.denyReason().orElseThrow()));
    }

    @Test
    void commandsAddedThroughTheCommandMapReachTube() throws ReflectiveOperationException {
        java.lang.reflect.Field field = org.bukkit.plugin.SimplePluginManager.class.getDeclaredField("commandMap");
        field.setAccessible(true);
        var commandMap = (org.bukkit.command.CommandMap) field.get(org.bukkit.Bukkit.getServer().getPluginManager());
        commandMap.register("demo", new org.bukkit.command.Command("dyn") {
            @Override
            public boolean execute(org.bukkit.command.CommandSender sender, String label, String[] args) {
                sender.sendMessage("dyn " + String.join(",", args));
                return true;
            }
        });
        List<String> replies = new java.util.ArrayList<>();

        stub.commands.commands.get("dyn").execute(StubServer.consoleLike(replies), List.of("x", "y"));

        assertEquals(List.of("dyn x,y"), replies);
    }

    @Test
    void worldCreatorsBecomeTubeWorldOptions() {
        org.bukkit.Bukkit.createWorld(new org.bukkit.WorldCreator("nether").environment(org.bukkit.World.Environment.NETHER).type(org.bukkit.WorldType.FLAT).seed(5));
        org.bukkit.Bukkit.createWorld(new org.bukkit.WorldCreator("custom").generator("SomePlugin:caves").seed(6));

        assertEquals(List.of("nether WorldOptions[generator=tube:flat, seed=5, environment=NETHER]",
                "custom WorldOptions[generator=tube:normal, seed=6, environment=OVERWORLD]"), stub.createdWorlds);
    }

    @Test
    void playersGetTagsAndTitles() {
        var player = runtime.adapters().player(stub.player("Steve"));

        assertTrue(player.addScoreboardTag("guest"));
        player.sendTitle("Hello", "there", 10, 40, 10);

        assertEquals(java.util.Set.of("guest"), player.getScoreboardTags());
        assertTrue(stub.playerMessages.contains("Steve title Hello"));
        assertEquals(0, player.spigot().getPing());
    }

    @Test
    void pluginsCanMoveTheRespawnLocation() {
        var player = stub.player("Steve");
        var world = (space.nows.tube.api.world.World) java.lang.reflect.Proxy.newProxyInstance(getClass().getClassLoader(),
                new Class<?>[] {space.nows.tube.api.world.World.class}, (proxy, method, args) -> method.getName().equals("name") ? "world" : null);

        var respawn = stub.events.post(new space.nows.tube.api.event.player.PlayerRespawnEvent(player, new space.nows.tube.api.world.Location(world, 0, 64, 0)));

        assertEquals(10, respawn.location().x());
        assertEquals(70, respawn.location().y());
        assertEquals("world", respawn.location().world().name());
    }

    private static space.nows.tube.api.inventory.Inventory chestHolding(space.nows.tube.api.inventory.ItemStack item) {
        return (space.nows.tube.api.inventory.Inventory) java.lang.reflect.Proxy.newProxyInstance(BukkitLayerTest.class.getClassLoader(),
                new Class<?>[] {space.nows.tube.api.inventory.Inventory.class}, (proxy, method, args) -> switch (method.getName()) {
                    case "size" -> 27;
                    case "item" -> (Integer) args[0] == 5 ? item : space.nows.tube.api.inventory.ItemStack.AIR;
                    case "equals" -> proxy == args[0];
                    case "hashCode" -> System.identityHashCode(proxy);
                    default -> null;
                });
    }

    private static space.nows.tube.api.entity.ItemEntity droppedItem(space.nows.tube.api.inventory.ItemStack stack) {
        var uuid = java.util.UUID.randomUUID();
        return (space.nows.tube.api.entity.ItemEntity) java.lang.reflect.Proxy.newProxyInstance(BukkitLayerTest.class.getClassLoader(),
                new Class<?>[] {space.nows.tube.api.entity.ItemEntity.class}, (proxy, method, args) -> switch (method.getName()) {
                    case "item" -> stack;
                    case "uuid" -> uuid;
                    case "type" -> "minecraft:item";
                    default -> null;
                });
    }

    @Test
    void inventoryClicksCanBeCancelled() {
        var player = stub.player("Steve");
        var three = chestHolding(space.nows.tube.api.inventory.ItemStack.of("stone", 3));
        var two = chestHolding(space.nows.tube.api.inventory.ItemStack.of("stone", 2));

        var cancelled = stub.events.post(new space.nows.tube.api.event.inventory.InventoryClickEvent(player, three, 5, space.nows.tube.api.inventory.ItemStack.of("stone", 3), space.nows.tube.api.inventory.ClickType.LEFT, -1));
        var kept = stub.events.post(new space.nows.tube.api.event.inventory.InventoryClickEvent(player, two, 5, space.nows.tube.api.inventory.ItemStack.of("stone", 2), space.nows.tube.api.inventory.ClickType.LEFT, -1));

        assertTrue(cancelled.isCancelled());
        assertTrue(!kept.isCancelled());
    }

    @Test
    void pluginMessagesFlowBothWays() throws IOException {
        var player = stub.player("Steve");
        stub.channelHandlers.get("demo:chan").received(player, "demo:chan", "hi".getBytes());
        assertEquals("message:demo:chan:Steve:hi", log().getLast());

        runtime.messenger().send(runtime.pluginManager().getPlugin("Demo"), player, "BungeeCord", "go".getBytes());
        assertEquals("bungeecord:main:go", stub.sentMessages.getLast());
    }

    @Test
    void disablingStopsPluginsAndRemovesBridgedCommands() throws IOException {
        runtime.shutdown();
        runtime = null;

        assertEquals("disable", log().getLast());
        assertTrue(stub.commands.names().isEmpty());
        assertTrue(stub.server.pluginStatuses().isEmpty());
    }

    @SuppressWarnings("unused")
    private static Component unused() {
        return null;
    }
}
