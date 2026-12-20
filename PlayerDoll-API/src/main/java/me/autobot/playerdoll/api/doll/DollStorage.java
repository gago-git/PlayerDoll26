package me.autobot.playerdoll.api.doll;

import org.bukkit.permissions.PermissionAttachment;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class DollStorage {

    public static final Map<UUID, Doll> ONLINE_DOLLS = new ConcurrentHashMap<>();

    public static final Map<UUID, ExtendPlayer> ONLINE_TRANSFORMS = new ConcurrentHashMap<>();

    public static final Map<UUID, Integer> PLAYER_CREATION_COUNTS = new ConcurrentHashMap<>();

    public static final Map<UUID, PermissionAttachment> DOLL_PERMISSIONS = new ConcurrentHashMap<>();
}
