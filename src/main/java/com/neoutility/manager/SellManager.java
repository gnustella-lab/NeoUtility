package com.neoutility.manager;

import com.neoutility.core.NeoUtilityPlugin;
import com.neoutility.util.ItemUtil;
import com.neoutility.util.Text;
import java.util.LinkedHashMap;
import java.util.Map;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;

public class SellManager {
    private final NeoUtilityPlugin plugin;

    public SellManager(NeoUtilityPlugin plugin) {
        this.plugin = plugin;
    }

    public void sellHand(Player player) {
        if (!enabled(player)) {
            return;
        }
        PlayerInventory inventory = player.getInventory();
        ItemStack item = inventory.getItemInMainHand();
        if (ItemUtil.isEmpty(item)) {
            Text.send(player, plugin.getConfig(), "&cSegure um item vendavel.");
            return;
        }
        Double price = prices().get(item.getType());
        if (price == null) {
            Text.send(player, plugin.getConfig(), "&cEste item nao pode ser vendido.");
            return;
        }
        int amount = item.getAmount();
        double total = price * amount * multiplier(player);
        if (!plugin.economy().deposit(player, total)) {
            Text.send(player, plugin.getConfig(), "&cNao foi possivel depositar o dinheiro. Verifique o Vault.");
            return;
        }
        inventory.setItemInMainHand(null);
        plugin.data().get(player).addItemsSold(amount);
        plugin.data().save(player);
        Text.send(player, plugin.getConfig(), "&aVoce vendeu &f" + amount + "x " + ItemUtil.friendlyName(item.getType()) + " &apor &f" + Text.money(total) + "&a.");
    }

    public void sellAll(Player player) {
        if (!enabled(player)) {
            return;
        }
        if (!player.hasPermission("neoutility.sell.all")) {
            Text.send(player, plugin.getConfig(), "&cVoce nao tem permissao para /sell all.");
            return;
        }
        Map<Material, Double> prices = prices();
        PlayerInventory inventory = player.getInventory();
        ItemStack[] contents = inventory.getStorageContents();
        double total = 0.0;
        int sold = 0;
        for (int i = 0; i < contents.length; i++) {
            ItemStack item = contents[i];
            if (ItemUtil.isEmpty(item)) {
                continue;
            }
            Double price = prices.get(item.getType());
            if (price == null || ItemUtil.isProtectedRare(item, plugin.getConfig())) {
                continue;
            }
            total += price * item.getAmount();
            sold += item.getAmount();
            contents[i] = null;
        }
        if (sold == 0) {
            Text.send(player, plugin.getConfig(), "&cVoce nao tem itens vendaveis no inventario.");
            return;
        }
        total *= multiplier(player);
        if (!plugin.economy().deposit(player, total)) {
            Text.send(player, plugin.getConfig(), "&cNao foi possivel depositar o dinheiro. Verifique o Vault.");
            return;
        }
        inventory.setStorageContents(contents);
        plugin.data().get(player).addItemsSold(sold);
        plugin.data().save(player);
        Text.send(player, plugin.getConfig(), "&aVoce vendeu &f" + sold + " &aitens por &f" + Text.money(total) + "&a.");
    }

    public Map<Material, Double> prices() {
        Map<Material, Double> prices = new LinkedHashMap<>();
        ConfigurationSection section = plugin.getConfig().getConfigurationSection("sell.prices");
        if (section == null) {
            return prices;
        }
        for (String key : section.getKeys(false)) {
            try {
                prices.put(Material.valueOf(key), section.getDouble(key));
            } catch (IllegalArgumentException ignored) {
                plugin.getLogger().warning("Material vendavel invalido no config.yml: " + key);
            }
        }
        return prices;
    }

    public double multiplier(Player player) {
        double multiplier = plugin.getConfig().getDouble("sell.default-multiplier", 1.0);
        ConfigurationSection section = plugin.getConfig().getConfigurationSection("sell.rank-multipliers");
        if (section == null) {
            return multiplier;
        }
        for (String permission : section.getKeys(false)) {
            if (player.hasPermission(permission)) {
                multiplier = Math.max(multiplier, section.getDouble(permission));
            }
        }
        return multiplier;
    }

    private boolean enabled(Player player) {
        if (!plugin.getConfig().getBoolean("sell.enabled", true)) {
            Text.send(player, plugin.getConfig(), "&cA venda rapida esta desativada.");
            return false;
        }
        if (!player.hasPermission("neoutility.sell")) {
            Text.send(player, plugin.getConfig(), "&cVoce nao tem permissao.");
            return false;
        }
        if (!plugin.economy().isAvailable()) {
            Text.send(player, plugin.getConfig(), "&cEconomia indisponivel. Instale Vault e um plugin de economia.");
            return false;
        }
        return true;
    }
}
