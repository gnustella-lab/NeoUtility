package com.neoutility.manager;

import com.neoutility.core.NeoUtilityPlugin;
import com.neoutility.data.PlayerData;
import com.neoutility.menu.MenuType;
import com.neoutility.menu.NeoMenuHolder;
import com.neoutility.util.Text;
import java.util.Arrays;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

public class BackpackManager {
    private final NeoUtilityPlugin plugin;

    public BackpackManager(NeoUtilityPlugin plugin) {
        this.plugin = plugin;
    }

    public void open(Player player) {
        if (!plugin.getConfig().getBoolean("backpack.enabled", true)) {
            Text.send(player, plugin.getConfig(), "&cA mochila esta desativada.");
            return;
        }
        if (!player.hasPermission("neoutility.backpack")) {
            Text.send(player, plugin.getConfig(), "&cVoce nao tem permissao.");
            return;
        }
        if (plugin.getConfig().getBoolean("backpack.block-in-combat", true) && plugin.combat().isInCombat(player)) {
            Text.send(player, plugin.getConfig(), "&cVoce nao pode abrir a mochila em combate.");
            return;
        }
        int size = sizeFor(player);
        Inventory inventory = Bukkit.createInventory(new NeoMenuHolder(MenuType.BACKPACK, player.getUniqueId(), ""), size, Text.color("&8Mochila"));
        ItemStack[] stored = plugin.data().get(player).backpackContents();
        for (int i = 0; i < Math.min(size, stored.length); i++) {
            inventory.setItem(i, stored[i]);
        }
        player.openInventory(inventory);
    }

    public void handleClose(InventoryCloseEvent event) {
        if (!(event.getPlayer() instanceof Player player)) {
            return;
        }
        if (!(event.getInventory().getHolder() instanceof NeoMenuHolder holder) || holder.type() != MenuType.BACKPACK) {
            return;
        }
        PlayerData data = plugin.data().get(player);
        ItemStack[] stored = Arrays.copyOf(data.backpackContents(), 54);
        Arrays.fill(stored, null);
        ItemStack[] contents = event.getInventory().getContents();
        for (int i = 0; i < Math.min(contents.length, stored.length); i++) {
            ItemStack item = contents[i];
            stored[i] = item == null || item.getType() == Material.AIR ? null : item;
        }
        data.setBackpackContents(stored);
        plugin.data().save(data);
    }

    public int sizeFor(Player player) {
        int size = plugin.getConfig().getInt("backpack.default-size", 27);
        ConfigurationSection sizes = plugin.getConfig().getConfigurationSection("backpack.sizes");
        if (sizes != null) {
            for (String permission : sizes.getKeys(false)) {
                if (player.hasPermission(permission)) {
                    size = Math.max(size, sizes.getInt(permission));
                }
            }
        }
        return Math.max(9, Math.min(54, ((size + 8) / 9) * 9));
    }
}
