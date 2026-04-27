package com.neoutility.manager;

import com.neoutility.util.LocationUtil;
import com.neoutility.util.Text;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;

public class TeleportManager {
    private final JavaPlugin plugin;
    private final Map<UUID, PendingTeleport> pending = new HashMap<>();

    public TeleportManager(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    public void request(Player player, Location destination, int delaySeconds, boolean cancelOnMove, String reason) {
        cancel(player);
        if (delaySeconds <= 0) {
            player.teleport(destination);
            Text.send(player, plugin.getConfig(), "&aTeleportado.");
            return;
        }

        Location origin = player.getLocation().clone();
        Text.send(player, plugin.getConfig(), "&fTeleportando em &b" + delaySeconds + "s&f. Nao se mova.");
        BukkitTask task = Bukkit.getScheduler().runTaskLater(plugin, () -> {
            PendingTeleport current = pending.remove(player.getUniqueId());
            if (current == null) {
                return;
            }
            if (!player.isOnline()) {
                return;
            }
            player.teleport(destination);
            Text.send(player, plugin.getConfig(), "&aTeleportado" + (reason.isBlank() ? "." : " para " + reason + "."));
        }, delaySeconds * 20L);
        pending.put(player.getUniqueId(), new PendingTeleport(origin, cancelOnMove, task));
    }

    public void cancel(Player player) {
        PendingTeleport teleport = pending.remove(player.getUniqueId());
        if (teleport != null) {
            teleport.task().cancel();
        }
    }

    public void handleMove(PlayerMoveEvent event) {
        PendingTeleport teleport = pending.get(event.getPlayer().getUniqueId());
        if (teleport == null || !teleport.cancelOnMove()) {
            return;
        }
        Location to = event.getTo();
        if (to == null) {
            return;
        }
        Location from = teleport.origin();
        if (!LocationUtil.blockKey(from).equals(LocationUtil.blockKey(to))) {
            cancel(event.getPlayer());
            Text.send(event.getPlayer(), plugin.getConfig(), "&cTeleporte cancelado porque voce se moveu.");
        }
    }

    private record PendingTeleport(Location origin, boolean cancelOnMove, BukkitTask task) {
    }
}
