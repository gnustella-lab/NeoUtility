package com.neoutility.manager;

import com.neoutility.core.NeoUtilityPlugin;
import com.neoutility.menu.MenuType;
import com.neoutility.menu.NeoMenuHolder;
import com.neoutility.model.DeathChestRecord;
import com.neoutility.util.LocationUtil;
import com.neoutility.util.Text;
import com.neoutility.util.TimeUtil;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

public class DeathChestManager {
    private final NeoUtilityPlugin plugin;
    private final File file;
    private final Map<String, DeathChestRecord> records = new HashMap<>();
    private final Map<String, String> byBlock = new HashMap<>();
    private final Map<UUID, String> latestByOwner = new HashMap<>();

    public DeathChestManager(NeoUtilityPlugin plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "deathchests.yml");
        load();
    }

    public void load() {
        records.clear();
        byBlock.clear();
        latestByOwner.clear();
        if (!file.exists()) {
            return;
        }
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
        ConfigurationSection section = yaml.getConfigurationSection("deathchests");
        if (section == null) {
            return;
        }
        for (String id : section.getKeys(false)) {
            DeathChestRecord record = DeathChestRecord.read(id, section.getConfigurationSection(id));
            if (record == null || record.isExpired() || record.isEmpty()) {
                continue;
            }
            records.put(id, record);
            byBlock.put(LocationUtil.blockKey(record.location()), id);
            latestByOwner.put(record.owner(), id);
            if (record.location().getBlock().getType() != Material.CHEST) {
                record.location().getBlock().setType(Material.CHEST);
            }
            spawnHologram(record);
        }
    }

    public void save() {
        YamlConfiguration yaml = new YamlConfiguration();
        for (Map.Entry<String, DeathChestRecord> entry : records.entrySet()) {
            entry.getValue().write(yaml.createSection("deathchests." + entry.getKey()));
        }
        try {
            yaml.save(file);
        } catch (IOException exception) {
            plugin.getLogger().warning("Nao foi possivel salvar deathchests.yml: " + exception.getMessage());
        }
    }

    public void handleDeath(PlayerDeathEvent event) {
        Player player = event.getEntity();
        if (!plugin.getConfig().getBoolean("deathchest.enabled", true) || !player.hasPermission("neoutility.deathchest")) {
            return;
        }
        if (event.getDrops().isEmpty()) {
            return;
        }
        Location spot = findSpot(player.getLocation());
        if (spot == null) {
            Text.send(player, plugin.getConfig(), "&cNao foi possivel criar um death chest neste local.");
            return;
        }

        List<ItemStack> drops = new ArrayList<>(event.getDrops());
        event.getDrops().clear();
        spot.getBlock().setType(Material.CHEST);

        ItemStack[] contents = new ItemStack[54];
        int index = 0;
        for (ItemStack item : drops) {
            if (index < contents.length) {
                contents[index++] = item;
            } else {
                player.getWorld().dropItemNaturally(spot, item);
            }
        }

        long expiresAt = System.currentTimeMillis() + plugin.getConfig().getInt("deathchest.expire-time", 900) * 1000L;
        DeathChestRecord record = new DeathChestRecord(UUID.randomUUID().toString(), player.getUniqueId(), player.getName(), spot.getBlock().getLocation(), expiresAt, contents);
        records.put(record.id(), record);
        byBlock.put(LocationUtil.blockKey(record.location()), record.id());
        latestByOwner.put(player.getUniqueId(), record.id());
        spawnHologram(record);
        save();

        Text.send(player, plugin.getConfig(), "&cVoce morreu em &f" + LocationUtil.shortBlock(player.getLocation()) + "&c.");
        Text.send(player, plugin.getConfig(), "&eSeus itens foram protegidos por &f" + TimeUtil.compactDuration(plugin.getConfig().getInt("deathchest.expire-time", 900)) + "&e.");
        Text.send(player, plugin.getConfig(), "&fUse &b/deathchest &fpara ver o local.");
    }

    public void handleInteract(PlayerInteractEvent event) {
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK || event.getClickedBlock() == null) {
            return;
        }
        String id = byBlock.get(LocationUtil.blockKey(event.getClickedBlock().getLocation()));
        if (id == null) {
            return;
        }
        DeathChestRecord record = records.get(id);
        if (record == null) {
            return;
        }
        event.setCancelled(true);
        Player player = event.getPlayer();
        if (plugin.getConfig().getBoolean("deathchest.protect-from-others", true)
                && !record.owner().equals(player.getUniqueId())
                && !player.hasPermission("neoutility.admin.deathchest")) {
            Text.send(player, plugin.getConfig(), "&cApenas o dono pode abrir este death chest.");
            return;
        }
        open(player, record);
    }

    public void handleClose(InventoryCloseEvent event) {
        if (!(event.getInventory().getHolder() instanceof NeoMenuHolder holder) || holder.type() != MenuType.DEATH_CHEST) {
            return;
        }
        DeathChestRecord record = records.get(holder.key());
        if (record == null) {
            return;
        }
        record.setContents(event.getInventory().getContents());
        if (record.isEmpty()) {
            remove(record, false);
        } else {
            save();
        }
    }

    public void show(Player player, boolean teleport) {
        String id = latestByOwner.get(player.getUniqueId());
        DeathChestRecord record = id == null ? null : records.get(id);
        if (record == null || record.isExpired()) {
            Text.send(player, plugin.getConfig(), "&cVoce nao tem death chest ativo.");
            return;
        }
        if (!teleport) {
            Text.send(player, plugin.getConfig(), "&fDeath chest em &b" + LocationUtil.shortBlock(record.location()) + " &7(" + record.location().getWorld().getName() + ")");
            Text.send(player, plugin.getConfig(), "&fExpira em &e" + TimeUtil.compactDuration((record.expiresAt() - System.currentTimeMillis()) / 1000L) + "&f.");
            return;
        }
        double cost = plugin.getConfig().getDouble("deathchest.teleport-cost", 0.0);
        if (cost > 0) {
            if (!plugin.economy().isAvailable()) {
                Text.send(player, plugin.getConfig(), "&cEconomia indisponivel para teleportar.");
                return;
            }
            if (!plugin.economy().withdraw(player, cost)) {
                Text.send(player, plugin.getConfig(), "&cVoce precisa de &f" + Text.money(cost) + " &cpara teleportar ao death chest.");
                return;
            }
        }
        plugin.teleports().request(player, record.location().clone().add(0.5, 1.0, 0.5), 0, false, "death chest");
    }

    public void tickExpirations() {
        Iterator<DeathChestRecord> iterator = new ArrayList<>(records.values()).iterator();
        while (iterator.hasNext()) {
            DeathChestRecord record = iterator.next();
            if (record.isExpired()) {
                remove(record, true);
            }
        }
    }

    public int activeCount() {
        return records.size();
    }

    public void removeHolograms() {
        for (DeathChestRecord record : records.values()) {
            removeHologram(record);
        }
    }

    private void open(Player player, DeathChestRecord record) {
        Inventory inventory = Bukkit.createInventory(new NeoMenuHolder(MenuType.DEATH_CHEST, record.owner(), record.id()), 54, Text.color("&8Death Chest"));
        inventory.setContents(record.contents());
        player.openInventory(inventory);
    }

    private void remove(DeathChestRecord record, boolean dropContents) {
        records.remove(record.id());
        byBlock.remove(LocationUtil.blockKey(record.location()));
        if (record.id().equals(latestByOwner.get(record.owner()))) {
            latestByOwner.remove(record.owner());
        }
        if (dropContents) {
            World world = record.location().getWorld();
            for (ItemStack item : record.contents()) {
                if (item != null && !item.getType().isAir()) {
                    world.dropItemNaturally(record.location().clone().add(0.5, 0.5, 0.5), item);
                }
            }
        }
        if (record.location().getBlock().getType() == Material.CHEST) {
            record.location().getBlock().setType(Material.AIR);
        }
        removeHologram(record);
        save();
    }

    private Location findSpot(Location deathLocation) {
        World world = deathLocation.getWorld();
        int baseX = deathLocation.getBlockX();
        int baseY = Math.max(world.getMinHeight(), Math.min(world.getMaxHeight() - 1, deathLocation.getBlockY()));
        int baseZ = deathLocation.getBlockZ();
        for (int y = 0; y <= 2; y++) {
            for (int radius = 0; radius <= 2; radius++) {
                for (int x = -radius; x <= radius; x++) {
                    for (int z = -radius; z <= radius; z++) {
                        Block block = world.getBlockAt(baseX + x, baseY + y, baseZ + z);
                        if (block.getType().isAir() || block.isPassable()) {
                            return block.getLocation();
                        }
                    }
                }
            }
        }
        return null;
    }

    private void spawnHologram(DeathChestRecord record) {
        if (!plugin.getConfig().getBoolean("deathchest.show-hologram", true)) {
            return;
        }
        removeHologram(record);
        ArmorStand stand = record.location().getWorld().spawn(record.location().clone().add(0.5, 1.15, 0.5), ArmorStand.class, entity -> {
            entity.setVisible(false);
            entity.setGravity(false);
            entity.setMarker(true);
            entity.setSmall(true);
            entity.setPersistent(false);
            entity.setCustomName(Text.color("&cDeath Chest de " + record.ownerName()));
            entity.setCustomNameVisible(true);
        });
        record.setHologramId(stand.getUniqueId());
    }

    private void removeHologram(DeathChestRecord record) {
        UUID hologramId = record.hologramId();
        if (hologramId == null) {
            return;
        }
        Entity entity = Bukkit.getEntity(hologramId);
        if (entity != null) {
            entity.remove();
        }
        record.setHologramId(null);
    }
}
