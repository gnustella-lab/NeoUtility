package com.neoutility.economy;

import java.lang.reflect.Method;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.plugin.RegisteredServiceProvider;
import org.bukkit.plugin.java.JavaPlugin;

public class EconomyService {
    private final JavaPlugin plugin;
    private Object provider;
    private Class<?> economyClass;

    public EconomyService(JavaPlugin plugin) {
        this.plugin = plugin;
        hook();
    }

    public void hook() {
        provider = null;
        economyClass = null;
        try {
            economyClass = Class.forName("net.milkbowl.vault.economy.Economy");
            RegisteredServiceProvider<?> registration = Bukkit.getServicesManager().getRegistration(economyClass);
            if (registration != null) {
                provider = registration.getProvider();
                plugin.getLogger().info("Vault encontrado. Economia integrada.");
            }
        } catch (ClassNotFoundException ignored) {
            plugin.getLogger().info("Vault nao encontrado. Recursos economicos ficarao indisponiveis.");
        }
    }

    public boolean isAvailable() {
        return provider != null && economyClass != null;
    }

    public double getBalance(OfflinePlayer player) {
        if (!isAvailable()) {
            return 0.0;
        }
        Object result = invoke("getBalance", new Class<?>[]{OfflinePlayer.class}, player);
        return result instanceof Number number ? number.doubleValue() : 0.0;
    }

    public boolean has(OfflinePlayer player, double amount) {
        if (!isAvailable()) {
            return false;
        }
        Object result = invoke("has", new Class<?>[]{OfflinePlayer.class, double.class}, player, amount);
        return result instanceof Boolean value && value;
    }

    public boolean deposit(OfflinePlayer player, double amount) {
        if (!isAvailable() || amount <= 0) {
            return false;
        }
        Object result = invoke("depositPlayer", new Class<?>[]{OfflinePlayer.class, double.class}, player, amount);
        return transactionSuccess(result);
    }

    public boolean withdraw(OfflinePlayer player, double amount) {
        if (!isAvailable() || amount < 0) {
            return false;
        }
        Object result = invoke("withdrawPlayer", new Class<?>[]{OfflinePlayer.class, double.class}, player, amount);
        return transactionSuccess(result);
    }

    private Object invoke(String methodName, Class<?>[] parameterTypes, Object... args) {
        try {
            Method method = economyClass.getMethod(methodName, parameterTypes);
            return method.invoke(provider, args);
        } catch (ReflectiveOperationException exception) {
            plugin.getLogger().warning("Falha ao chamar Vault " + methodName + ": " + exception.getMessage());
            return null;
        }
    }

    private boolean transactionSuccess(Object response) {
        if (response == null) {
            return false;
        }
        try {
            Method method = response.getClass().getMethod("transactionSuccess");
            Object result = method.invoke(response);
            return result instanceof Boolean value && value;
        } catch (ReflectiveOperationException exception) {
            plugin.getLogger().warning("Resposta de economia invalida: " + exception.getMessage());
            return false;
        }
    }
}
