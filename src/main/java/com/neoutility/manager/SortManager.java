package com.neoutility.manager;

import com.neoutility.core.NeoUtilityPlugin;
import com.neoutility.util.ItemUtil;
import com.neoutility.util.Text;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.Container;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;

public class SortManager {
    private final NeoUtilityPlugin plugin;

    public SortManager(NeoUtilityPlugin plugin) {
        this.plugin = plugin;
    }

    public void sortPlayer(Player player) {
        if (!enabled(player)) {
            return;
        }
        PlayerInventory inventory = player.getInventory();
        ItemStack[] storage = inventory.getStorageContents();
        boolean ignoreHotbar = plugin.data().get(player).setting("ignore-hotbar", plugin.getConfig().getBoolean("sort.ignore-hotbar-by-default", true));
        ItemStack[] sorted = sortArray(storage, ignoreHotbar ? 9 : 0, storage.length);
        inventory.setStorageContents(sorted);
        Text.send(player, plugin.getConfig(), "&aInventario organizado.");
    }

    public void sortTargetChest(Player player) {
        if (!enabled(player)) {
            return;
        }
        Block block = player.getTargetBlockExact(6);
        if (block == null || !(block.getState() instanceof Container container)) {
            Text.send(player, plugin.getConfig(), "&cOlhe para um bau, barril ou shulker a ate 6 blocos.");
            return;
        }
        Inventory inventory = container.getInventory();
        inventory.setContents(sortArray(inventory.getContents(), 0, inventory.getSize()));
        Text.send(player, plugin.getConfig(), "&aContainer organizado.");
    }

    public void sortInventory(Inventory inventory) {
        inventory.setContents(sortArray(inventory.getContents(), 0, inventory.getSize()));
    }

    private ItemStack[] sortArray(ItemStack[] original, int startInclusive, int endExclusive) {
        ItemStack[] result = original.clone();
        List<ItemStack> compact = compact(original, startInclusive, endExclusive);
        compact.sort(Comparator
                .comparingInt(this::category)
                .thenComparing(item -> item.getType().name())
                .thenComparing(item -> item.hasItemMeta() && item.getItemMeta().hasDisplayName() ? item.getItemMeta().getDisplayName() : ""));
        for (int i = startInclusive; i < endExclusive; i++) {
            result[i] = null;
        }
        for (int i = 0; i < compact.size() && startInclusive + i < endExclusive; i++) {
            result[startInclusive + i] = compact.get(i);
        }
        return result;
    }

    private List<ItemStack> compact(ItemStack[] original, int startInclusive, int endExclusive) {
        List<ItemStack> stacks = new ArrayList<>();
        for (int i = startInclusive; i < endExclusive; i++) {
            ItemStack item = original[i];
            if (ItemUtil.isEmpty(item)) {
                continue;
            }
            ItemStack remaining = item.clone();
            for (ItemStack stack : stacks) {
                if (!stack.isSimilar(remaining) || stack.getAmount() >= stack.getMaxStackSize()) {
                    continue;
                }
                int move = Math.min(remaining.getAmount(), stack.getMaxStackSize() - stack.getAmount());
                stack.setAmount(stack.getAmount() + move);
                remaining.setAmount(remaining.getAmount() - move);
                if (remaining.getAmount() <= 0) {
                    break;
                }
            }
            while (remaining.getAmount() > 0) {
                ItemStack next = remaining.clone();
                next.setAmount(Math.min(remaining.getAmount(), next.getMaxStackSize()));
                stacks.add(next);
                remaining.setAmount(remaining.getAmount() - next.getAmount());
            }
        }
        return stacks;
    }

    private int category(ItemStack item) {
        Material material = item.getType();
        String name = material.name();
        if (name.endsWith("_SWORD") || name.endsWith("_AXE") || name.endsWith("_PICKAXE") || name.endsWith("_SHOVEL") || name.endsWith("_HOE") || name.equals("BOW") || name.equals("CROSSBOW") || name.equals("TRIDENT")) {
            return 10;
        }
        if (name.endsWith("_HELMET") || name.endsWith("_CHESTPLATE") || name.endsWith("_LEGGINGS") || name.endsWith("_BOOTS") || name.equals("SHIELD")) {
            return 20;
        }
        if (name.endsWith("_ORE") || name.endsWith("_INGOT") || name.equals("DIAMOND") || name.equals("EMERALD") || name.equals("COAL") || name.equals("REDSTONE")) {
            return 30;
        }
        if (material.isBlock()) {
            return 40;
        }
        if (material.isEdible()) {
            return 50;
        }
        return 100;
    }

    private boolean enabled(Player player) {
        if (!plugin.getConfig().getBoolean("sort.enabled", true)) {
            Text.send(player, plugin.getConfig(), "&cO organizador esta desativado.");
            return false;
        }
        if (!player.hasPermission("neoutility.sort")) {
            Text.send(player, plugin.getConfig(), "&cVoce nao tem permissao.");
            return false;
        }
        return true;
    }
}
