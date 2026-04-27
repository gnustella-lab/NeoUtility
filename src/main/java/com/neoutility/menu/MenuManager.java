package com.neoutility.menu;

import com.neoutility.core.NeoUtilityPlugin;
import com.neoutility.data.PlayerData;
import com.neoutility.model.HomeData;
import com.neoutility.model.WarpData;
import com.neoutility.util.ItemBuilder;
import com.neoutility.util.ItemUtil;
import com.neoutility.util.LocationUtil;
import com.neoutility.util.Text;
import com.neoutility.util.TimeUtil;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.Statistic;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

public class MenuManager {
    private static final int[] UTIL_SLOTS = {10, 11, 12, 13, 14, 15, 16, 22, 24};
    private final NeoUtilityPlugin plugin;

    public MenuManager(NeoUtilityPlugin plugin) {
        this.plugin = plugin;
    }

    public void openUtil(Player player) {
        Inventory inventory = Bukkit.createInventory(new NeoMenuHolder(MenuType.UTIL, player.getUniqueId(), ""), 45, Text.color("&8NeoUtility+"));
        PlayerData data = plugin.data().get(player);
        for (int i = 0; i < UTIL_SLOTS.length && i < data.menuOrder().size(); i++) {
            inventory.setItem(UTIL_SLOTS[i], shortcutItem(data.menuOrder().get(i)));
        }
        inventory.setItem(40, new ItemBuilder(Material.COMPARATOR).name("&bConfiguracoes").lore("&7Ajustes pessoais do plugin.").build());
        fill(inventory);
        player.openInventory(inventory);
        clickSound(player);
    }

    public void openHomes(Player player) {
        Inventory inventory = Bukkit.createInventory(new NeoMenuHolder(MenuType.HOMES, player.getUniqueId(), ""), 54, Text.color("&8Homes"));
        int slot = 0;
        PlayerData data = plugin.data().get(player);
        for (HomeData home : data.homes().values()) {
            if (slot >= 45) {
                break;
            }
            inventory.setItem(slot++, new ItemBuilder(Material.RED_BED)
                    .name("&b" + home.name())
                    .lore(
                            "&7Mundo: &f" + home.location().getWorld().getName(),
                            "&7Coordenadas: &f" + LocationUtil.shortBlock(home.location()),
                            "&7Bioma: &f" + home.biome(),
                            "&7Ultima visita: &f" + TimeUtil.ago(home.lastVisit()),
                            "",
                            "&aClique para teleportar."
                    )
                    .build());
        }
        inventory.setItem(49, new ItemBuilder(Material.OAK_SIGN).name("&eLimite").lore("&7Homes: &f" + data.homes().size() + "/" + limitText(plugin.homes().getLimit(player))).build());
        fillBottom(inventory);
        player.openInventory(inventory);
        clickSound(player);
    }

    public void openWarps(Player player) {
        Inventory inventory = Bukkit.createInventory(new NeoMenuHolder(MenuType.WARPS, player.getUniqueId(), ""), 54, Text.color("&8Warps"));
        int slot = 0;
        for (WarpData warp : plugin.warps().all()) {
            if (slot >= 45) {
                break;
            }
            if (!warp.permission().isBlank() && !player.hasPermission(warp.permission())) {
                continue;
            }
            inventory.setItem(slot++, new ItemBuilder(warp.icon())
                    .name("&b" + warp.name())
                    .lore(
                            "&7Categoria: &f" + warp.category(),
                            "&7Descricao: &f" + warp.description(),
                            "&7Custo: &f" + Text.money(warp.cost()),
                            "&7Cooldown: &f" + warp.cooldown() + "s",
                            "",
                            "&aClique para teleportar."
                    )
                    .build());
        }
        fillBottom(inventory);
        player.openInventory(inventory);
        clickSound(player);
    }

    public void openSell(Player player) {
        Inventory inventory = Bukkit.createInventory(new NeoMenuHolder(MenuType.SELL, player.getUniqueId(), ""), 54, Text.color("&8Venda Rapida"));
        int slot = 0;
        for (Map.Entry<Material, Double> entry : plugin.sell().prices().entrySet()) {
            if (slot >= 45) {
                break;
            }
            inventory.setItem(slot++, new ItemBuilder(entry.getKey())
                    .name("&b" + ItemUtil.friendlyName(entry.getKey()))
                    .lore("&7Preco unitario: &f" + Text.money(entry.getValue()), "&7Seu multiplicador: &fx" + plugin.sell().multiplier(player))
                    .build());
        }
        inventory.setItem(48, new ItemBuilder(Material.GOLD_INGOT).name("&aVender mao").lore("&7Executa /sell hand.").build());
        inventory.setItem(50, new ItemBuilder(Material.CHEST).name("&aVender tudo").lore("&7Executa /sell all.").build());
        fillBottom(inventory);
        player.openInventory(inventory);
        clickSound(player);
    }

    public void openBank(Player player) {
        PlayerData data = plugin.data().get(player);
        plugin.bank().applyDailyInterest(player, data);
        Inventory inventory = Bukkit.createInventory(new NeoMenuHolder(MenuType.BANK, player.getUniqueId(), ""), 45, Text.color("&8Banco"));
        inventory.setItem(13, new ItemBuilder(Material.EMERALD).name("&bSaldo Bancario").lore("&7Banco: &f" + Text.money(data.bankBalance()), "&7Carteira: &f" + Text.money(plugin.economy().getBalance(player)), "&7Limite: &f" + Text.money(plugin.bank().limit(player))).build());
        inventory.setItem(20, new ItemBuilder(Material.LIME_DYE).name("&aDepositar 100").build());
        inventory.setItem(21, new ItemBuilder(Material.LIME_CONCRETE).name("&aDepositar 1000").build());
        inventory.setItem(23, new ItemBuilder(Material.RED_DYE).name("&cSacar 100").build());
        inventory.setItem(24, new ItemBuilder(Material.RED_CONCRETE).name("&cSacar 1000").build());
        List<String> history = new ArrayList<>(data.bankHistory());
        if (history.isEmpty()) {
            history.add("&7Sem transacoes recentes.");
        }
        inventory.setItem(31, new ItemBuilder(Material.BOOK).name("&eHistorico").lore(history.toArray(String[]::new)).build());
        fill(inventory);
        player.openInventory(inventory);
        clickSound(player);
    }

    public void openProfile(Player player) {
        PlayerData data = plugin.data().get(player);
        long playedSeconds = player.getStatistic(Statistic.PLAY_ONE_MINUTE) / 20L;
        String firstJoin = player.getFirstPlayed() <= 0
                ? "desconhecida"
                : DateTimeFormatter.ofPattern("dd/MM/yyyy").withZone(ZoneId.systemDefault()).format(Instant.ofEpochMilli(player.getFirstPlayed()));
        Inventory inventory = Bukkit.createInventory(new NeoMenuHolder(MenuType.PROFILE, player.getUniqueId(), ""), 45, Text.color("&8Perfil"));
        inventory.setItem(13, new ItemBuilder(Material.PLAYER_HEAD).name("&bPerfil de " + player.getName()).lore(
                "&7Tempo jogado: &f" + TimeUtil.compactDuration(playedSeconds),
                "&7Saldo: &f" + Text.money(plugin.economy().getBalance(player)),
                "&7Banco: &f" + Text.money(data.bankBalance()),
                "&7Homes: &f" + data.homes().size() + "/" + limitText(plugin.homes().getLimit(player)),
                "&7Mortes: &f" + player.getStatistic(Statistic.DEATHS),
                "&7Kills: &f" + player.getStatistic(Statistic.PLAYER_KILLS),
                "&7Rank: &f" + rank(player),
                "&7Itens vendidos: &f" + data.itemsSold(),
                "&7Entrada: &f" + firstJoin
        ).build());
        fill(inventory);
        player.openInventory(inventory);
        clickSound(player);
    }

    public void openSettings(Player player) {
        Inventory inventory = Bukkit.createInventory(new NeoMenuHolder(MenuType.SETTINGS, player.getUniqueId(), ""), 45, Text.color("&8Configuracoes"));
        PlayerData data = plugin.data().get(player);
        settingItem(inventory, 10, data, "tpa", "Pedidos de TPA");
        settingItem(inventory, 11, data, "sell-messages", "Mensagens de venda");
        settingItem(inventory, 12, data, "menu-sounds", "Sons de menu");
        settingItem(inventory, 13, data, "join-messages", "Mensagens de entrada");
        settingItem(inventory, 14, data, "auto-chest-sort", "Organizar baus automaticamente");
        settingItem(inventory, 15, data, "rare-drop-protection", "Protecao de item raro");
        settingItem(inventory, 16, data, "compact-chat", "Modo compacto do chat");
        settingItem(inventory, 28, data, "ignore-hotbar", "Ignorar hotbar no sort");
        fill(inventory);
        player.openInventory(inventory);
        clickSound(player);
    }

    public void openAdmin(Player player) {
        Inventory inventory = Bukkit.createInventory(new NeoMenuHolder(MenuType.ADMIN, player.getUniqueId(), ""), 45, Text.color("&8NeoUtility Admin"));
        inventory.setItem(10, new ItemBuilder(Material.REDSTONE).name("&cRecarregar").lore("&7Recarrega config e warps.").build());
        inventory.setItem(12, new ItemBuilder(Material.CHEST).name("&bDeath Chests").lore("&7Ativos: &f" + plugin.deathChests().activeCount()).build());
        inventory.setItem(14, new ItemBuilder(Material.ENDER_PEARL).name("&bWarps").lore("&7Total: &f" + plugin.warps().all().size()).build());
        inventory.setItem(16, new ItemBuilder(Material.BOOK).name("&bDados").lore("&7Jogadores online: &f" + Bukkit.getOnlinePlayers().size()).build());
        fill(inventory);
        player.openInventory(inventory);
        clickSound(player);
    }

    public void handleClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }
        if (!(event.getInventory().getHolder() instanceof NeoMenuHolder holder)) {
            return;
        }
        if (holder.type() == MenuType.BACKPACK || holder.type() == MenuType.TRASH || holder.type() == MenuType.DEATH_CHEST) {
            return;
        }
        if (event.getRawSlot() >= event.getInventory().getSize()) {
            return;
        }
        event.setCancelled(true);
        ItemStack current = event.getCurrentItem();
        if (current == null || current.getType().isAir()) {
            return;
        }
        clickSound(player);
        switch (holder.type()) {
            case UTIL -> handleUtil(player, event.getSlot());
            case HOMES -> plugin.homes().teleport(player, displayName(current));
            case WARPS -> plugin.warps().teleport(player, displayName(current));
            case SELL -> handleSell(player, event.getSlot());
            case BANK -> handleBank(player, event.getSlot());
            case PROFILE -> {
            }
            case SETTINGS -> handleSettings(player, event.getSlot());
            case ADMIN -> handleAdmin(player, event.getSlot());
            default -> {
            }
        }
    }

    private void handleUtil(Player player, int slot) {
        if (slot == 40) {
            openSettings(player);
            return;
        }
        int index = -1;
        for (int i = 0; i < UTIL_SLOTS.length; i++) {
            if (UTIL_SLOTS[i] == slot) {
                index = i;
                break;
            }
        }
        if (index < 0) {
            return;
        }
        List<String> order = plugin.data().get(player).menuOrder();
        if (index >= order.size()) {
            return;
        }
        switch (order.get(index)) {
            case "homes" -> openHomes(player);
            case "warps" -> openWarps(player);
            case "sell" -> openSell(player);
            case "trash" -> plugin.trash().open(player);
            case "backpack" -> plugin.backpacks().open(player);
            case "bank" -> openBank(player);
            case "tpa" -> Text.send(player, plugin.getConfig(), "&fUse &b/tpa <jogador> &fpara enviar um pedido.");
            case "profile" -> openProfile(player);
            case "settings" -> openSettings(player);
            default -> {
            }
        }
    }

    private void handleSell(Player player, int slot) {
        if (slot == 48) {
            plugin.sell().sellHand(player);
        } else if (slot == 50) {
            plugin.sell().sellAll(player);
        }
    }

    private void handleBank(Player player, int slot) {
        if (slot == 20) {
            plugin.bank().deposit(player, 100);
            openBank(player);
        } else if (slot == 21) {
            plugin.bank().deposit(player, 1000);
            openBank(player);
        } else if (slot == 23) {
            plugin.bank().withdraw(player, 100);
            openBank(player);
        } else if (slot == 24) {
            plugin.bank().withdraw(player, 1000);
            openBank(player);
        }
    }

    private void handleSettings(Player player, int slot) {
        String key = switch (slot) {
            case 10 -> "tpa";
            case 11 -> "sell-messages";
            case 12 -> "menu-sounds";
            case 13 -> "join-messages";
            case 14 -> "auto-chest-sort";
            case 15 -> "rare-drop-protection";
            case 16 -> "compact-chat";
            case 28 -> "ignore-hotbar";
            default -> "";
        };
        if (key.isBlank()) {
            return;
        }
        PlayerData data = plugin.data().get(player);
        data.setSetting(key, !data.setting(key, true));
        plugin.data().save(data);
        openSettings(player);
    }

    private void handleAdmin(Player player, int slot) {
        if (!player.hasPermission("neoutility.admin")) {
            Text.send(player, plugin.getConfig(), "&cVoce nao tem permissao.");
            player.closeInventory();
            return;
        }
        if (slot == 10) {
            plugin.reloadAll();
            Text.send(player, plugin.getConfig(), "&aNeoUtility+ recarregado.");
            openAdmin(player);
        } else if (slot == 14) {
            openWarps(player);
        }
    }

    private void settingItem(Inventory inventory, int slot, PlayerData data, String key, String label) {
        boolean enabled = data.setting(key, true);
        inventory.setItem(slot, new ItemBuilder(enabled ? Material.LIME_DYE : Material.GRAY_DYE)
                .name((enabled ? "&a[ON] " : "&c[OFF] ") + label)
                .lore("&7Clique para alternar.")
                .build());
    }

    private ItemStack shortcutItem(String key) {
        return switch (key.toLowerCase(Locale.ROOT)) {
            case "homes" -> new ItemBuilder(Material.RED_BED).name("&bHomes").lore("&7Gerencie seus locais salvos.").build();
            case "warps" -> new ItemBuilder(Material.ENDER_PEARL).name("&bWarps").lore("&7Locais publicos do servidor.").build();
            case "sell" -> new ItemBuilder(Material.GOLD_INGOT).name("&bLoja rapida").lore("&7Venda itens configurados.").build();
            case "trash" -> new ItemBuilder(Material.LAVA_BUCKET).name("&bLixeira").lore("&7Descarte com confirmacao.").build();
            case "backpack" -> new ItemBuilder(Material.BUNDLE).name("&bMochila").lore("&7Armazenamento virtual.").build();
            case "bank" -> new ItemBuilder(Material.EMERALD).name("&bBanco").lore("&7Guarde dinheiro com juros.").build();
            case "tpa" -> new ItemBuilder(Material.COMPASS).name("&bTPA").lore("&7Use /tpa <jogador>.").build();
            case "profile" -> new ItemBuilder(Material.PLAYER_HEAD).name("&bPerfil").lore("&7Estatisticas do jogador.").build();
            case "settings" -> new ItemBuilder(Material.COMPARATOR).name("&bConfiguracoes").lore("&7Preferencias pessoais.").build();
            default -> new ItemBuilder(Material.PAPER).name("&f" + key).build();
        };
    }

    private void fill(Inventory inventory) {
        ItemStack filler = new ItemBuilder(Material.GRAY_STAINED_GLASS_PANE).name(" ").build();
        for (int i = 0; i < inventory.getSize(); i++) {
            if (inventory.getItem(i) == null) {
                inventory.setItem(i, filler);
            }
        }
    }

    private void fillBottom(Inventory inventory) {
        ItemStack filler = new ItemBuilder(Material.GRAY_STAINED_GLASS_PANE).name(" ").build();
        for (int i = inventory.getSize() - 9; i < inventory.getSize(); i++) {
            if (inventory.getItem(i) == null) {
                inventory.setItem(i, filler);
            }
        }
    }

    private String displayName(ItemStack item) {
        if (item == null || !item.hasItemMeta() || !item.getItemMeta().hasDisplayName()) {
            return "";
        }
        return Text.strip(item.getItemMeta().getDisplayName());
    }

    private String limitText(int limit) {
        return limit < 0 ? "ilimitado" : String.valueOf(limit);
    }

    private String rank(Player player) {
        if (player.hasPermission("neoutility.rank.premium")) {
            return "Premium";
        }
        if (player.hasPermission("neoutility.rank.vip")) {
            return "VIP";
        }
        if (player.hasPermission("neoutility.admin")) {
            return "Staff";
        }
        return "Default";
    }

    private void clickSound(Player player) {
        if (!plugin.getConfig().getBoolean("general.sounds", true)) {
            return;
        }
        if (!plugin.data().get(player).setting("menu-sounds", true)) {
            return;
        }
        player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.5f, 1.2f);
    }
}
