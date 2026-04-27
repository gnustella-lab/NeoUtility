package com.neoutility.manager;

import com.neoutility.core.NeoUtilityPlugin;
import com.neoutility.model.WarpData;
import com.neoutility.util.Text;
import java.io.File;
import java.io.IOException;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import org.bukkit.Location;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

public class WarpManager {
    private final NeoUtilityPlugin plugin;
    private final File file;
    private final Map<String, WarpData> warps = new LinkedHashMap<>();
    private final Map<String, Long> cooldowns = new HashMap<>();

    public WarpManager(NeoUtilityPlugin plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "warps.yml");
        load();
    }

    public void load() {
        warps.clear();
        if (!file.exists()) {
            return;
        }
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
        ConfigurationSection section = yaml.getConfigurationSection("warps");
        if (section == null) {
            return;
        }
        for (String key : section.getKeys(false)) {
            WarpData warp = WarpData.read(key, section.getConfigurationSection(key));
            if (warp != null) {
                warps.put(key.toLowerCase(Locale.ROOT), warp);
            }
        }
    }

    public void save() {
        YamlConfiguration yaml = new YamlConfiguration();
        for (Map.Entry<String, WarpData> entry : warps.entrySet()) {
            ConfigurationSection section = yaml.createSection("warps." + entry.getKey());
            entry.getValue().write(section);
        }
        try {
            yaml.save(file);
        } catch (IOException exception) {
            plugin.getLogger().warning("Nao foi possivel salvar warps.yml: " + exception.getMessage());
        }
    }

    public void setWarp(Player player, String name) {
        if (!player.hasPermission("neoutility.admin")) {
            Text.send(player, plugin.getConfig(), "&cVoce nao tem permissao.");
            return;
        }
        String key = normalize(name);
        if (key.isBlank()) {
            Text.send(player, plugin.getConfig(), "&cUse um nome valido.");
            return;
        }
        WarpData warp = new WarpData(key, player.getLocation());
        warp.setCooldown(plugin.getConfig().getInt("warps.default-cooldown", 10));
        warp.setCost(plugin.getConfig().getDouble("warps.default-cost", 0.0));
        warps.put(key, warp);
        save();
        Text.send(player, plugin.getConfig(), "&aWarp &f" + key + " &acriado.");
    }

    public void deleteWarp(Player player, String name) {
        if (!player.hasPermission("neoutility.admin")) {
            Text.send(player, plugin.getConfig(), "&cVoce nao tem permissao.");
            return;
        }
        String key = normalize(name);
        if (warps.remove(key) == null) {
            Text.send(player, plugin.getConfig(), "&cWarp nao encontrado.");
            return;
        }
        save();
        Text.send(player, plugin.getConfig(), "&aWarp &f" + key + " &aremovido.");
    }

    public void teleport(Player player, String name) {
        if (!plugin.getConfig().getBoolean("warps.enabled", true)) {
            Text.send(player, plugin.getConfig(), "&cWarps estao desativados.");
            return;
        }
        String key = normalize(name);
        WarpData warp = warps.get(key);
        if (warp == null) {
            Text.send(player, plugin.getConfig(), "&cWarp nao encontrado.");
            return;
        }
        if (!warp.permission().isBlank() && !player.hasPermission(warp.permission())) {
            Text.send(player, plugin.getConfig(), "&cVoce nao tem permissao para este warp.");
            return;
        }
        String cooldownKey = player.getUniqueId() + ":" + key;
        Long until = cooldowns.get(cooldownKey);
        if (until != null && until > System.currentTimeMillis()) {
            Text.send(player, plugin.getConfig(), "&cAguarde &f" + ((until - System.currentTimeMillis()) / 1000L) + "s &cpara usar este warp.");
            return;
        }
        if (warp.cost() > 0) {
            if (!plugin.economy().isAvailable()) {
                Text.send(player, plugin.getConfig(), "&cEconomia indisponivel para cobrar este warp.");
                return;
            }
            if (!plugin.economy().withdraw(player, warp.cost())) {
                Text.send(player, plugin.getConfig(), "&cVoce precisa de &f" + Text.money(warp.cost()) + " &cpara usar este warp.");
                return;
            }
        }
        cooldowns.put(cooldownKey, System.currentTimeMillis() + warp.cooldown() * 1000L);
        plugin.teleports().request(player, warp.location(), 0, false, "warp " + warp.name());
    }

    public WarpData get(String name) {
        return warps.get(normalize(name));
    }

    public Collection<WarpData> all() {
        return warps.values();
    }

    private String normalize(String name) {
        return name.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_-]", "");
    }
}
