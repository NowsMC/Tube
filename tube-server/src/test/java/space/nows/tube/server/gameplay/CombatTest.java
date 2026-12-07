package space.nows.tube.server.gameplay;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minestom.server.component.DataComponents;
import net.minestom.server.coordinate.Pos;
import net.minestom.server.entity.EquipmentSlot;
import net.minestom.server.entity.Player;
import net.minestom.server.instance.Instance;
import net.minestom.server.item.ItemStack;
import net.minestom.server.item.Material;
import net.minestom.server.item.component.EnchantmentList;
import net.minestom.server.item.enchant.Enchantment;
import net.minestom.testing.Env;
import net.minestom.testing.EnvTest;
import org.junit.jupiter.api.Test;

@EnvTest
class CombatTest {

    @Test
    void fireworksDoNotReceiveFireProtectionReduction(Env env) {
        Instance instance = env.createFlatInstance();
        Player player = env.createPlayer(instance, new Pos(0, 40, 0));
        ItemStack fireProtection = ItemStack.of(Material.DIAMOND_HELMET)
                .with(DataComponents.ENCHANTMENTS, new EnchantmentList(Enchantment.FIRE_PROTECTION, 4));
        player.setEquipment(EquipmentSlot.HELMET, fireProtection);

        assertEquals(10, Combat.afterProtection(player, "minecraft:fireworks", 10));
        assertEquals(6.8f, Combat.afterProtection(player, "minecraft:fireball", 10), 0.001f);
    }
}
