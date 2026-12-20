package me.autobot.playerdoll.netty.protocol;

import io.netty.buffer.ByteBuf;
import me.autobot.playerdoll.api.PlayerDollAPI;
import me.autobot.playerdoll.api.ReflectionUtil;
import me.autobot.playerdoll.api.constant.AbsServerVersion;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.util.Arrays;
import java.util.Objects;
import java.util.function.BiFunction;
import java.util.function.Function;

public abstract class Post1_20_R4_Protocols {
    public static final Object CLIENT_LOGIN_PROTOCOL;
    public static final Object CLIENT_CONFIGURATION_PROTOCOL;
    public static final Object CLIENT_PLAY_PROTOCOL;

    public static final Object SERVER_LOGIN_PROTOCOL;
    public static final Object SERVER_CONFIGURATION_PROTOCOL;
    public static final Object SERVER_PLAY_PROTOCOL;

    private static final Method codecMethod;
    private static final Method decodeMethod;
    private static final Method encodeMethod;

    static {
        final String s = "net.minecraft.network.protocol.";

        Class<?> protocolInfoClass = ReflectionUtil.firstClass("net.minecraft.network.ProtocolInfo");
        Objects.requireNonNull(protocolInfoClass, "ProtocolInfo.class");

        codecMethod = Arrays.stream(protocolInfoClass.getDeclaredMethods())
                .filter(method -> {
                    if (method.getGenericReturnType() instanceof ParameterizedType type) {
                        Type[] types = type.getActualTypeArguments();
                        return types.length == 2 && types[0] == ByteBuf.class;
                    }
                    return false;
                })
                .findFirst().orElseThrow();
        codecMethod.setAccessible(true);

        Class<?> streamDecoderClass = ReflectionUtil.firstClass("net.minecraft.network.codec.StreamDecoder");
        Objects.requireNonNull(streamDecoderClass, "StreamDecoder.class");

        decodeMethod = streamDecoderClass.getMethods()[0];
        decodeMethod.setAccessible(true);

        Class<?> streamEncoderClass = ReflectionUtil.firstClass("net.minecraft.network.codec.StreamEncoder");
        Objects.requireNonNull(streamEncoderClass, "StreamEncoder.class");

        encodeMethod = streamEncoderClass.getMethods()[0];
        encodeMethod.setAccessible(true);

        Class<?> loginProtocolsClass = ReflectionUtil.firstClass(s + "login.LoginProtocols");
        Class<?> configProtocolsClass = ReflectionUtil.firstClass(s + "configuration.ConfigurationProtocols");
        Class<?> playProtocolsClass = ReflectionUtil.firstClass(s + "game.GameProtocols");

        Objects.requireNonNull(loginProtocolsClass, "LoginProtocols.class");
        Objects.requireNonNull(configProtocolsClass, "ConfigurationProtocols.class");
        Objects.requireNonNull(playProtocolsClass, "GameProtocols.class");

        Class<?> clientPacketListenerClass = ReflectionUtil.firstClass(
                "net.minecraft.network.ClientboundPacketListener",
                "net.minecraft.network.protocol.game.PacketListenerPlayOut"
        );
        Objects.requireNonNull(clientPacketListenerClass, "ClientboundPacketListener.class");

        Class<?> serverPacketListenerClass = ReflectionUtil.firstClass(
                "net.minecraft.network.protocol.game.ServerPacketListener",
                "net.minecraft.network.protocol.game.PacketListenerPlayIn"
        );
        Objects.requireNonNull(serverPacketListenerClass, "ServerPacketListener.class");

        BiFunction<Class<?>, Boolean, Field> getProtocol = (c, b) -> {
            Field field = Arrays.stream(c.getDeclaredFields()).filter(f -> {
                        if (f.getGenericType() instanceof ParameterizedType type) {
                            Type[] types = type.getActualTypeArguments();
                            Class<?> bound = b ? clientPacketListenerClass : serverPacketListenerClass;
                            return types.length == 1 && bound.isAssignableFrom((Class<?>) types[0]);
                        }
                        return false;
                    })
                    .findFirst()
                    .orElseThrow();
            field.setAccessible(true);
            return field;
        };

        CLIENT_LOGIN_PROTOCOL = ReflectionUtil.getField(getProtocol.apply(loginProtocolsClass, true), null);
        CLIENT_CONFIGURATION_PROTOCOL = ReflectionUtil.getField(getProtocol.apply(configProtocolsClass, true), null);
        SERVER_LOGIN_PROTOCOL = ReflectionUtil.getField(getProtocol.apply(loginProtocolsClass, false), null);
        SERVER_CONFIGURATION_PROTOCOL = ReflectionUtil.getField(getProtocol.apply(configProtocolsClass, false), null);

        Class<?> registryFrozenClass = ReflectionUtil.firstClass(
                "net.minecraft.core.RegistryAccess$Frozen",
                "net.minecraft.core.IRegistryCustom$Dimension"
        );
        Objects.requireNonNull(registryFrozenClass, "RegistryAccess$Frozen.class");
        Method registryFrozenMethod = Arrays.stream(ReflectionUtil.getDedicatedServerClass().getSuperclass().getDeclaredMethods())
                .filter(method -> method.getReturnType() == registryFrozenClass && method.getParameterCount() == 0)
                .findFirst()
                .orElseGet(() -> Arrays.stream(ReflectionUtil.getDedicatedServerClass().getDeclaredMethods())
                        .filter(method -> method.getReturnType() == registryFrozenClass && method.getParameterCount() == 0)
                        .findFirst()
                        .orElseThrow());
        registryFrozenMethod.setAccessible(true);
        Object registryFrozen = ReflectionUtil.invokeMethod(registryFrozenMethod, ReflectionUtil.getDedicatedServerInstance());

        BiFunction<Class<?>, Boolean, Field> getGameProtocolTemplate = (c, b) -> {
            Field field = Arrays.stream(c.getDeclaredFields()).filter(f -> {
                        if (f.getGenericType() instanceof ParameterizedType type) {
                            Type[] types = type.getActualTypeArguments();
                            Class<?> bound = b ? clientPacketListenerClass : serverPacketListenerClass;
                            return bound.isAssignableFrom((Class<?>) types[0]);
                        }
                        return false;
                    })
                    .findFirst()
                    .orElseThrow();
            field.setAccessible(true);
            return field;
        };

        boolean usesSplitUnbound = PlayerDollAPI.getServerVersion().getProtocol() >= AbsServerVersion.v1_21_R4.getProtocol();
        Method unboundBindMethod;
        if (usesSplitUnbound) {
            Class<?> protocolInfoUnboundClass = ReflectionUtil.firstClass("net.minecraft.network.protocol.SimpleUnboundProtocol");
            Objects.requireNonNull(protocolInfoUnboundClass, "SimpleUnboundProtocol.class");
            unboundBindMethod = Arrays.stream(protocolInfoUnboundClass.getDeclaredMethods())
                    .filter(method -> method.getReturnType() == protocolInfoClass)
                    .findFirst()
                    .orElseThrow();
            unboundBindMethod.setAccessible(true);
        } else {
            Class<?> protocolInfoUnboundClass = ReflectionUtil.firstClass(
                    "net.minecraft.network.ProtocolInfo$Unbound",
                    "net.minecraft.network.ProtocolInfo$a"
            );
            Objects.requireNonNull(protocolInfoUnboundClass, "ProtocolInfo$Unbound.class");
            unboundBindMethod = Arrays.stream(protocolInfoUnboundClass.getDeclaredMethods())
                    .filter(method -> method.getReturnType() == protocolInfoClass)
                    .findFirst()
                    .orElseThrow();
            unboundBindMethod.setAccessible(true);
        }

        Class<?> registryFriendlyByteBufClass = ReflectionUtil.firstClass("net.minecraft.network.RegistryFriendlyByteBuf");
        Objects.requireNonNull(registryFriendlyByteBufClass, "RegistryFriendlyByteBuf.class");
        Method decoratorMethod = Arrays.stream(registryFriendlyByteBufClass.getDeclaredMethods())
                .filter(method -> method.getReturnType() == Function.class)
                .findFirst().orElseThrow();
        decoratorMethod.setAccessible(true);

        if (usesSplitUnbound) {
            Class<?> protocolInfoUnboundClass = ReflectionUtil.firstClass("net.minecraft.network.protocol.UnboundProtocol");
            Objects.requireNonNull(protocolInfoUnboundClass, "UnboundProtocol.class");
            Method _unboundBindMethod = Arrays.stream(protocolInfoUnboundClass.getDeclaredMethods())
                    .filter(method -> method.getReturnType() == protocolInfoClass)
                    .findFirst()
                    .orElseThrow();
            _unboundBindMethod.setAccessible(true);

            Object clientPlayProtocolTemplate = ReflectionUtil.getField(getGameProtocolTemplate.apply(playProtocolsClass, true), null);
            Object serverPlayProtocolTemplate = ReflectionUtil.getField(getGameProtocolTemplate.apply(playProtocolsClass, false), null);
            Object decoratorFunction = ReflectionUtil.invokeMethod(decoratorMethod, null, registryFrozen);

            CLIENT_PLAY_PROTOCOL = ReflectionUtil.invokeMethod(unboundBindMethod, clientPlayProtocolTemplate, decoratorFunction);
            // Context
            SERVER_PLAY_PROTOCOL = ReflectionUtil.invokeMethod(_unboundBindMethod, serverPlayProtocolTemplate, decoratorFunction, null);
        } else {
            Object clientPlayProtocolTemplate = ReflectionUtil.getField(getGameProtocolTemplate.apply(playProtocolsClass, true), null);
            Object serverPlayProtocolTemplate = ReflectionUtil.getField(getGameProtocolTemplate.apply(playProtocolsClass, false), null);
            Object decoratorFunction = ReflectionUtil.invokeMethod(decoratorMethod, null, registryFrozen);

            CLIENT_PLAY_PROTOCOL = ReflectionUtil.invokeMethod(unboundBindMethod, clientPlayProtocolTemplate, decoratorFunction);
            SERVER_PLAY_PROTOCOL = ReflectionUtil.invokeMethod(unboundBindMethod, serverPlayProtocolTemplate, decoratorFunction);
        }
    }

    public static Object getCodec(Object protocol) {
        return ReflectionUtil.invokeMethod(codecMethod, protocol);
    }

    public static Object getDecode(Object codec, ByteBuf byteBuf) {
        return ReflectionUtil.invokeMethod(decodeMethod, codec, byteBuf);
    }

    public static void getEncode(Object codec, ByteBuf byteBuf, Object packet) {
        ReflectionUtil.invokeMethod(encodeMethod, codec, byteBuf, packet);
    }
}
