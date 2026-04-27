package com.neoutility.listener;

import com.neoutility.core.NeoUtilityPlugin;
import com.neoutility.menu.MenuType;
import com.neoutility.menu.NeoMenuHolder;
import org.bukkit.block.Container;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;

public class MenuListener implements Listener {
    private final NeoUtilityPlugin plugin;

    public MenuListener(NeoUtilityPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        plugin.trash().handleClick(event);
        plugin.menus().handleClick(event);
    }

    @EventHandler
    public void onDrag(InventoryDragEvent event) {
        plugin.trash().handleDrag(event);
        if (!(event.getInventory().getHolder() instanceof NeoMenuHolder holder)) {
            return;
        }
        if (holder.type() == MenuType.BACKPACK || holder.type() == MenuType.TRASH || holder.type() == MenuType.DEATH_CHEST) {
            return;
        }
        for (int slot : event.getRawSlots()) {
            if (slot < event.getInventory().getSize()) {
                event.setCancelled(true);
                return;
            }
        }
    }

    @EventHandler
    public void onClose(InventoryCloseEvent event) {
        plugin.backpacks().handleClose(event);
        plugin.trash().handleClose(event);
        plugin.deathChests().handleClose(event);

        if (event.getPlayer() instanceof Player player) {
            if (event.getInventory().getHolder() instanceof Container
                    && plugin.data().get(player).setting("auto-chest-sort", false)) {
                plugin.sort().sortInventory(event.getInventory());
            }
            plugin.data().save(player);
        }
    }
}
