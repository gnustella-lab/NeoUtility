package com.neoutility.data;

import com.neoutility.model.HomeData;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.bukkit.inventory.ItemStack;

public class PlayerData {
    private final UUID uuid;
    private String name;
    private final Map<String, HomeData> homes = new LinkedHashMap<>();
    private final Map<String, Boolean> settings = new HashMap<>();
    private final List<String> menuOrder = new ArrayList<>();
    private final List<String> bankHistory = new ArrayList<>();
    private ItemStack[] backpackContents = new ItemStack[54];
    private double bankBalance;
    private String lastInterestDate = "";
    private long itemsSold;

    public PlayerData(UUID uuid, String name) {
        this.uuid = uuid;
        this.name = name;
    }

    public UUID uuid() {
        return uuid;
    }

    public String name() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public Map<String, HomeData> homes() {
        return homes;
    }

    public Map<String, Boolean> settings() {
        return settings;
    }

    public boolean setting(String key, boolean fallback) {
        return settings.getOrDefault(key, fallback);
    }

    public void setSetting(String key, boolean enabled) {
        settings.put(key, enabled);
    }

    public List<String> menuOrder() {
        return menuOrder;
    }

    public ItemStack[] backpackContents() {
        return backpackContents;
    }

    public void setBackpackContents(ItemStack[] backpackContents) {
        this.backpackContents = backpackContents;
    }

    public double bankBalance() {
        return bankBalance;
    }

    public void setBankBalance(double bankBalance) {
        this.bankBalance = bankBalance;
    }

    public String lastInterestDate() {
        return lastInterestDate;
    }

    public void setLastInterestDate(String lastInterestDate) {
        this.lastInterestDate = lastInterestDate;
    }

    public List<String> bankHistory() {
        return bankHistory;
    }

    public long itemsSold() {
        return itemsSold;
    }

    public void addItemsSold(long amount) {
        this.itemsSold += amount;
    }
}
