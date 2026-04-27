package com.neoutility.data;

import com.neoutility.model.HomeData;
import java.io.File;
import java.io.IOException;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;

public class PlayerDataManager {
    private final JavaPlugin plugin;
    private final File playersFolder;
    private final Map<UUID, PlayerData> cache = new HashMap<>();

    public PlayerDataManager(JavaPlugin plugin) {
        this.plugin = plugin;
        this.playersFolder = new File(plugin.getDataFolder(), "players");
        if (!playersFolder.exists() && !playersFolder.mkdirs()) {
            plugin.getLogger().warning("Nao foi possivel criar a pasta de dados dos jogadores.");
        }
    }

    public PlayerData get(Player player) {
        PlayerData data = get(player.getUniqueId(), player.getName());
        data.setName(player.getName());
        return data;
    }

    public PlayerData get(UUID uuid, String fallbackName) {
        return cache.computeIfAbsent(uuid, id -> load(id, fallbackName));
    }

    public void save(Player player) {
        save(get(player));
    }

    public void saveAll() {
        for (PlayerData data : cache.values()) {
            save(data);
        }
    }

    private PlayerData load(UUID uuid, String fallbackName) {
        File file = file(uuid);
        PlayerData data = new PlayerData(uuid, fallbackName);
        if (!file.exists()) {
            seedDefaults(data);
            return data;
        }

        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
        data.setName(yaml.getString("name", fallbackName));
        ConfigurationSection homesSection = yaml.getConfigurationSection("homes");
        if (homesSection != null) {
            for (String key : homesSection.getKeys(false)) {
                HomeData home = HomeData.read(key, homesSection.getConfigurationSection(key));
                if (home != null) {
                    data.homes().put(key.toLowerCase(), home);
                }
            }
        }
        ConfigurationSection settingsSection = yaml.getConfigurationSection("settings");
        if (settingsSection != null) {
            for (String key : settingsSection.getKeys(false)) {
                data.setSetting(key, settingsSection.getBoolean(key));
            }
        }
        data.menuOrder().addAll(yaml.getStringList("menu-order"));
        data.setBankBalance(yaml.getDouble("bank.balance", 0.0));
        data.setLastInterestDate(yaml.getString("bank.last-interest-date", ""));
        data.bankHistory().addAll(yaml.getStringList("bank.history"));
        data.addItemsSold(yaml.getLong("stats.items-sold", 0));

        List<?> rawContents = yaml.getList("backpack.contents");
        ItemStack[] contents = new ItemStack[54];
        if (rawContents != null) {
            for (int i = 0; i < Math.min(rawContents.size(), contents.length); i++) {
                Object value = rawContents.get(i);
                if (value instanceof ItemStack item) {
                    contents[i] = item;
                }
            }
        }
        data.setBackpackContents(contents);
        seedDefaults(data);
        return data;
    }

    public void save(PlayerData data) {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.set("name", data.name());
        yaml.set("uuid", data.uuid().toString());
        for (Map.Entry<String, HomeData> entry : data.homes().entrySet()) {
            ConfigurationSection section = yaml.createSection("homes." + entry.getKey());
            entry.getValue().write(section);
        }
        for (Map.Entry<String, Boolean> entry : data.settings().entrySet()) {
            yaml.set("settings." + entry.getKey(), entry.getValue());
        }
        yaml.set("menu-order", data.menuOrder());
        yaml.set("backpack.contents", Arrays.asList(data.backpackContents()));
        yaml.set("bank.balance", data.bankBalance());
        yaml.set("bank.last-interest-date", data.lastInterestDate());
        yaml.set("bank.history", data.bankHistory());
        yaml.set("stats.items-sold", data.itemsSold());
        try {
            yaml.save(file(data.uuid()));
        } catch (IOException exception) {
            plugin.getLogger().warning("Nao foi possivel salvar dados de " + data.uuid() + ": " + exception.getMessage());
        }
    }

    private void seedDefaults(PlayerData data) {
        data.settings().putIfAbsent("tpa", true);
        data.settings().putIfAbsent("sell-messages", true);
        data.settings().putIfAbsent("menu-sounds", true);
        data.settings().putIfAbsent("join-messages", true);
        data.settings().putIfAbsent("auto-chest-sort", false);
        data.settings().putIfAbsent("rare-drop-protection", true);
        data.settings().putIfAbsent("compact-chat", false);
        data.settings().putIfAbsent("ignore-hotbar", plugin.getConfig().getBoolean("sort.ignore-hotbar-by-default", true));

        if (data.menuOrder().isEmpty()) {
            data.menuOrder().addAll(List.of("homes", "warps", "sell", "trash", "backpack", "bank", "tpa", "profile", "settings"));
        }
    }

    private File file(UUID uuid) {
        return new File(playersFolder, uuid + ".yml");
    }
}
