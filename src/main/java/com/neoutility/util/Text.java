package com.neoutility.util;

import org.bukkit.ChatColor;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.FileConfiguration;

public final class Text {
    private Text() {
    }

    public static String color(String text) {
        return ChatColor.translateAlternateColorCodes('&', text == null ? "" : text);
    }

    public static String strip(String text) {
        return ChatColor.stripColor(color(text));
    }

    public static void send(CommandSender sender, FileConfiguration config, String message) {
        sender.sendMessage(color(config.getString("general.prefix", "&bNeoUtility &8»") + " &f" + message));
    }

    public static String money(double value) {
        if (value == Math.rint(value)) {
            return "$" + String.format("%,.0f", value);
        }
        return "$" + String.format("%,.2f", value);
    }
}
