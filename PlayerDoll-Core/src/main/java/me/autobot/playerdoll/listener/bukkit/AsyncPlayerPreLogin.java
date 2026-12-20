package me.autobot.playerdoll.listener.bukkit;

import io.netty.channel.Channel;
import me.autobot.playerdoll.api.PlayerDollAPI;
import me.autobot.playerdoll.api.ReflectionUtil;
import me.autobot.playerdoll.api.connection.ConnectionFetcher;
import me.autobot.playerdoll.api.doll.PlayerConvertInjector;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerPreLoginEvent;

import java.net.InetSocketAddress;
import java.net.SocketAddress;
import java.util.List;
import java.util.function.Function;

public class AsyncPlayerPreLogin implements Listener {

    private static final Class<?> loginListenerClass = ReflectionUtil.firstClass(
            "net.minecraft.server.network.ServerLoginPacketListenerImpl",
            "net.minecraft.server.network.LoginListener"
    );
    // Must be set
    public static volatile Function<Object, Boolean> checkProtocol;

    @EventHandler(priority = EventPriority.LOWEST)
    public void onPreLogin(AsyncPlayerPreLoginEvent event) {
        if (!PlayerDollAPI.getConfigLoader().getBasicConfig().convertPlayer.getValue()) {
            return;
        }
        if (loginListenerClass == null || checkProtocol == null) {
            return;
        }
        String address = event.getAddress().getHostAddress();
        try {
            // Prevent player logging-in too fast
            // Delay a bit to let the ConnectionList to update
            Thread.sleep(200);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return;
        }
        List<Object> connectionList = ConnectionFetcher.getServerConnectionList();
        synchronized (connectionList) {
            for (Object connections : connectionList) {
                Channel channel = ConnectionFetcher.getChannel(connections);
                if (channel == null) {
                    continue;
                }
                SocketAddress remoteAddr = channel.remoteAddress();
                if (!(remoteAddr instanceof InetSocketAddress inetAddress) || inetAddress.getAddress() == null) {
                    continue;
                }
                if (!inetAddress.getAddress().getHostAddress().equals(address)) {
                    continue;
                }
                Object packetListener = ConnectionFetcher.getPacketListener(connections);
                if (packetListener != null && loginListenerClass.equals(packetListener.getClass())) {
                    if (Boolean.TRUE.equals(checkProtocol.apply(packetListener))) {
                        if (channel.pipeline().get("packet_handler") != null && channel.pipeline().get("player_convert_injector") == null) {
                            PlayerDollAPI.getLogger().info("Capture Player Connection");
                            new PlayerConvertInjector(connections, channel);
                            break;
                        }
                    }
                }
            }
        }
    }
}
