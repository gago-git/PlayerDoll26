package me.autobot.playerdoll.api;

import me.autobot.playerdoll.api.command.CommandBuilder;
import me.autobot.playerdoll.api.config.ConfigLoader;
import me.autobot.playerdoll.api.connection.Connection;
import me.autobot.playerdoll.api.constant.AbsServerBranch;
import me.autobot.playerdoll.api.constant.AbsServerVersion;
import me.autobot.playerdoll.api.registry.AddonRegistry;
import me.autobot.playerdoll.api.scheduler.SchedulerAPI;
import me.autobot.playerdoll.api.skin.SkinService;

import java.util.logging.Logger;

public final class PlayerDollAPI {
    private static PlayerDollPlugin instance = null;
    private static Logger coloredLogger = null;
    private static SchedulerAPI scheduler = null;

    private static Connection connection = null;
    private PlayerDollAPI() {}


    public static PlayerDollPlugin getInstance() {
        if (instance == null || !instance.isEnabled()) {
            throw new IllegalStateException("Cannot Find PlayerDoll or Plugin has not Enabled.");
        }
        return instance;
    }
    public static void setInstance(PlayerDollPlugin plugin) {
        instance = plugin;
        coloredLogger = plugin != null ? new ColoredConsoleLogger(plugin.getLogger()) : null;
    }
    public static void removeInstance() {
        instance = null;
        coloredLogger = null;
    }


    public static Logger getLogger() {
        return coloredLogger != null ? coloredLogger : instance.getLogger();
    }


    public static SchedulerAPI getScheduler() {
        if (scheduler == null) {
            throw new IllegalStateException("Cannot Find Scheduler.");
        }
        return scheduler;
    }
    public static void setScheduler(SchedulerAPI schedulerImpl) {
        scheduler = schedulerImpl;
    }

//
//    public static CommandBuilderAPI getCommandAPI() {
//        if (commandAPI == null) {
//            throw new IllegalStateException("Cannot Find CommandAPI.");
//        }
//        return commandAPI;
//    }
//    public static void setCommandAPI(CommandBuilderAPI commandImpl) {
//        commandAPI = commandImpl;
//    }
//
//

    public static Connection getConnection() {
        return connection;
    }

    public static void setConnection(Connection connectionImpl) {
        connection = connectionImpl;
    }


    public static FileUtil getFileUtil() {
        return instance.getFileUtil();
    }
    public static ConfigLoader getConfigLoader() {
        return instance.getConfigLoader();
    }
    public static int getOriginalMaxPlayer() {
        return instance.getOriginalMaxPlayer();
    }
    public static AbsServerVersion getServerVersion() {
        return instance.getServerVersion();
    }
    public static AbsServerBranch getServerBranch() {
        return instance.getServerBranch();
    }

    public static AddonRegistry getAddonRegistry() {
        return instance.getAddonRegistry();
    }

    public static CommandBuilder getCommandBuilder() {
        return instance.getCommandBuilder();
    }

    public static SkinService getSkinService() {
        return instance.getSkinService();
    }

}
