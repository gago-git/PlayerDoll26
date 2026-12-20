package me.autobot.playerdoll.api.resolver;

import me.autobot.playerdoll.api.ReflectionUtil;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.*;

public final class ClientPackets {

    private static final String P = "net.minecraft.network.protocol.";
    // Other
    private static final Method componentGetStringMethod;
    // Common
    public static final Class<?> commonKeepAlive = ReflectionUtil.firstClass(P + "common.ClientboundKeepAlivePacket");
    public static final Class<?> commonDisconnect = ReflectionUtil.firstClass(P + "common.ClientboundDisconnectPacket");

    // 1.20.4+
    public static final Class<?> commonResourcePackPush_1204 = ReflectionUtil.firstClass(P + "common.ClientboundResourcePackPushPacket");

    // 1.20.2
    public static final Class<?> commonResourcePack_1202 = ReflectionUtil.firstClass(P + "common.ClientboundResourcePackPacket");

    private static final Method getKeepAliveIdMethod;
    private static final Method getCommonDisconnectReasonMethod;
    private static final Method getLoginDisconnectReasonMethod;

    public static Method getResourcePackRequiredMethod;

    // 1.20.4+
    public static Method getResourcePackPushUUIDMethod;

    // Login
    public static final Class<?> loginCompression = ReflectionUtil.firstClass(
            P + "login.ClientboundSetupCompressionPacket",
            P + "login.ClientboundLoginCompressionPacket",
            P + "login.PacketLoginOutSetCompression"
    );
    public static final boolean isDeferredCompression = loginCompression != null
            && loginCompression.getSimpleName().equals("ClientboundSetupCompressionPacket");
    public static final Class<?> loginGameProfile = ReflectionUtil.firstClass(
            P + "login.ClientboundLoginFinishedPacket",
            P + "login.ClientboundGameProfilePacket",
            P + "login.PacketLoginOutSuccess"
    );
    public static final Class<?> loginDisconnect = ReflectionUtil.firstClass(
            P + "login.ClientboundLoginDisconnectPacket",
            P + "login.PacketLoginOutDisconnect"
    );
    private static final Method getCompressionThresholdMethod;

    // Configuration
    public static final Class<?> configSelectKnownPacks = ReflectionUtil.firstClass(P + "configuration.ClientboundSelectKnownPacks");
    public static final Class<?> configCodeOfConduct = ReflectionUtil.firstClass(P + "configuration.ClientboundCodeOfConductPacket");
    public static final Class<?> configFinishConfig = ReflectionUtil.firstClass(P + "configuration.ClientboundFinishConfigurationPacket");

    public static Method getSelectKnownPacksMethod;

    // Game
    public static final Class<?> gameLogin = ReflectionUtil.firstClass(
            P + "game.ClientboundLoginPacket",
            P + "game.PacketPlayOutLogin"
    );
    public static final Class<?> gameDeathScreen = ReflectionUtil.firstClass(P + "game.ClientboundPlayerCombatKillPacket");
    public static final Class<?> gameEvent = ReflectionUtil.firstClass(
            P + "game.ClientboundGameEventPacket",
            P + "game.PacketPlayOutGameStateChange"
    );
    public static final Class<?> gamePlayerPosition = ReflectionUtil.firstClass(
            P + "game.ClientboundPlayerPositionPacket",
            P + "game.PacketPlayOutPosition"
    );

    private static final Method getPlayerPositionPacketIdMethod;
    private static final Field gameEventTypeField;
    private static final Field gameEventTypeIdField;

    public static final Set<Class<?>> packetSet = new HashSet<>() {{
        add(commonKeepAlive);
        add(commonDisconnect);
        add(gameDeathScreen);
        add(gameEvent);
        add(gamePlayerPosition);
    }};

    static {
        // Component
        Class<?> componentClass = ReflectionUtil.firstClass(
                "net.minecraft.network.chat.Component",
                "net.minecraft.network.chat.IChatBaseComponent"
        );
        Objects.requireNonNull(componentClass, "Component/IChatBaseComponent.class");
        componentGetStringMethod = Arrays.stream(componentClass.getDeclaredMethods())
                .filter(method -> method.getReturnType() == String.class && method.getParameterCount() == 0 && !Modifier.isStatic(method.getModifiers()))
                .filter(method -> method.getName().equals("getString"))
                .findFirst()
                .orElseGet(() -> Arrays.stream(componentClass.getDeclaredMethods())
                        .filter(method -> method.getReturnType() == String.class && method.getParameterCount() == 0 && !Modifier.isStatic(method.getModifiers()))
                        .findFirst()
                        .orElse(null));
        if (componentGetStringMethod != null) {
            componentGetStringMethod.setAccessible(true);
        }

        // Common
        Objects.requireNonNull(commonKeepAlive, "ClientboundKeepAlivePacket.class");
        getKeepAliveIdMethod = Arrays.stream(commonKeepAlive.getDeclaredMethods())
                .filter(method -> method.getReturnType() == long.class && method.getParameterCount() == 0)
                .findFirst()
                .orElseThrow();
        getKeepAliveIdMethod.setAccessible(true);

        Objects.requireNonNull(commonDisconnect, "ClientboundDisconnectPacket.class");
        getCommonDisconnectReasonMethod = Arrays.stream(commonDisconnect.getDeclaredMethods())
                .filter(method -> method.getReturnType() == componentClass && method.getParameterCount() == 0)
                .findFirst()
                .orElseThrow();
        getCommonDisconnectReasonMethod.setAccessible(true);

        Objects.requireNonNull(loginDisconnect, "ClientboundLoginDisconnectPacket.class");
        getLoginDisconnectReasonMethod = Arrays.stream(loginDisconnect.getDeclaredMethods())
                .filter(method -> method.getReturnType() == componentClass && method.getParameterCount() == 0)
                .findFirst()
                .orElseThrow();
        getLoginDisconnectReasonMethod.setAccessible(true);

        // Login
        Objects.requireNonNull(loginCompression, "ClientboundLoginCompressionPacket.class");
        getCompressionThresholdMethod = Arrays.stream(loginCompression.getDeclaredMethods())
                .filter(method -> method.getReturnType() == int.class && method.getParameterCount() == 0)
                .findFirst()
                .orElseThrow();
        getCompressionThresholdMethod.setAccessible(true);

        // Config
        if (configSelectKnownPacks != null) {
            getSelectKnownPacksMethod = Arrays.stream(configSelectKnownPacks.getDeclaredMethods())
                    .filter(method -> method.getReturnType() == List.class && method.getParameterCount() == 0)
                    .findFirst()
                    .orElseThrow();
            getSelectKnownPacksMethod.setAccessible(true);
        }

        Objects.requireNonNull(gamePlayerPosition, "ClientboundPlayerPositionPacket.class");
        getPlayerPositionPacketIdMethod = Arrays.stream(gamePlayerPosition.getDeclaredMethods())
                .filter(method -> method.getReturnType() == int.class && method.getParameterCount() == 0)
                .findFirst()
                .orElseThrow();
        getPlayerPositionPacketIdMethod.setAccessible(true);

        // Game event type inspection (for WIN_GAME == 4)
        Field resolvedEventField = null;
        Field resolvedEventIdField = null;
        if (gameEvent != null) {
            Class<?> eventTypeClass = ReflectionUtil.firstClass(
                    P + "game.ClientboundGameEventPacket$Type",
                    P + "game.PacketPlayOutGameStateChange$a"
            );
            if (eventTypeClass != null) {
                resolvedEventField = Arrays.stream(gameEvent.getDeclaredFields())
                        .filter(field -> !Modifier.isStatic(field.getModifiers()) && field.getType() == eventTypeClass)
                        .findFirst()
                        .orElse(null);
                resolvedEventIdField = Arrays.stream(eventTypeClass.getDeclaredFields())
                        .filter(field -> !Modifier.isStatic(field.getModifiers()) && field.getType() == int.class)
                        .findFirst()
                        .orElse(null);
                if (resolvedEventField != null) {
                    resolvedEventField.setAccessible(true);
                }
                if (resolvedEventIdField != null) {
                    resolvedEventIdField.setAccessible(true);
                }
            }
        }
        gameEventTypeField = resolvedEventField;
        gameEventTypeIdField = resolvedEventIdField;

        if (commonResourcePack_1202 != null) {
            getResourcePackRequiredMethod = Arrays.stream(commonResourcePack_1202.getDeclaredMethods())
                    .filter(method -> method.getReturnType() == boolean.class && method.getParameterCount() == 0)
                    .findFirst().orElseThrow();
            getResourcePackRequiredMethod.setAccessible(true);
        }

        if (commonResourcePackPush_1204 != null) {
            getResourcePackPushUUIDMethod = Arrays.stream(commonResourcePackPush_1204.getDeclaredMethods())
                    .filter(method -> method.getReturnType() == UUID.class && method.getParameterCount() == 0)
                    .findFirst()
                    .orElseThrow();
            getResourcePackPushUUIDMethod.setAccessible(true);
            getResourcePackRequiredMethod = Arrays.stream(commonResourcePackPush_1204.getDeclaredMethods())
                    .filter(method -> method.getReturnType() == boolean.class && method.getParameterCount() == 0)
                    .findFirst().orElseThrow();
            getResourcePackRequiredMethod.setAccessible(true);
        }
    }

    private static String componentToString(Object component) {
        if (component == null) {
            return "";
        }
        if (componentGetStringMethod != null) {
            return ReflectionUtil.invokeMethod(String.class, componentGetStringMethod, component);
        }
        return component.toString();
    }

    public static long getKeepAliveId(Object packet) {
        return ReflectionUtil.invokeMethod(Long.class, getKeepAliveIdMethod, packet);
    }

    public static int getCompressionThreshold(Object packet) {
        return ReflectionUtil.invokeMethod(Integer.class, getCompressionThresholdMethod, packet);
    }

    public static String getCommonDisconnectReason(Object packet) {
        return componentToString(ReflectionUtil.invokeMethod(getCommonDisconnectReasonMethod, packet));
    }

    public static String getLoginDisconnectReason(Object packet) {
        return componentToString(ReflectionUtil.invokeMethod(getLoginDisconnectReasonMethod, packet));
    }

    public static List<?> getSelectKnownPacks(Object packet) {
        return ReflectionUtil.invokeMethod(List.class, getSelectKnownPacksMethod, packet);
    }

    public static int getPlayerPositionPacketId(Object packet) {
        return ReflectionUtil.invokeMethod(Integer.class, getPlayerPositionPacketIdMethod, packet);
    }

    public static boolean isWinGameEvent(Object packet) {
        if (packet == null || gameEventTypeField == null || gameEventTypeIdField == null) {
            return false;
        }
        Object eventType = ReflectionUtil.getField(gameEventTypeField, packet);
        if (eventType == null) {
            return false;
        }
        Object id = ReflectionUtil.getField(gameEventTypeIdField, eventType);
        return id instanceof Integer intId && intId == 4;
    }
}
