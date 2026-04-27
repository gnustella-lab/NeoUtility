package com.neoutility.util;

import java.util.List;
import java.util.Locale;
import org.bukkit.Material;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

public final class ItemUtil {
    private ItemUtil() {
    }

    public static boolean isEmpty(ItemStack item) {
        return item == null || item.getType() == Material.AIR || item.getAmount() <= 0;
    }

    public static boolean isProtectedRare(ItemStack item, FileConfiguration config) {
        if (isEmpty(item)) {
            return false;
        }
        String materialName = item.getType().name();
        List<String> exact = config.getStringList("protected-items.materials");
        if (exact.contains(materialName)) {
            return true;
        }
        for (String contains : config.getStringList("protected-items.material-contains")) {
            if (materialName.contains(contains.toUpperCase(Locale.ROOT))) {
                return true;
            }
        }
        ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            return false;
        }
        if (config.getBoolean("protected-items.protect-enchanted", true) && meta.hasEnchants()) {
            return true;
        }
        if (config.getBoolean("protected-items.protect-renamed", true) && meta.hasDisplayName()) {
            return true;
        }
        return config.getBoolean("protected-items.protect-lore", true) && meta.hasLore();
    }

    public static String friendlyName(Material material) {
        String[] parts = material.name().toLowerCase(Locale.ROOT).split("_");
        StringBuilder builder = new StringBuilder();
        for (String part : parts) {
            if (part.isEmpty()) {
                continue;
            }
            if (!builder.isEmpty()) {
                builder.append(' ');
            }
            builder.append(Character.toUpperCase(part.charAt(0))).append(part.substring(1));
        }
        return builder.toString();
    }
}
