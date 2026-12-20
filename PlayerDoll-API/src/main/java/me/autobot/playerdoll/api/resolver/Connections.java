package me.autobot.playerdoll.api.resolver;

import io.netty.channel.Channel;
import io.netty.channel.ChannelPipeline;
import me.autobot.playerdoll.api.PlayerDollAPI;
import me.autobot.playerdoll.api.ReflectionUtil;
import me.autobot.playerdoll.api.constant.AbsServerBranch;

import java.lang.reflect.*;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

public final class Connections {

    // ConnectionFetcher Start
    public static Field vanillaConnectionListenerField;
    public static final Field connectionListField;
    public static final boolean FOLIA = PlayerDollAPI.getServerBranch() == AbsServerBranch.FOLIA;
    public static final Class<?> C_PACKET_LISTENER = ReflectionUtil.getClass("net.minecraft.network.PacketListener");
    public static final Field connectionPacketListenerField;
    public static final Field connectionChannelField;
    public static final Class<?> NMSLoginListenerClass = firstClass(
            "net.minecraft.network.protocol.login.ServerLoginPacketListener",
            "net.minecraft.server.network.LoginListener"
    );
    // Set Here
    public static Class<?> convertPlayerCustomLoginListenerClass = null;
    // Set Here
    public static Class<?> dollCustomLoginListenerClass = null;
    public static Constructor<?> dollCustomLoginListenerConstructor = null;
    // ConnectionFetcher End

    // Connection Start
    public static final Method configureSerializationMethod;
    public static final Object packetFlow_Clientbound;
    public static final Object packetFlow_Serverbound;
    // Connection End


    // ConnectionFetcher Start
    static {
        Class<?> connectionClass = firstClass(
                "net.minecraft.network.Connection",
                "net.minecraft.network.NetworkManager"
        );
        Objects.requireNonNull(connectionClass, "connectionClass");

        if (FOLIA) {
            try {
                Class<?> foliaRegoinizedServerClass = ReflectionUtil.getFoliaRegoinizedServerClass();
                connectionListField = foliaRegoinizedServerClass.getDeclaredField("connections");
                connectionListField.setAccessible(true);
            } catch (NoSuchFieldException e) {
                throw new RuntimeException(e);
            }
        } else {
            // ServerConnectionListener (mojang) / ServerConnection
            Class<?> serverConnectionListenerClass = firstClass(
                    "net.minecraft.server.network.ServerConnectionListener",
                    "net.minecraft.server.network.ServerConnection"
            );
            Objects.requireNonNull(serverConnectionListenerClass, "serverConnectionListenerClass");

            vanillaConnectionListenerField = Arrays.stream(ReflectionUtil.getDedicatedServerClass().getSuperclass().getDeclaredFields())
                    .filter(field -> serverConnectionListenerClass.isAssignableFrom(field.getType()))
                    .findFirst()
                    .orElseGet(() -> Arrays.stream(ReflectionUtil.getDedicatedServerClass().getDeclaredFields())
                            .filter(field -> serverConnectionListenerClass.isAssignableFrom(field.getType()))
                            .findFirst()
                            .orElseThrow())
                    ;
            vanillaConnectionListenerField.setAccessible(true);

            connectionListField = Arrays.stream(serverConnectionListenerClass.getDeclaredFields())
                    .filter(field -> field.getType() == List.class)
                    .filter(field -> {
                        Type genericType = field.getGenericType();
                        if (genericType instanceof ParameterizedType parameterizedType) {
                            return parameterizedType.getActualTypeArguments()[0] == connectionClass;
                        }
                        return field.getName().equals("connections");
                    })
                    .findFirst()
                    .orElseThrow();
            connectionListField.setAccessible(true);
        }
        List<Field> packetListenerFields = Arrays.stream(connectionClass.getDeclaredFields())
                .filter(field -> field.getType() == C_PACKET_LISTENER)
                .toList();
        connectionPacketListenerField = packetListenerFields.stream()
                .filter(field -> field.getName().equals("packetListener"))
                .findFirst()
                .orElseGet(() -> {
                    if (packetListenerFields.size() >= 2) {
                        // Historical fallback that worked across older versions.
                        return packetListenerFields.get(1);
                    }
                    return packetListenerFields.stream().findFirst().orElseThrow();
                });
        connectionPacketListenerField.setAccessible(true);

        connectionChannelField = Arrays.stream(connectionClass.getFields())
                .filter(field -> field.getType() == Channel.class)
                .findFirst()
                .orElseThrow();
        connectionListField.setAccessible(true);
    }
    // ConnectionFetcher End

    // Connection Start
    static {
        // Connection.class / NetworkManager.class
        Class<?> connectionClass = firstClass(
                "net.minecraft.network.Connection",
                "net.minecraft.network.NetworkManager"
        );
        // PacketFlow.class / EnumProtocolDirection.class
        Class<?> packetFlowClass = firstClass(
                "net.minecraft.network.protocol.PacketFlow",
                "net.minecraft.network.protocol.EnumProtocolDirection"
        );
        // BandwidthDebugMonitor.class
        Class<?> bandwidthDebugMonitorClass = ReflectionUtil.getClass("net.minecraft.network.BandwidthDebugMonitor");

        Objects.requireNonNull(connectionClass, "Connection.class");
        Objects.requireNonNull(packetFlowClass, "PacketFlow.class");

        Object[] enums = packetFlowClass.getEnumConstants();
        Objects.requireNonNull(enums, "PacketFlow$enums");

        packetFlow_Serverbound = enums[0];
        packetFlow_Clientbound = enums[1];

        configureSerializationMethod = Arrays.stream(connectionClass.getDeclaredMethods())
                .filter(method -> Modifier.isStatic(method.getModifiers()) && Modifier.isPublic(method.getModifiers()) && method.getReturnType() == void.class)
                .filter(method -> {
                    Class<?>[] param = method.getParameterTypes();
                    if (method.getParameterCount() == 3) {
                        return param[0] == ChannelPipeline.class && param[1] == packetFlowClass && param[2] == bandwidthDebugMonitorClass;
                    } else if (method.getParameterCount() == 4) {
                        return param[0] == ChannelPipeline.class && param[1] == packetFlowClass && param[2] == boolean.class && param[3] == bandwidthDebugMonitorClass;
                    }
                    return false;
                })
                .findFirst().orElseThrow();
        configureSerializationMethod.setAccessible(true);
    }
    // Connection End

    private static Class<?> firstClass(String... classNames) {
        for (String className : classNames) {
            Class<?> clazz = ReflectionUtil.getClass(className);
            if (clazz != null) {
                return clazz;
            }
        }
        return null;
    }
}
