package me.autobot.playerdoll.netty.handler;

import io.netty.channel.Channel;
import io.netty.channel.ChannelDuplexHandler;
import io.netty.channel.ChannelHandlerContext;
import me.autobot.playerdoll.api.resolver.ClientPackets;
import me.autobot.playerdoll.api.resolver.ServerPackets;

import java.util.UUID;
import java.util.concurrent.TimeUnit;

public class GamePlayHandler extends ChannelDuplexHandler {

    private final UUID uuid;
    private int lastAcceptedId = -1;

    public GamePlayHandler(UUID uuid) {
        this.uuid = uuid;
    }

    @Override
    public void channelRead(ChannelHandlerContext ctx, Object msg) throws Exception {
        Channel channel = ctx.channel();
        if (ClientPackets.gamePlayerPosition.isInstance(msg)) {
            int id = ClientPackets.getPlayerPositionPacketId(msg);
            if (lastAcceptedId != id) {
                lastAcceptedId = id;
                ctx.executor().schedule(() -> {
                    if (channel.isActive()) {
                        channel.writeAndFlush(ServerPackets.createAcceptTeleportPacket(id));
                    }
                }, 50L, TimeUnit.MILLISECONDS);
            }
        } else if (ClientPackets.gameDeathScreen.isInstance(msg)) {
            ctx.executor().schedule(() -> {
                if (channel.isActive()) {
                    channel.writeAndFlush(ServerPackets.createPerformRespawnPacket());
                }
            }, 100L, TimeUnit.MILLISECONDS);
            ctx.executor().schedule(() -> {
                if (channel.isOpen()) {
                    channel.close();
                }
            }, 250L, TimeUnit.MILLISECONDS);
        } else if (ClientPackets.gameEvent.isInstance(msg) && ClientPackets.isWinGameEvent(msg)) {
            ctx.executor().schedule(() -> {
                if (channel.isActive()) {
                    channel.writeAndFlush(ServerPackets.createPerformRespawnPacket());
                }
            }, 100L, TimeUnit.MILLISECONDS);
        }
        super.channelRead(ctx, msg);
    }
}
