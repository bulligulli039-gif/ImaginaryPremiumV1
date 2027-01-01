package me.imaginary.premium;

import net.citizensnpcs.api.npc.NPC;
import net.citizensnpcs.api.trait.trait.Equipment;
import net.citizensnpcs.api.trait.trait.Equipment.EquipmentSlot;
import net.citizensnpcs.trait.SkinTrait;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import java.util.concurrent.ThreadLocalRandom;

public class AppearanceManager {
    private final String[] skins = {"Notch","jeb_","Dinnerbone","Grumm","MHF_Pig","MHF_Blaze","MHF_Cow","MHF_Skeleton","MHF_Villager"};
    private final Material[][] armor = {
        {Material.LEATHER_HELMET,Material.LEATHER_CHESTPLATE,Material.LEATHER_LEGGINGS,Material.LEATHER_BOOTS},
        {Material.IRON_HELMET,Material.IRON_CHESTPLATE,Material.IRON_LEGGINGS,Material.IRON_BOOTS},
        {Material.GOLDEN_HELMET,Material.GOLDEN_CHESTPLATE,Material.GOLDEN_LEGGINGS,Material.GOLDEN_BOOTS},
        {Material.DIAMOND_HELMET,Material.DIAMOND_CHESTPLATE,Material.DIAMOND_LEGGINGS,Material.DIAMOND_BOOTS},
        {Material.NETHERITE_HELMET,Material.NETHERITE_CHESTPLATE,Material.NETHERITE_LEGGINGS,Material.NETHERITE_BOOTS}
    };
    private final Material[] items = {Material.DIAMOND_SWORD,Material.IRON_SWORD,Material.DIAMOND_PICKAXE,Material.IRON_PICKAXE,Material.BOW,Material.SHIELD,Material.TOTEM_OF_UNDYING};

    public void applyRandom(NPC npc) {
        npc.getOrAddTrait(SkinTrait.class).setSkinName(skins[ThreadLocalRandom.current().nextInt(skins.length)], true);
        Equipment eq = npc.getOrAddTrait(Equipment.class);
        int i = ThreadLocalRandom.current().nextInt(armor.length);
        eq.set(EquipmentSlot.HELMET, new ItemStack(armor[i][0]));
        eq.set(EquipmentSlot.CHESTPLATE, new ItemStack(armor[i][1]));
        eq.set(EquipmentSlot.LEGGINGS, new ItemStack(armor[i][2]));
        eq.set(EquipmentSlot.BOOTS, new ItemStack(armor[i][3]));
        eq.set(EquipmentSlot.HAND, new ItemStack(items[ThreadLocalRandom.current().nextInt(items.length)]));
    }

    public void applyCopy(NPC npc, Player player) {
        npc.getOrAddTrait(SkinTrait.class).setSkinName(player.getName(), true);
        Equipment eq = npc.getOrAddTrait(Equipment.class);
        eq.set(EquipmentSlot.HELMET, copy(player.getInventory().getHelmet()));
        eq.set(EquipmentSlot.CHESTPLATE, copy(player.getInventory().getChestplate()));
        eq.set(EquipmentSlot.LEGGINGS, copy(player.getInventory().getLeggings()));
        eq.set(EquipmentSlot.BOOTS, copy(player.getInventory().getBoots()));
        eq.set(EquipmentSlot.HAND, copy(player.getInventory().getItemInMainHand()));
    }

    private ItemStack copy(ItemStack item) {
        return item == null || item.getType().isAir() ? null : item.clone();
    }
}
