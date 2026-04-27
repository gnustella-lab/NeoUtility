package com.neoutility.manager;

import com.neoutility.core.NeoUtilityPlugin;
import com.neoutility.data.PlayerData;
import com.neoutility.model.HomeData;
import com.neoutility.util.LocationUtil;
import com.neoutility.util.Text;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import org.bukkit.Location;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;

public class HomeManager {
    private final NeoUtilityPlugin plugin;
    private final Map<UUID, Long> cooldowns = new HashMap<>();

    public HomeManager(NeoUtilityPlugin plugin) {
        this.plugin = plugin;
    }

    public void setHome(Player player, String name) {
        if (!enabled(player)) {
            return;
        }
        String key = normalize(name);
        if (key.isBlank()) {
            Text.send(player, plugin.getConfig(), "&cUse um nome valido.");
            return;
        }
        PlayerData data = plugin.data().get(player);
        int limit = getLimit(player);
        if (!data.homes().containsKey(key) && limit >= 0 && data.homes().size() >= limit) {
            Text.send(player, plugin.getConfig(), "&cVoce atingiu o limite de homes (&f" + limit + "&c).");
            return;
        }
        Location location = player.getLocation();
        String biome = location.getBlock().getBiome().name();
        data.homes().put(key, new HomeData(key, location, biome, System.currentTimeMillis()));
        plugin.data().save(data);
        Text.send(player, plugin.getConfig(), "&aHome &f" + key + " &asalva em &f" + LocationUtil.shortBlock(location) + "&a.");
    }

    public void deleteHome(Player player, String name) {
        if (!enabled(player)) {
            return;
        }
        String key = normalize(name);
        PlayerData data = plugin.data().get(player);
        if (data.homes().remove(key) == null) {
            Text.send(player, plugin.getConfig(), "&cHome nao encontrada.");
            return;
        }
        plugin.data().save(data);
        Text.send(player, plugin.getConfig(), "&aHome &f" + key + " &aremovida.");
    }

    public void teleport(Player player, String name) {
        if (!enabled(player)) {
            return;
        }
        Long until = cooldowns.get(player.getUniqueId());
        if (until != null && until > System.currentTimeMillis()) {
            Text.send(player, plugin.getConfig(), "&cAguarde &f" + ((until - System.currentTimeMillis()) / 1000L) + "s &cpara usar home novamente.");
            return;
        }
        String key = normalize(name);
        PlayerData data = plugin.data().get(player);
        HomeData home = data.homes().get(key);
        if (home == null) {
            Text.send(player, plugin.getConfig(), "&cHome nao encontrada.");
            return;
        }
        home.markVisited();
        plugin.data().save(data);
        int cooldown = plugin.getConfig().getInt("homes.teleport-cooldown", 30);
        cooldowns.put(player.getUniqueId(), System.currentTimeMillis() + cooldown * 1000L);
        plugin.teleports().request(
                player,
                home.location(),
                plugin.getConfig().getInt("homes.teleport-delay", 5),
                plugin.getConfig().getBoolean("homes.cancel-on-move", true),
                "home " + home.name()
        );
    }

    public int getLimit(Player player) {
        if (player.hasPermission("neoutility.home.unlimited") || player.hasPermission("neoutility.admin")) {
            return -1;
        }
        int limit = plugin.getConfig().getInt("homes.default-limit", 2);
        ConfigurationSection ranks = plugin.getConfig().getConfigurationSection("homes.rank-limits");
        if (ranks != null) {
            for (String rank : ranks.getKeys(false)) {
                int value = ranks.getInt(rank);
                if (value < 0 && (player.hasPermission("neoutility.rank." + rank) || player.hasPermission("neoutility.home." + rank))) {
                    return -1;
                }
                if (value >= 0 && (player.hasPermission("neoutility.rank." + rank) || player.hasPermission("neoutility.home." + value))) {
                    limit = Math.max(limit, value);
                }
            }
        }
        return limit;
    }

    private boolean enabled(Player player) {
        if (!plugin.getConfig().getBoolean("homes.enabled", true)) {
            Text.send(player, plugin.getConfig(), "&cO sistema de homes esta desativado.");
            return false;
        }
        if (!player.hasPermission("neoutility.home")) {
            Text.send(player, plugin.getConfig(), "&cVoce nao tem permissao.");
            return false;
        }
        return true;
    }

    private String normalize(String name) {
        return name.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_-]", "");
    }
}
