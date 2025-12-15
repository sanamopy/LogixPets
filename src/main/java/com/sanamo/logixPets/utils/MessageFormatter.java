package com.sanamo.logixPets.utils;

import java.text.SimpleDateFormat;
import java.util.Date;

/**
 * Formats messages with timestamps and status indicators like the example
 */
public class MessageFormatter {
    private static final SimpleDateFormat TIME_FORMAT = new SimpleDateFormat("hh:mm:ss a");

    /**
     * Formats a success message with timestamp and checkmark
     */
    public static String success(String message) {
        String time = TIME_FORMAT.format(new Date());
        return "§7" + time + " §a✓ §f" + message;
    }

    /**
     * Formats an error message with timestamp and X
     */
    public static String error(String message) {
        String time = TIME_FORMAT.format(new Date());
        return "§7" + time + " §c✗ §f" + message;
    }

    /**
     * Formats an info message with timestamp
     */
    public static String info(String message) {
        String time = TIME_FORMAT.format(new Date());
        return "§7" + time + " §7ℹ §f" + message;
    }

    /**
     * Formats a message with custom status
     */
    public static String format(String statusIcon, String statusColor, String message) {
        String time = TIME_FORMAT.format(new Date());
        return "§7" + time + " " + statusColor + statusIcon + " §f" + message;
    }

    /**
     * Formats a feature toggle message
     */
    public static String featureToggle(String featureName, boolean enabled) {
        if (enabled) {
            return success(featureName + " is now §aenabled§f.");
        } else {
            return error(featureName + " is now §cdisabled§f.");
        }
    }
}

