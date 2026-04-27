package com.neoutility.command;

import com.neoutility.core.NeoUtilityPlugin;
import com.neoutility.model.HomeData;
import com.neoutility.model.WarpData;
import com.neoutility.util.Text;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import org.bukkit.Bukkit;
import org.bukkit.block.Biome;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

public class NeoCommand implements CommandExecutor, TabCompleter {
    private static final List<String> MENU_KEYS = List.of("homes", "warps", "sell", "trash", "backpack", "bank", "tpa", "profile", "settings");
    private final NeoUtilityPlugin plugin;

    public NeoCommand(NeoUtilityPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        String name = command.getName().toLowerCase(Locale.ROOT);
        if (!(sender instanceof Player player)) {
            if (name.equals("util") && args.length > 0 && args[0].equalsIgnoreCase("reload")) {
                plugin.reloadAll();
                Text.send(sender, plugin.getConfig(), "&aNeoUtility+ recarregado.");
                return true;
            }
            sender.sendMessage("Este comando deve ser usado por um jogador.");
            return true;
        }

        switch (name) {
            case "util" -> handleUtil(player, args);
            case "utiladmin" -> {
                if (!player.hasPermission("neoutility.admin")) {
                    Text.send(player, plugin.getConfig(), "&cVoce nao tem permissao.");
                    return true;
                }
                plugin.menus().openAdmin(player);
            }
            case "homes" -> plugin.menus().openHomes(player);
            case "sethome" -> {
                if (args.length == 0) {
                    Text.send(player, plugin.getConfig(), "&cUse /sethome <nome>.");
                } else {
                    plugin.homes().setHome(player, args[0]);
                }
            }
            case "home" -> {
                if (args.length == 0) {
                    plugin.menus().openHomes(player);
                } else {
                    plugin.homes().teleport(player, args[0]);
                }
            }
            case "delhome" -> {
                if (args.length == 0) {
                    Text.send(player, plugin.getConfig(), "&cUse /delhome <nome>.");
                } else {
                    plugin.homes().deleteHome(player, args[0]);
                }
            }
            case "backpack" -> plugin.backpacks().open(player);
            case "trash" -> {
                if (args.length > 0 && args[0].equalsIgnoreCase("undo")) {
                    plugin.trash().undo(player);
                } else {
                    plugin.trash().open(player);
                }
            }
            case "sort" -> {
                if (args.length > 0 && args[0].equalsIgnoreCase("settings")) {
                    plugin.menus().openSettings(player);
                } else {
                    plugin.sort().sortPlayer(player);
                }
            }
            case "chestsort" -> plugin.sort().sortTargetChest(player);
            case "sell" -> handleSell(player, args);
            case "bank" -> handleBank(player, args);
            case "tpa" -> {
                if (args.length == 0) {
                    Text.send(player, plugin.getConfig(), "&cUse /tpa <jogador>.");
                    return true;
                }
                Player target = Bukkit.getPlayerExact(args[0]);
                if (target == null) {
                    Text.send(player, plugin.getConfig(), "&cJogador offline.");
                    return true;
                }
                plugin.tpa().request(player, target);
            }
            case "tpaccept" -> plugin.tpa().accept(player);
            case "tpdeny" -> plugin.tpa().deny(player);
            case "tpcancel" -> plugin.tpa().cancel(player, true);
            case "toggle-tpa" -> plugin.tpa().toggle(player);
            case "warps" -> plugin.menus().openWarps(player);
            case "warp" -> {
                if (args.length == 0) {
                    plugin.menus().openWarps(player);
                } else {
                    plugin.warps().teleport(player, args[0]);
                }
            }
            case "setwarp" -> {
                if (args.length == 0) {
                    Text.send(player, plugin.getConfig(), "&cUse /setwarp <nome>.");
                } else {
                    plugin.warps().setWarp(player, args[0]);
                }
            }
            case "delwarp" -> {
                if (args.length == 0) {
                    Text.send(player, plugin.getConfig(), "&cUse /delwarp <nome>.");
                } else {
                    plugin.warps().deleteWarp(player, args[0]);
                }
            }
            case "profile" -> plugin.menus().openProfile(player);
            case "settings" -> plugin.menus().openSettings(player);
            case "deathchest" -> plugin.deathChests().show(player, args.length > 0 && args[0].equalsIgnoreCase("tp"));
            case "findbiome" -> {
                if (args.length == 0) {
                    Text.send(player, plugin.getConfig(), "&cUse /findbiome <bioma>.");
                } else {
                    plugin.biomeFinder().find(player, args[0]);
                }
            }
            default -> Text.send(player, plugin.getConfig(), "&cComando nao implementado.");
        }
        return true;
    }

    private void handleUtil(Player player, String[] args) {
        if (args.length == 0) {
            plugin.menus().openUtil(player);
            return;
        }
        if (args[0].equalsIgnoreCase("menu")) {
            if (args.length == 1) {
                plugin.menus().openUtil(player);
                return;
            }
            if (args.length == 2 && args[1].equalsIgnoreCase("reset")) {
                plugin.data().get(player).menuOrder().clear();
                plugin.data().get(player).menuOrder().addAll(MENU_KEYS);
                plugin.data().save(player);
                Text.send(player, plugin.getConfig(), "&aOrdem do menu restaurada.");
                return;
            }
            if (args.length >= 3) {
                String key = args[1].toLowerCase(Locale.ROOT);
                if (!MENU_KEYS.contains(key)) {
                    Text.send(player, plugin.getConfig(), "&cAtalho invalido: &f" + key + "&c.");
                    return;
                }
                int position;
                try {
                    position = Integer.parseInt(args[2]);
                } catch (NumberFormatException exception) {
                    Text.send(player, plugin.getConfig(), "&cUse uma posicao de 1 a 9.");
                    return;
                }
                position = Math.max(1, Math.min(9, position));
                List<String> order = plugin.data().get(player).menuOrder();
                order.remove(key);
                order.add(Math.min(position - 1, order.size()), key);
                plugin.data().save(player);
                Text.send(player, plugin.getConfig(), "&aAtalho &f" + key + " &amovido para a posicao &f" + position + "&a.");
                return;
            }
            plugin.menus().openUtil(player);
            return;
        }
        if (args[0].equalsIgnoreCase("reload")) {
            if (!player.hasPermission("neoutility.admin.reload")) {
                Text.send(player, plugin.getConfig(), "&cVoce nao tem permissao.");
                return;
            }
            plugin.reloadAll();
            Text.send(player, plugin.getConfig(), "&aNeoUtility+ recarregado.");
            return;
        }
        if (args[0].equalsIgnoreCase("config")) {
            plugin.menus().openSettings(player);
            return;
        }
        plugin.menus().openUtil(player);
    }

    private void handleSell(Player player, String[] args) {
        if (args.length == 0) {
            plugin.menus().openSell(player);
            return;
        }
        if (args[0].equalsIgnoreCase("hand")) {
            plugin.sell().sellHand(player);
        } else if (args[0].equalsIgnoreCase("all")) {
            plugin.sell().sellAll(player);
        } else {
            Text.send(player, plugin.getConfig(), "&cUse /sell, /sell hand ou /sell all.");
        }
    }

    private void handleBank(Player player, String[] args) {
        if (args.length == 0) {
            plugin.menus().openBank(player);
            return;
        }
        if (args[0].equalsIgnoreCase("balance")) {
            plugin.bank().balance(player);
            return;
        }
        if (args.length < 2) {
            Text.send(player, plugin.getConfig(), "&cUse /bank deposit <valor>, /bank withdraw <valor> ou /bank balance.");
            return;
        }
        double amount;
        try {
            amount = Double.parseDouble(args[1]);
        } catch (NumberFormatException exception) {
            Text.send(player, plugin.getConfig(), "&cValor invalido.");
            return;
        }
        if (args[0].equalsIgnoreCase("deposit")) {
            plugin.bank().deposit(player, amount);
        } else if (args[0].equalsIgnoreCase("withdraw")) {
            plugin.bank().withdraw(player, amount);
        } else {
            Text.send(player, plugin.getConfig(), "&cUse /bank deposit <valor>, /bank withdraw <valor> ou /bank balance.");
        }
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            return List.of();
        }
        String name = command.getName().toLowerCase(Locale.ROOT);
        if (args.length == 1) {
            return filter(args[0], switch (name) {
                case "util" -> List.of("menu", "reload", "config");
                case "home", "delhome" -> plugin.data().get(player).homes().values().stream().map(HomeData::name).toList();
                case "warp", "delwarp" -> plugin.warps().all().stream().map(WarpData::name).toList();
                case "tpa" -> Bukkit.getOnlinePlayers().stream().map(Player::getName).toList();
                case "sell" -> List.of("hand", "all");
                case "bank" -> List.of("deposit", "withdraw", "balance");
                case "trash" -> List.of("undo");
                case "sort" -> List.of("settings");
                case "deathchest" -> List.of("tp");
                case "findbiome" -> Arrays.stream(Biome.values()).map(Biome::name).toList();
                default -> List.of();
            });
        }
        if (name.equals("util") && args.length == 2 && args[0].equalsIgnoreCase("menu")) {
            List<String> values = new ArrayList<>(MENU_KEYS);
            values.add("reset");
            return filter(args[1], values);
        }
        if (name.equals("util") && args.length == 3 && args[0].equalsIgnoreCase("menu")) {
            return filter(args[2], List.of("1", "2", "3", "4", "5", "6", "7", "8", "9"));
        }
        return List.of();
    }

    private List<String> filter(String current, List<String> values) {
        String lower = current.toLowerCase(Locale.ROOT);
        List<String> matches = new ArrayList<>();
        for (String value : values) {
            if (value.toLowerCase(Locale.ROOT).startsWith(lower)) {
                matches.add(value);
            }
        }
        return matches;
    }
}
