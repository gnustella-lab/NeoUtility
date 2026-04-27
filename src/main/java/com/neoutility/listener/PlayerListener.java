package com.neoutility.listener;

import com.neoutility.core.NeoUtilityPlugin;
import com.neoutility.data.PlayerData;
import com.neoutility.util.ItemUtil;
import com.neoutility.util.Text;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.projectiles.ProjectileSource;

public class PlayerListener implements Listener {
    private final NeoUtilityPlugin plugin;
    private final Map<UUID, DropConfirmation> dropConfirmations = new HashMap<>();

    public PlayerListener(NeoUtilityPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        PlayerData data = plugin.data().get(event.getPlayer());
        if (plugin.economy().isAvailable()) {
            plugin.bank().applyDailyInterest(event.getPlayer(), data);
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        plugin.teleports().cancel(event.getPlayer());
        plugin.tpa().cancel(event.getPlayer(), false);
        plugin.data().save(event.getPlayer());
        dropConfirmations.remove(event.getPlayer().getUniqueId());
    }

    @EventHandler
    public void onMove(PlayerMoveEvent event) {
        plugin.teleports().handleMove(event);
    }

    @EventHandler
    public void onDamage(EntityDamageByEntityEvent event) {
        Player victim = event.getEntity() instanceof Player player ? player : null;
        Player attacker = attacker(event.getDamager());
        if (victim == null && attacker == null) {
            return;
        }
        int seconds = plugin.getConfig().getInt("general.combat-tag-seconds", 15);
        if (victim != null) {
            plugin.combat().tag(victim, seconds);
        }
        if (attacker != null) {
            plugin.combat().tag(attacker, seconds);
        }
    }

    @EventHandler
    public void onDeath(PlayerDeathEvent event) {
        plugin.deathChests().handleDeath(event);
    }

    @EventHandler
    public void onInteract(PlayerInteractEvent event) {
        plugin.deathChests().handleInteract(event);
    }

    @EventHandler
    public void onDrop(PlayerDropItemEvent event) {
        Player player = event.getPlayer();
        PlayerData data = plugin.data().get(player);
        if (!data.setting("rare-drop-protection", true)) {
            return;
        }
        ItemStack item = event.getItemDrop().getItemStack();
        if (!ItemUtil.isProtectedRare(item, plugin.getConfig())) {
            return;
        }
        String key = itemKey(item);
        DropConfirmation confirmation = dropConfirmations.get(player.getUniqueId());
        long now = System.currentTimeMillis();
        if (confirmation != null && confirmation.key().equals(key) && confirmation.expiresAt() > now) {
            dropConfirmations.remove(player.getUniqueId());
            return;
        }
        int seconds = plugin.getConfig().getInt("general.rare-drop-confirm-seconds", 3);
        dropConfirmations.put(player.getUniqueId(), new DropConfirmation(key, now + seconds * 1000L));
        event.setCancelled(true);
        Text.send(player, plugin.getConfig(), "&eEste item parece valioso. Pressione Q novamente em ate &f" + seconds + "s &epara confirmar.");
    }

    private Player attacker(Entity entity) {
        if (entity instanceof Player player) {
            return player;
        }
        if (entity instanceof Projectile projectile) {
            ProjectileSource source = projectile.getShooter();
            if (source instanceof Player player) {
                return player;
            }
        }
        return null;
    }

    private String itemKey(ItemStack item) {
        return item.getType().name() + ":" + (item.hasItemMeta() ? item.getItemMeta().hashCode() : 0);
    }

    private record DropConfirmation(String key, long expiresAt) {
    }
}
