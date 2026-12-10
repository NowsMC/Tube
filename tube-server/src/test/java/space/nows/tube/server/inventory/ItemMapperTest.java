package space.nows.tube.server.inventory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import net.minestom.server.Auth;
import net.minestom.server.MinecraftServer;
import net.minestom.server.component.DataComponents;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import space.nows.tube.api.inventory.ItemStack;

import java.util.Map;

class ItemMapperTest {

    @BeforeAll
    static void initMinestom() {
        MinecraftServer.init(new Auth.Offline());
    }

    @Test
    void enchantmentsAndDamageSurviveTheRoundTrip() {
        ItemStack original = ItemStack.of("diamond_sword").withEnchantments(Map.of("sharpness", 3, "minecraft:unbreaking", 2)).withDamage(12);

        ItemStack back = ItemMapper.fromMinestom(ItemMapper.toMinestom(original));

        assertEquals(Map.of("minecraft:sharpness", 3, "minecraft:unbreaking", 2), back.enchantments());
        assertEquals(12, back.damage());
        assertEquals("minecraft:diamond_sword", back.type());
    }

    @Test
    void enchantedBooksUseStoredEnchantments() {
        ItemStack original = ItemStack.of("enchanted_book").withEnchantments(Map.of("minecraft:mending", 1));

        var nativeBook = ItemMapper.toMinestom(original);
        ItemStack back = ItemMapper.fromMinestom(nativeBook);

        assertFalse(nativeBook.get(DataComponents.STORED_ENCHANTMENTS).enchantments().isEmpty());
        assertEquals(Map.of("minecraft:mending", 1), back.enchantments());
    }
}
