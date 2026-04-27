package com.neoutility.core;

import com.neoutility.command.NeoCommand;
import com.neoutility.data.PlayerDataManager;
import com.neoutility.economy.EconomyService;
import com.neoutility.listener.MenuListener;
import com.neoutility.listener.PlayerListener;
import com.neoutility.manager.BackpackManager;
import com.neoutility.manager.BankManager;
import com.neoutility.manager.BiomeFinderManager;
import com.neoutility.manager.CombatManager;
import com.neoutility.manager.DeathChestManager;
import com.neoutility.manager.HomeManager;
import com.neoutility.manager.SellManager;
import com.neoutility.manager.SortManager;
import com.neoutility.manager.TeleportManager;
import com.neoutility.manager.TpaManager;
import com.neoutility.manager.TrashManager;
import com.neoutility.manager.WarpManager;
import com.neoutility.menu.MenuManager;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;

public final class NeoUtilityPlugin extends JavaPlugin {
    private PlayerDataManager data;
    private EconomyService economy;
    private CombatManager combat;
    private TeleportManager teleports;
    private HomeManager homes;
    private BackpackManager backpacks;
    private TrashManager trash;
    private SortManager sort;
    private SellManager sell;
    private BankManager bank;
    private TpaManager tpa;
    private WarpManager warps;
    private DeathChestManager deathChests;
    private BiomeFinderManager biomeFinder;
    private MenuManager menus;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        data = new PlayerDataManager(this);
        economy = new EconomyService(this);
        combat = new CombatManager();
        teleports = new TeleportManager(this);
        homes = new HomeManager(this);
        backpacks = new BackpackManager(this);
        trash = new TrashManager(this);
        sort = new SortManager(this);
        sell = new SellManager(this);
        bank = new BankManager(this);
        tpa = new TpaManager(this);
        warps = new WarpManager(this);
        deathChests = new DeathChestManager(this);
        biomeFinder = new BiomeFinderManager(this);
        menus = new MenuManager(this);

        registerCommands();
        getServer().getPluginManager().registerEvents(new MenuListener(this), this);
        getServer().getPluginManager().registerEvents(new PlayerListener(this), this);
        getServer().getScheduler().runTaskTimer(this, () -> deathChests.tickExpirations(), 20L * 20L, 20L * 20L);
        getLogger().info("NeoUtility+ habilitado.");
    }

    @Override
    public void onDisable() {
        if (data != null) {
            data.saveAll();
        }
        if (warps != null) {
            warps.save();
        }
        if (deathChests != null) {
            deathChests.save();
            deathChests.removeHolograms();
        }
    }

    public void reloadAll() {
        reloadConfig();
        economy.hook();
        warps.load();
        deathChests.save();
        deathChests.removeHolograms();
        deathChests.load();
    }

    private void registerCommands() {
        NeoCommand executor = new NeoCommand(this);
        String[] commands = {
                "util", "utiladmin", "homes", "sethome", "home", "delhome", "backpack", "trash",
                "sort", "chestsort", "sell", "bank", "tpa", "tpaccept", "tpdeny", "tpcancel",
                "toggle-tpa", "warps", "warp", "setwarp", "delwarp", "profile", "settings",
                "deathchest", "findbiome"
        };
        for (String name : commands) {
            PluginCommand command = getCommand(name);
            if (command == null) {
                getLogger().warning("Comando ausente no plugin.yml: " + name);
                continue;
            }
            command.setExecutor(executor);
            command.setTabCompleter(executor);
        }
    }

    public PlayerDataManager data() {
        return data;
    }

    public EconomyService economy() {
        return economy;
    }

    public CombatManager combat() {
        return combat;
    }

    public TeleportManager teleports() {
        return teleports;
    }

    public HomeManager homes() {
        return homes;
    }

    public BackpackManager backpacks() {
        return backpacks;
    }

    public TrashManager trash() {
        return trash;
    }

    public SortManager sort() {
        return sort;
    }

    public SellManager sell() {
        return sell;
    }

    public BankManager bank() {
        return bank;
    }

    public TpaManager tpa() {
        return tpa;
    }

    public WarpManager warps() {
        return warps;
    }

    public DeathChestManager deathChests() {
        return deathChests;
    }

    public BiomeFinderManager biomeFinder() {
        return biomeFinder;
    }

    public MenuManager menus() {
        return menus;
    }
}
