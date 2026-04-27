package com.neoutility.model;

import com.neoutility.util.LocationUtil;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import org.bukkit.Location;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.inventory.ItemStack;

public class DeathChestRecord {
    private final String id;
    private final UUID owner;
    private final String ownerName;
    private final Location location;
    private final long expiresAt;
    private ItemStack[] contents;
    private UUID hologramId;

    public DeathChestRecord(String id, UUID owner, String ownerName, Location location, long expiresAt, ItemStack[] contents) {
        this.id = id;
        this.owner = owner;
        this.ownerName = ownerName;
        this.location = location;
        this.expiresAt = expiresAt;
        this.contents = contents;
    }

    public String id() {
        return id;
    }

    public UUID owner() {
        return owner;
    }

    public String ownerName() {
        return ownerName;
    }

    public Location location() {
        return location;
    }

    public long expiresAt() {
        return expiresAt;
    }

    public ItemStack[] contents() {
        return contents;
    }

    public void setContents(ItemStack[] contents) {
        this.contents = contents;
    }

    public UUID hologramId() {
        return hologramId;
    }

    public void setHologramId(UUID hologramId) {
        this.hologramId = hologramId;
    }

    public boolean isExpired() {
        return expiresAt <= System.currentTimeMillis();
    }

    public boolean isEmpty() {
        for (ItemStack item : contents) {
            if (item != null && !item.getType().isAir() && item.getAmount() > 0) {
                return false;
            }
        }
        return true;
    }

    public void write(ConfigurationSection section) {
        section.set("owner", owner.toString());
        section.set("owner-name", ownerName);
        section.set("expires-at", expiresAt);
        LocationUtil.write(section.createSection("location"), location);
        section.set("contents", Arrays.asList(contents));
    }

    public static DeathChestRecord read(String id, ConfigurationSection section) {
        if (section == null) {
            return null;
        }
        Location location = LocationUtil.read(section.getConfigurationSection("location"));
        if (location == null) {
            return null;
        }
        UUID owner;
        try {
            owner = UUID.fromString(section.getString("owner", ""));
        } catch (IllegalArgumentException exception) {
            return null;
        }
        ItemStack[] contents = new ItemStack[54];
        List<?> raw = section.getList("contents");
        if (raw != null) {
            for (int i = 0; i < Math.min(raw.size(), contents.length); i++) {
                Object value = raw.get(i);
                if (value instanceof ItemStack item) {
                    contents[i] = item;
                }
            }
        }
        return new DeathChestRecord(id, owner, section.getString("owner-name", "Jogador"), location, section.getLong("expires-at"), contents);
    }
}
