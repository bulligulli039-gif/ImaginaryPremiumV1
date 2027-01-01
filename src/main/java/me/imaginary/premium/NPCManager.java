package me.imaginary.premium;

import net.citizensnpcs.api.CitizensAPI;
import net.citizensnpcs.api.npc.NPC;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class NPCManager {
    private final Map<UUID,NPC> npcs = new HashMap<>();
    private final AppearanceManager appearance;

    public NPCManager(AppearanceManager appearance) { this.appearance = appearance; }

    public boolean spawn(Player player, String mode) {
        remove(player);
        String name = NameGenerator.generate();
        NPC npc = CitizensAPI.getNPCRegistry().createNPC(EntityType.PLAYER, name);
        if (mode.equalsIgnoreCase("copy")) appearance.applyCopy(npc, player);
        else appearance.applyRandom(npc);
        boolean ok = npc.spawn(player.getLocation().clone().add(2,0,0));
        if (!ok) { npc.destroy(); NameGenerator.release(name); return false; }
        npcs.put(player.getUniqueId(), npc);
        return true;
    }

    public void remove(Player player) {
        NPC npc = npcs.remove(player.getUniqueId());
        if (npc != null) {
            String name = npc.getName();
            if (npc.isSpawned()) npc.despawn();
            npc.destroy();
            NameGenerator.release(name);
        }
    }

    public boolean hasNPC(Player player) { return npcs.containsKey(player.getUniqueId()); }

    public void removeAll() {
        for (NPC npc : npcs.values()) {
            if (npc.isSpawned()) npc.despawn();
            npc.destroy();
            NameGenerator.release(npc.getName());
        }
        npcs.clear();
    }
}
