package me.autobot.playerdoll.api;

import me.autobot.playerdoll.api.constant.AbsServerBranch;
import me.autobot.playerdoll.api.constant.AbsServerVersion;

public final class BuiltinImpl {

    private static BuiltinImpl instance = null;

    public static void init() {
        if (instance == null) {
            instance = new BuiltinImpl();
        }
    }

    public BuiltinImpl() {
        registerServerBranch();
        registerServerVersion();
    }

    private void registerServerBranch() {
        AbsServerBranch.SPIGOT = new AbsServerBranch("me.autobot.playerdoll.scheduler.BukkitScheduler") {
            @Override
            public String registerName() {
                return "SPIGOT";
            }

            @Override
            public boolean match() {
                return ReflectionUtil.hasClass("org.spigotmc.SpigotConfig");
            }
        };
        AbsServerBranch.PAPER = new AbsServerBranch("me.autobot.playerdoll.scheduler.BukkitScheduler") {
            @Override
            public String registerName() {
                return "PAPERSERIES";
            }

            @Override
            public boolean match() {
                return ReflectionUtil.hasClass("com.destroystokyo.paper.PaperConfig") ||
                        ReflectionUtil.hasClass("io.papermc.paper.configuration.Configuration");
            }
        };

        AbsServerBranch.FOLIA = new AbsServerBranch("me.autobot.playerdoll.addon.FoliaScheduler") {
            @Override
            public String registerName() {
                return "FOLIA";
            }

            @Override
            public boolean match() {
                return ReflectionUtil.getFoliaRegoinizedServerClass() != null;
            }
        };
    }

    private void registerServerVersion() {
        AbsServerVersion.v26_1_R1 = new AbsServerVersion(775) {
            @Override
            public String registerVersion() {
                return "v26_1_R1";
            }

            @Override
            public boolean match(String ver) {
                return ver.matches("26\\.1|26\\.1\\.1|26\\.1\\.2");
            }
        };

        AbsServerVersion.v26_2_R1 = new AbsServerVersion(776) {
            @Override
            public String registerVersion() {
                return "v26_2_R1";
            }

            @Override
            public boolean match(String ver) {
                return ver.matches("26\\.2");
            }
        };

        AbsServerVersion.v26_3_R1 = new AbsServerVersion(777) {
            @Override
            public String registerVersion() {
                return "v26_3_R1";
            }

            @Override
            public boolean match(String ver) {
                return ver.matches("26\\.3");
            }
        };

        AbsServerVersion.v26_4_R1 = new AbsServerVersion(778) {
            @Override
            public String registerVersion() {
                return "v26_4_R1";
            }

            @Override
            public boolean match(String ver) {
                return ver.matches("26\\.4");
            }
        };

        AbsServerVersion.v26_4_R2 = new AbsServerVersion(779) {
            @Override
            public String registerVersion() {
                return "v26_4_R2";
            }

            @Override
            public boolean match(String ver) {
                return ver.matches("26\\.4\\.1");
            }
        };
    }
}
