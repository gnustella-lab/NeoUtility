package com.neoutility.manager;

import com.neoutility.core.NeoUtilityPlugin;
import com.neoutility.util.LocationUtil;
import com.neoutility.util.Text;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import org.bukkit.Location;
import org.bukkit.block.Biome;
import org.bukkit.entity.Player;
import org.bukkit.util.BiomeSearchResult;

public class BiomeFinderManager {
    private final NeoUtilityPlugin plugin;
    private final Map<UUID, Long> cooldowns = new HashMap<>();

    public BiomeFinderManager(NeoUtilityPlugin plugin) {
        this.plugin = plugin;
    }

    public void find(Player player, String biomeName) {
        if (!enabled(player)) {
            return;
        }
        Biome biome;
        try {
            biome = Biome.valueOf(biomeName.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException exception) {
            Text.send(player, plugin.getConfig(), "&cBioma invalido. Use o nome tecnico, exemplo: &fCHERRY_GROVE&c.");
            return;
        }
        if (plugin.getConfig().getStringList("biomefinder.rare-biomes").contains(biome.name()) && !player.hasPermission("neoutility.findbiome.rare")) {
            Text.send(player, plugin.getConfig(), "&cVoce nao tem permissao para localizar biomas raros.");
            return;
        }
        Long until = cooldowns.get(player.getUniqueId());
        if (until != null && until > System.currentTimeMillis()) {
            Text.send(player, plugin.getConfig(), "&cAguarde &f" + ((until - System.currentTimeMillis()) / 1000L) + "s &cpara procurar outro bioma.");
            return;
        }
        double cost = plugin.getConfig().getDouble("biomefinder.cost", 0.0);
        if (cost > 0) {
            if (!plugin.economy().isAvailable()) {
                Text.send(player, plugin.getConfig(), "&cEconomia indisponivel para cobrar a busca.");
                return;
            }
            if (!plugin.economy().withdraw(player, cost)) {
                Text.send(player, plugin.getConfig(), "&cVoce precisa de &f" + Text.money(cost) + " &cpara localizar biomas.");
                return;
            }
        }
        int radius = plugin.getConfig().getInt("biomefinder.max-radius", 5000);
        int step = Math.max(16, plugin.getConfig().getInt("biomefinder.step", 64));
        Text.send(player, plugin.getConfig(), "&eProcurando bioma. O servidor pode pausar por alguns instantes.");
        BiomeSearchResult result = player.getWorld().locateNearestBiome(player.getLocation(), radius, step, step, biome);
        cooldowns.put(player.getUniqueId(), System.currentTimeMillis() + plugin.getConfig().getInt("biomefinder.cooldown", 300) * 1000L);
        if (result == null) {
            Text.send(player, plugin.getConfig(), "&cBioma nao encontrado em um raio de &f" + radius + " blocos&c.");
            return;
        }
        Location found = result.getLocation();
        int distance = (int) player.getLocation().distance(found);
        Text.send(player, plugin.getConfig(), "&aBioma &f" + biome.name() + " &aencontrado a &f" + distance + " blocos&a.");
        Text.send(player, plugin.getConfig(), "&fCoordenadas aproximadas: &b" + LocationUtil.shortBlock(found));
    }

    private boolean enabled(Player player) {
        if (!plugin.getConfig().getBoolean("biomefinder.enabled", true)) {
            Text.send(player, plugin.getConfig(), "&cO localizador de biomas esta desativado.");
            return false;
        }
        if (!player.hasPermission("neoutility.findbiome")) {
            Text.send(player, plugin.getConfig(), "&cVoce nao tem permissao.");
            return false;
        }
        return true;
    }
}
