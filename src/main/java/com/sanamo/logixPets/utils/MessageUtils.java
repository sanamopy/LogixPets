package com.sanamo.logixPets.utils;

import org.bukkit.ChatColor;

/**
 * Utility class for message formatting
 */
public class MessageUtils {
    /**
     * Colorizes a string with Minecraft color codes
     */
    public static String colorize(String text) {
        if (text == null) return "";
        return ChatColor.translateAlternateColorCodes('&', text);
    }

    /**
     * Strips color codes from a string
     */
    public static String stripColor(String text) {
        if (text == null) return "";
        return ChatColor.stripColor(text);
    }

    /**
     * Formats a number with commas
     */
    public static String formatNumber(double number) {
        return String.format("%.1f", number);
    }

    /**
     * Formats a number with commas
     */
    public static String formatNumber(int number) {
        return String.valueOf(number);
    }
}

