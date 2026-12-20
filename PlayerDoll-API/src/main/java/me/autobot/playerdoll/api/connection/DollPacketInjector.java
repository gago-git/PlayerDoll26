package me.autobot.playerdoll.api.connection;

import io.netty.channel.Channel;
import io.netty.channel.ChannelDuplexHandler;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelPipeline;
import io.netty.channel.ChannelPromise;
import io.netty.util.ReferenceCountUtil;
import me.autobot.playerdoll.api.PlayerDollAPI;
import me.autobot.playerdoll.api.resolver.ClientPackets;

public class DollPacketInjector extends ChannelDuplexHandler {
    public boolean allowPacketSend = true;

    public DollPacketInjector(Channel connectionChannel) {
        ChannelPipeline pipeline = connectionChannel.pipeline();
        if (pipeline.get("doll_packet_injector") != null) {
            return;
        }
        connectionChannel.pipeline().addBefore("packet_handler", "doll_packet_injector", this);
    }

    @Override
    public void write(ChannelHandlerContext ctx, Object msg, ChannelPromise promise) throws Exception {
        if (allowPacketSend && ClientPackets.gameLogin.isInstance(msg)) {
            allowPacketSend = false;
            super.write(ctx, msg, promise);
            PlayerDollAPI.getLogger().info("Doll Joined Successfully, Suspend Server-side Packet Sending.");
            return;
        } else if (!allowPacketSend) {
            if (msg != null && ClientPackets.packetSet.contains(msg.getClass())) {
                super.write(ctx, msg, promise);
            } else {
                ReferenceCountUtil.release(msg);
                if (!promise.isVoid()) {
                    promise.trySuccess();
                }
            }
            return;
        }
        super.write(ctx, msg, promise);
    }
}
