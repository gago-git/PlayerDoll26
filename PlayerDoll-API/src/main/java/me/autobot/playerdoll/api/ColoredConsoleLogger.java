package me.autobot.playerdoll.api;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.command.ConsoleCommandSender;

import java.text.MessageFormat;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

/**
 * Logger wrapper that renders colored messages in the server console (ANSI via ConsoleCommandSender)
 * while delegating Throwable stacktraces to the underlying JavaPlugin logger.
 */
public final class ColoredConsoleLogger extends Logger {

    private static final String PREFIX = ChatColor.YELLOW + "[" + ChatColor.GOLD + "PlayerDoll" + ChatColor.YELLOW + "]" + ChatColor.RESET + " ";
    private final Logger delegate;

    public ColoredConsoleLogger(Logger delegate) {
        super(delegate.getName(), delegate.getResourceBundleName());
        this.delegate = delegate;
        setParent(delegate);
        setLevel(Level.ALL);
    }

    @Override
    public void log(LogRecord record) {
        if (record == null) {
            return;
        }
        if (record.getLevel().intValue() < Level.INFO.intValue()) {
            delegate.log(record);
            return;
        }
        if (record.getThrown() != null) {
            delegate.log(record);
            return;
        }

        String message = formatMessage(record);
        if (message == null || message.isEmpty()) {
            return;
        }

        ConsoleCommandSender console = Bukkit.getServer() != null ? Bukkit.getConsoleSender() : null;
        if (console == null) {
            delegate.log(record);
            return;
        }

        boolean hasExplicitColor = message.indexOf(ChatColor.COLOR_CHAR) >= 0;
        String bodyColor = hasExplicitColor ? "" : resolveBodyColor(record.getLevel(), message);
        String[] lines = message.split("\\r?\\n");
        for (String line : lines) {
            console.sendMessage(PREFIX + bodyColor + line);
        }
    }

    private static String formatMessage(LogRecord record) {
        String msg = record.getMessage();
        if (msg == null) {
            return null;
        }
        Object[] params = record.getParameters();
        if (params != null && params.length > 0 && msg.indexOf('{') >= 0) {
            try {
                return MessageFormat.format(msg, params);
            } catch (IllegalArgumentException ignored) {
                return msg;
            }
        }
        return msg;
    }

    private static String resolveBodyColor(Level level, String message) {
        if (level.intValue() >= Level.SEVERE.intValue()) {
            return ChatColor.RED.toString();
        }
        if (level.intValue() >= Level.WARNING.intValue()) {
            return ChatColor.YELLOW.toString();
        }
        if (message.startsWith("Ready [")
                || message.startsWith("Hooked into ")
                || message.contains("Loaded.")
                || message.contains("Successfully")
                || message.startsWith("Extracted ")) {
            return ChatColor.GREEN.toString();
        }
        if (message.startsWith("Doll client ")
                || message.contains("Wait for Login Listener")
                || message.startsWith("Setup Compression")
                || message.startsWith("Setup Deferred Compression")
                || message.contains("Ack packet received")
                || message.startsWith("Doll ")
                || message.startsWith("Saved config ")) {
            return ChatColor.AQUA.toString();
        }
        if (message.startsWith("Detected Server Version")
                || message.contains("Server is running on ")) {
            return ChatColor.LIGHT_PURPLE.toString();
        }
        return ChatColor.WHITE.toString();
    }
}
