package com.neoutility.model;

import com.neoutility.util.LocationUtil;
import org.bukkit.Location;
import org.bukkit.configuration.ConfigurationSection;

public class HomeData {
    private final String name;
    private final Location location;
    private final String biome;
    private long lastVisit;

    public HomeData(String name, Location location, String biome, long lastVisit) {
        this.name = name;
        this.location = location;
        this.biome = biome;
        this.lastVisit = lastVisit;
    }

    public String name() {
        return name;
    }

    public Location location() {
        return location;
    }

    public String biome() {
        return biome;
    }

    public long lastVisit() {
        return lastVisit;
    }

    public void markVisited() {
        this.lastVisit = System.currentTimeMillis();
    }

    public void write(ConfigurationSection section) {
        LocationUtil.write(section, location);
        section.set("biome", biome);
        section.set("last-visit", lastVisit);
    }

    public static HomeData read(String name, ConfigurationSection section) {
        Location location = LocationUtil.read(section);
        if (location == null) {
            return null;
        }
        return new HomeData(name, location, section.getString("biome", "UNKNOWN"), section.getLong("last-visit"));
    }
}
