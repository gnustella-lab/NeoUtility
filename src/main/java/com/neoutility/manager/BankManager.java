package com.neoutility.manager;

import com.neoutility.core.NeoUtilityPlugin;
import com.neoutility.data.PlayerData;
import com.neoutility.util.Text;
import java.time.LocalDate;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;

public class BankManager {
    private final NeoUtilityPlugin plugin;

    public BankManager(NeoUtilityPlugin plugin) {
        this.plugin = plugin;
    }

    public void balance(Player player) {
        if (!enabled(player)) {
            return;
        }
        PlayerData data = plugin.data().get(player);
        applyDailyInterest(player, data);
        Text.send(player, plugin.getConfig(), "&fSaldo no banco: &b" + Text.money(data.bankBalance()) + "&f.");
    }

    public void deposit(Player player, double amount) {
        if (!enabled(player)) {
            return;
        }
        if (amount <= 0) {
            Text.send(player, plugin.getConfig(), "&cUse um valor positivo.");
            return;
        }
        PlayerData data = plugin.data().get(player);
        applyDailyInterest(player, data);
        double limit = limit(player);
        if (data.bankBalance() + amount > limit) {
            Text.send(player, plugin.getConfig(), "&cSeu limite bancario e &f" + Text.money(limit) + "&c.");
            return;
        }
        if (!plugin.economy().withdraw(player, amount)) {
            Text.send(player, plugin.getConfig(), "&cVoce nao tem dinheiro suficiente.");
            return;
        }
        data.setBankBalance(data.bankBalance() + amount);
        addHistory(data, "Deposito: +" + Text.money(amount));
        plugin.data().save(data);
        Text.send(player, plugin.getConfig(), "&aDeposito realizado. Saldo: &f" + Text.money(data.bankBalance()) + "&a.");
    }

    public void withdraw(Player player, double amount) {
        if (!enabled(player)) {
            return;
        }
        if (amount <= 0) {
            Text.send(player, plugin.getConfig(), "&cUse um valor positivo.");
            return;
        }
        PlayerData data = plugin.data().get(player);
        applyDailyInterest(player, data);
        double tax = plugin.getConfig().getDouble("bank.withdraw-tax", 0.0);
        double total = amount + Math.max(0, amount * tax);
        if (data.bankBalance() < total) {
            Text.send(player, plugin.getConfig(), "&cSaldo bancario insuficiente.");
            return;
        }
        if (!plugin.economy().deposit(player, amount)) {
            Text.send(player, plugin.getConfig(), "&cNao foi possivel depositar na sua carteira.");
            return;
        }
        data.setBankBalance(data.bankBalance() - total);
        addHistory(data, "Saque: -" + Text.money(total));
        plugin.data().save(data);
        Text.send(player, plugin.getConfig(), "&aSaque realizado. Saldo: &f" + Text.money(data.bankBalance()) + "&a.");
    }

    public void applyDailyInterest(Player player, PlayerData data) {
        String today = LocalDate.now().toString();
        if (today.equals(data.lastInterestDate())) {
            return;
        }
        data.setLastInterestDate(today);
        double rate = plugin.getConfig().getDouble("bank.daily-interest", 0.0);
        if (rate <= 0 || data.bankBalance() <= 0) {
            plugin.data().save(data);
            return;
        }
        double interest = data.bankBalance() * rate;
        data.setBankBalance(Math.min(limit(player), data.bankBalance() + interest));
        addHistory(data, "Juros diarios: +" + Text.money(interest));
        plugin.data().save(data);
        Text.send(player, plugin.getConfig(), "&aSeu banco rendeu &f" + Text.money(interest) + " &ahoje.");
    }

    public double limit(Player player) {
        double limit = plugin.getConfig().getDouble("bank.default-limit", 100000.0);
        ConfigurationSection section = plugin.getConfig().getConfigurationSection("bank.rank-limits");
        if (section == null) {
            return limit;
        }
        for (String permission : section.getKeys(false)) {
            if (player.hasPermission(permission)) {
                limit = Math.max(limit, section.getDouble(permission));
            }
        }
        return limit;
    }

    private void addHistory(PlayerData data, String line) {
        data.bankHistory().add(0, LocalDate.now() + " - " + line);
        while (data.bankHistory().size() > 20) {
            data.bankHistory().remove(data.bankHistory().size() - 1);
        }
    }

    private boolean enabled(Player player) {
        if (!plugin.getConfig().getBoolean("bank.enabled", true)) {
            Text.send(player, plugin.getConfig(), "&cO banco esta desativado.");
            return false;
        }
        if (!player.hasPermission("neoutility.bank")) {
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
