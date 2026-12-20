package me.autobot.playerdoll.api.connection;

import com.mojang.authlib.GameProfile;
import io.netty.channel.Channel;
import me.autobot.playerdoll.api.ReflectionUtil;
import me.autobot.playerdoll.api.resolver.Connections;
import org.bukkit.entity.Player;

import java.lang.reflect.Constructor;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.SocketAddress;
import java.util.List;
import java.util.Objects;

public class ConnectionFetcher {

    @SuppressWarnings("unchecked")
    public static List<Object> getServerConnectionList() {
        Object instance;
        if (Connections.FOLIA) {
            instance = ReflectionUtil.getFoliaRegoinizedServerInstance();
        } else {
            instance = ReflectionUtil.getField(Connections.vanillaConnectionListenerField, ReflectionUtil.getDedicatedServerInstance());
        }
        return (List<Object>) ReflectionUtil.getField(Connections.connectionListField, instance);
    }

    public static boolean startCursedConnection(String clientAddress, GameProfile profile, Player caller) {
        return startCursedConnection(null, clientAddress, profile, caller);
    }

    public static boolean startCursedConnection(SocketAddress clientLocalAddress, GameProfile profile, Player caller) {
        return startCursedConnection(clientLocalAddress, clientLocalAddress != null ? clientLocalAddress.toString() : null, profile, caller);
    }

    private static boolean startCursedConnection(SocketAddress clientLocalAddress, String clientAddress, GameProfile profile, Player caller) {
        List<Object> serverConnectionList = getServerConnectionList();
        synchronized (serverConnectionList) {
            for (Object connections : serverConnectionList) {
                Channel channel = getChannel(connections);
                if (channel == null) {
                    continue;
                }
                SocketAddress serverRemote = channel.remoteAddress();
                if (serverRemote == null) {
                    continue;
                }
                if (addressMatches(clientLocalAddress, clientAddress, serverRemote)) {
                    Object packetListener = getPacketListener(connections);
                    if (packetListener == null || !Connections.NMSLoginListenerClass.isInstance(packetListener)) {
                        return false;
                    }
                    new DollPacketInjector(channel);
                    setPacketListener(connections, newDollCustomServerLoginListener(connections, profile, caller));
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean addressMatches(SocketAddress clientLocal, String clientAddressStr, SocketAddress serverRemote) {
        if (clientAddressStr != null && clientAddressStr.equals(serverRemote.toString())) {
            return true;
        }
        if (clientLocal instanceof InetSocketAddress localInet && serverRemote instanceof InetSocketAddress remoteInet) {
            if (localInet.getPort() != remoteInet.getPort()) {
                return false;
            }
            InetAddress la = localInet.getAddress();
            InetAddress ra = remoteInet.getAddress();
            if (la != null && ra != null) {
                if (la.equals(ra)) {
                    return true;
                }
                if (la.isLoopbackAddress() && ra.isLoopbackAddress()) {
                    return true;
                }
            }
        }
        return false;
    }

    // ServerConnectionListener -> Connection (NetworkManager) -> PacketListener (Field)
    public static void setPacketListener(Object connection, Object listener) {
        ReflectionUtil.setField(Connections.connectionPacketListenerField, connection, listener);
    }

    // ServerConnectionListener -> Connection (NetworkManager) -> getPacketListener (Method)
    public static Object getPacketListener(Object connection) {
        return ReflectionUtil.getField(Connections.connectionPacketListenerField, connection);
    }

    // ServerConnectionListener -> Connection (NetworkManager) -> Channel (Field)
    public static Channel getChannel(Object connection) {
        return (Channel) ReflectionUtil.getField(Connections.connectionChannelField, connection);
    }

    public static void setDollCustomLoginListener(Constructor<?> constructor) {
        Objects.requireNonNull(constructor, "Class Constructor cannot be Null.");
        if (constructor.getParameterCount() != 4) {
            throw new IllegalArgumentException("Arguments Must Contain {MinecraftServer.class, Connection.class, GameProfile.class, Player.class}");
        }
        Class<?>[] params = constructor.getParameterTypes();
        if (params[0] == ReflectionUtil.getDedicatedServerClass().getSuperclass() && params[2] == GameProfile.class && params[3] == Player.class) {
            Connections.dollCustomLoginListenerConstructor = constructor;
            Connections.dollCustomLoginListenerClass = constructor.getDeclaringClass();
        } else {
            throw new IllegalArgumentException("Wrong Argument Types {MinecraftServer.class, Connection.class, GameProfile.class, Player.class}");
        }
    }

    private static Object newDollCustomServerLoginListener(Object serverConnection, GameProfile profile, Player caller) {
        Objects.requireNonNull(Connections.dollCustomLoginListenerConstructor, "Doll Login Listener not Set.");
        return ReflectionUtil.newInstance(Connections.dollCustomLoginListenerConstructor, ReflectionUtil.getDedicatedServerInstance(), serverConnection, profile, caller);
    }
}
