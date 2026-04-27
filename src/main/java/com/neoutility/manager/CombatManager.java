package com.neoutility.manager;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import org.bukkit.entity.Player;

public class CombatManager {
    private final Map<UUID, Long> combatUntil = new HashMap<>();

    public void tag(Player player, int seconds) {
        combatUntil.put(player.getUniqueId(), System.currentTimeMillis() + seconds * 1000L);
    }

    public boolean isInCombat(Player player) {
        Long until = combatUntil.get(player.getUniqueId());
        if (until == null) {
            return false;
        }
        if (until < System.currentTimeMillis()) {
            combatUntil.remove(player.getUniqueId());
            return false;
        }
        return true;
    }

    public long secondsLeft(Player player) {
        Long until = combatUntil.get(player.getUniqueId());
        if (until == null) {
            return 0;
        }
        return Math.max(0, (until - System.currentTimeMillis()) / 1000L);
    }
}
