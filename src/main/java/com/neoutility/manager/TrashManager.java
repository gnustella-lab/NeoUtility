package com.neoutility.manager;

import com.neoutility.core.NeoUtilityPlugin;
import com.neoutility.menu.MenuType;
import com.neoutility.menu.NeoMenuHolder;
import com.neoutility.util.ItemBuilder;
import com.neoutility.util.ItemUtil;
import com.neoutility.util.Text;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

public class TrashManager {
    private static final int INPUT_END = 44;
    private final NeoUtilityPlugin plugin;
    private final Map<UUID, TrashSession> sessions = new HashMap<>();
    private final Map<UUID, TrashSnapshot> history = new HashMap<>();

    public TrashManager(NeoUtilityPlugin plugin) {
        this.plugin = plugin;
    }

    public void open(Player player) {
        if (!plugin.getConfig().getBoolean("trash.enabled", true)) {
            Text.send(player, plugin.getConfig(), "&cA lixeira esta desativada.");
            return;
        }
        if (!player.hasPermission("neoutility.trash")) {
            Text.send(player, plugin.getConfig(), "&cVoce nao tem permissao.");
            return;
        }
        Inventory inventory = Bukkit.createInventory(new NeoMenuHolder(MenuType.TRASH, player.getUniqueId(), ""), 54, Text.color("&8Lixeira Segura"));
        drawButtons(inventory);
        sessions.put(player.getUniqueId(), new TrashSession(false));
        player.openInventory(inventory);
    }

    public void undo(Player player) {
        TrashSnapshot snapshot = history.get(player.getUniqueId());
        if (snapshot == null || snapshot.expiresAt() < System.currentTimeMillis()) {
            history.remove(player.getUniqueId());
            Text.send(player, plugin.getConfig(), "&cNao ha itens recentes para recuperar.");
            return;
        }
        for (ItemStack item : snapshot.items()) {
            HashMap<Integer, ItemStack> leftovers = player.getInventory().addItem(item);
            leftovers.values().forEach(leftover -> player.getWorld().dropItemNaturally(player.getLocation(), leftover));
        }
        history.remove(player.getUniqueId());
        Text.send(player, plugin.getConfig(), "&aItens da lixeira recuperados.");
    }

    public void handleClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }
        if (!(event.getInventory().getHolder() instanceof NeoMenuHolder holder) || holder.type() != MenuType.TRASH) {
            return;
        }
        int raw = event.getRawSlot();
        if (raw >= event.getInventory().getSize()) {
            return;
        }
        if (raw > INPUT_END) {
            event.setCancelled(true);
            if (raw == 45) {
                undo(player);
            } else if (raw == 49) {
                confirm(player, event.getInventory());
                player.closeInventory();
            } else if (raw == 53) {
                player.closeInventory();
            }
        }
    }

    public void handleDrag(InventoryDragEvent event) {
        if (!(event.getInventory().getHolder() instanceof NeoMenuHolder holder) || holder.type() != MenuType.TRASH) {
            return;
        }
        for (int slot : event.getRawSlots()) {
            if (slot < event.getInventory().getSize() && slot > INPUT_END) {
                event.setCancelled(true);
                return;
            }
        }
    }

    public void handleClose(InventoryCloseEvent event) {
        if (!(event.getPlayer() instanceof Player player)) {
            return;
        }
        if (!(event.getInventory().getHolder() instanceof NeoMenuHolder holder) || holder.type() != MenuType.TRASH) {
            return;
        }
        TrashSession session = sessions.remove(player.getUniqueId());
        if (session == null || session.confirmed()) {
            return;
        }
        for (int i = 0; i <= INPUT_END; i++) {
            ItemStack item = event.getInventory().getItem(i);
            if (ItemUtil.isEmpty(item)) {
                continue;
            }
            HashMap<Integer, ItemStack> leftovers = player.getInventory().addItem(item);
            leftovers.values().forEach(leftover -> player.getWorld().dropItemNaturally(player.getLocation(), leftover));
        }
    }

    private void confirm(Player player, Inventory inventory) {
        List<ItemStack> deleted = new ArrayList<>();
        int protectedCount = 0;
        for (int i = 0; i <= INPUT_END; i++) {
            ItemStack item = inventory.getItem(i);
            if (ItemUtil.isEmpty(item)) {
                continue;
            }
            if (plugin.getConfig().getBoolean("trash.protect-rare-items", true) && ItemUtil.isProtectedRare(item, plugin.getConfig())) {
                protectedCount += item.getAmount();
                HashMap<Integer, ItemStack> leftovers = player.getInventory().addItem(item);
                leftovers.values().forEach(leftover -> player.getWorld().dropItemNaturally(player.getLocation(), leftover));
            } else {
                deleted.add(item.clone());
            }
            inventory.setItem(i, null);
        }
        sessions.put(player.getUniqueId(), new TrashSession(true));
        if (!deleted.isEmpty()) {
            long expiresAt = System.currentTimeMillis() + plugin.getConfig().getInt("trash.undo-time", 300) * 1000L;
            history.put(player.getUniqueId(), new TrashSnapshot(deleted, expiresAt));
            int amount = deleted.stream().mapToInt(ItemStack::getAmount).sum();
            Text.send(player, plugin.getConfig(), "&aVoce descartou &f" + amount + " &aitens. Use &f/trash undo &apara recuperar.");
        }
        if (protectedCount > 0) {
            Text.send(player, plugin.getConfig(), "&e" + protectedCount + " itens valiosos foram devolvidos.");
        }
    }

    private void drawButtons(Inventory inventory) {
        inventory.setItem(45, new ItemBuilder(Material.CHEST).name("&aRecuperar").lore("&7Recupera a ultima lixeira.").build());
        inventory.setItem(49, new ItemBuilder(Material.LIME_STAINED_GLASS_PANE).name("&aConfirmar descarte").lore("&7Apaga os itens colocados acima.").build());
        inventory.setItem(53, new ItemBuilder(Material.BARRIER).name("&cFechar").build());
        for (int i = 46; i <= 52; i++) {
            if (i == 49) {
                continue;
            }
            inventory.setItem(i, new ItemBuilder(Material.GRAY_STAINED_GLASS_PANE).name(" ").build());
        }
    }

    private record TrashSession(boolean confirmed) {
    }

    private record TrashSnapshot(List<ItemStack> items, long expiresAt) {
    }
}
