package com.neoutility.model;

import com.neoutility.util.LocationUtil;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;

public class WarpData {
    private final String name;
    private final Location location;
    private String category;
    private Material icon;
    private String description;
    private String permission;
    private double cost;
    private int cooldown;

    public WarpData(String name, Location location) {
        this.name = name;
        this.location = location;
        this.category = "publicos";
        this.icon = Material.ENDER_PEARL;
        this.description = "Warp publico";
        this.permission = "";
        this.cost = 0.0;
        this.cooldown = 10;
    }

    public String name() {
        return name;
    }

    public Location location() {
        return location;
    }

    public String category() {
        return category;
    }

    public Material icon() {
        return icon;
    }

    public String description() {
        return description;
    }

    public String permission() {
        return permission;
    }

    public double cost() {
        return cost;
    }

    public int cooldown() {
        return cooldown;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public void setIcon(Material icon) {
        this.icon = icon;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public void setPermission(String permission) {
        this.permission = permission;
    }

    public void setCost(double cost) {
        this.cost = cost;
    }

    public void setCooldown(int cooldown) {
        this.cooldown = cooldown;
    }

    public void write(ConfigurationSection section) {
        LocationUtil.write(section, location);
        section.set("category", category);
        section.set("icon", icon.name());
        section.set("description", description);
        section.set("permission", permission);
        section.set("cost", cost);
        section.set("cooldown", cooldown);
    }

    public static WarpData read(String name, ConfigurationSection section) {
        Location location = LocationUtil.read(section);
        if (location == null) {
            return null;
        }
        WarpData warp = new WarpData(name, location);
        warp.setCategory(section.getString("category", "publicos"));
        warp.setDescription(section.getString("description", "Warp publico"));
        warp.setPermission(section.getString("permission", ""));
        warp.setCost(section.getDouble("cost", 0.0));
        warp.setCooldown(section.getInt("cooldown", 10));
        try {
            warp.setIcon(Material.valueOf(section.getString("icon", "ENDER_PEARL")));
        } catch (IllegalArgumentException ignored) {
            warp.setIcon(Material.ENDER_PEARL);
        }
        return warp;
    }
}
