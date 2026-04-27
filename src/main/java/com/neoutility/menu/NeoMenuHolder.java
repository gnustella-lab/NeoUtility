package com.neoutility.menu;

import java.util.UUID;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;

public class NeoMenuHolder implements InventoryHolder {
    private final MenuType type;
    private final UUID owner;
    private final String key;

    public NeoMenuHolder(MenuType type, UUID owner, String key) {
        this.type = type;
        this.owner = owner;
        this.key = key;
    }

    public MenuType type() {
        return type;
    }

    public UUID owner() {
        return owner;
    }

    public String key() {
        return key;
    }

    @Override
    public Inventory getInventory() {
        return null;
    }
}
