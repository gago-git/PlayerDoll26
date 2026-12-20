package me.autobot.playerdoll.api.doll;

import io.netty.channel.Channel;
import io.netty.channel.ChannelDuplexHandler;
import io.netty.channel.ChannelHandlerContext;
import me.autobot.playerdoll.api.PlayerDollAPI;
import me.autobot.playerdoll.api.ReflectionUtil;
import me.autobot.playerdoll.api.connection.ConnectionFetcher;
import me.autobot.playerdoll.api.resolver.Connections;

import java.util.ArrayDeque;
import java.util.Queue;
import java.util.function.Consumer;

public class PlayerConvertInjector extends ChannelDuplexHandler {
    private static final Class<?> loginAckPacketClass = ReflectionUtil.firstClass("net.minecraft.network.protocol.login.ServerboundLoginAcknowledgedPacket");

    private final Channel channel;
    private final Object packetListener;
    public static volatile Consumer<Object> swapListenerFunc;
    private boolean suspend = false;
    private final Queue<Object> pendingMessages = new ArrayDeque<>();

    public PlayerConvertInjector(Object connection, Channel channel) {
        this.channel = channel;
        channel.pipeline().addBefore("packet_handler", "player_convert_injector", this);
        packetListener = ConnectionFetcher.getPacketListener(connection);
    }

    @Override
    public void channelRead(ChannelHandlerContext ctx, Object msg) throws Exception {
        if (suspend) {
            pendingMessages.add(msg);
            return;
        }
        if (loginAckPacketClass != null && loginAckPacketClass.isInstance(msg)) {
            if (packetListener == null || swapListenerFunc == null ||
                    (Connections.dollCustomLoginListenerClass != null && Connections.dollCustomLoginListenerClass.equals(packetListener.getClass()))) {
                if (channel.pipeline().get("player_convert_injector") != null) {
                    channel.pipeline().remove("player_convert_injector");
                }
                super.channelRead(ctx, msg);
                return;
            }
            suspend = true;
            PlayerDollAPI.getLogger().info("Found Acknowledged Packet for Player");
            Runnable t = () -> {
                try {
                    swapListenerFunc.accept(packetListener);
                } finally {
                    ctx.executor().execute(() -> {
                        if (channel.pipeline().get("player_convert_injector") != null) {
                            channel.pipeline().remove("player_convert_injector");
                        }
                        suspend = false;
                        try {
                            super.channelRead(ctx, msg);
                            while (!pendingMessages.isEmpty()) {
                                super.channelRead(ctx, pendingMessages.poll());
                            }
                        } catch (Exception e) {
                            ctx.fireExceptionCaught(e);
                        }
                    });
                }
            };
            PlayerDollAPI.getScheduler().globalTask(t);
            return;
        }
        super.channelRead(ctx, msg);
    }
}
