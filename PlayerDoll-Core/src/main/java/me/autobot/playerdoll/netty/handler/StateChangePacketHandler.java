package me.autobot.playerdoll.netty.handler;

import io.netty.channel.Channel;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.SimpleChannelInboundHandler;
import me.autobot.playerdoll.api.PlayerDollAPI;
import me.autobot.playerdoll.api.resolver.ClientPackets;
import me.autobot.playerdoll.api.resolver.ServerPackets;
import me.autobot.playerdoll.netty.decoder.configuration.Post1_20_R4_ConfigurationDecoder;
import me.autobot.playerdoll.netty.decoder.play.Post1_20_R4_PlayDecoder;
import me.autobot.playerdoll.netty.encoder.configuration.Post1_20_R4_ConfigurationEncoder;
import me.autobot.playerdoll.netty.encoder.play.Post1_20_R4_PlayEncoder;
import net.minecraft.network.protocol.Packet;

public class StateChangePacketHandler extends SimpleChannelInboundHandler<Packet<?>> {

    private Channel channel;

    @Override
    public void channelRegistered(ChannelHandlerContext ctx) throws Exception {
        this.channel = ctx.channel();
        super.channelRegistered(ctx);
    }

    @Override
    protected void channelRead0(ChannelHandlerContext ctx, Packet<?> packet) {
        if (ctx.channel().isOpen()) {
            if (ClientPackets.loginGameProfile.isInstance(packet)) {
                PlayerDollAPI.getLogger().info("Login Ack packet received, switch state to Configuration");
                post_1_20_4_loginAck();
            } else if (ClientPackets.configFinishConfig.isInstance(packet)) {
                PlayerDollAPI.getLogger().info("Config Ack packet received, switch state to Game");
                post_1_20_4_finishConfig();
            }
        }
    }

    private void post_1_20_4_loginAck() {
        channel.pipeline().replace("decoder", "decoder", new Post1_20_R4_ConfigurationDecoder());
        channel.writeAndFlush(ServerPackets.createLoginAckPacket());
        channel.pipeline().replace("encoder", "encoder", new Post1_20_R4_ConfigurationEncoder());
        // Minecraft 26.4+ enables compression after LoginAcknowledgedPacket is flushed
        Integer pendingThreshold = channel.attr(PacketHandler.PENDING_COMPRESSION_THRESHOLD).getAndSet(null);
        if (pendingThreshold != null && pendingThreshold >= 0) {
            PacketHandler.installCompression(channel.pipeline(), pendingThreshold);
        }
    }

    private void post_1_20_4_finishConfig() {
        channel.pipeline().replace("decoder", "decoder", new Post1_20_R4_PlayDecoder());
        channel.writeAndFlush(ServerPackets.createFinishConfigPacket());
        channel.pipeline().replace("encoder", "encoder", new Post1_20_R4_PlayEncoder());
        channel.pipeline().remove(this);
    }
}
