package me.autobot.playerdoll.netty.handler;

import io.netty.channel.ChannelDuplexHandler;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelPipeline;
import io.netty.util.AttributeKey;
import me.autobot.playerdoll.api.PlayerDollAPI;
import me.autobot.playerdoll.api.resolver.ClientPackets;
import me.autobot.playerdoll.api.resolver.ServerPackets;
import net.minecraft.network.CompressionDecoder;
import net.minecraft.network.CompressionEncoder;

import java.util.UUID;
import java.util.logging.Level;

public class PacketHandler extends ChannelDuplexHandler {

    public static final AttributeKey<Integer> PENDING_COMPRESSION_THRESHOLD =
            AttributeKey.valueOf("playerdoll_pending_compression_threshold");

    private final UUID uuid;

    public PacketHandler(UUID uuid) {
        this.uuid = uuid;
    }

    public static void installCompression(ChannelPipeline pipeline, int threshold) {
        if (threshold < 0) {
            return;
        }
        if (pipeline.get("decompress") == null) {
            pipeline.addAfter("splitter", "decompress", new CompressionDecoder(threshold, false));
        }
        if (pipeline.get("compress") == null) {
            pipeline.addAfter("prepender", "compress", new CompressionEncoder(threshold));
        }
    }

    @Override
    public void channelRead(ChannelHandlerContext ctx, Object msg) throws Exception {
        if (ClientPackets.commonKeepAlive.isInstance(msg)) {
            ctx.channel().writeAndFlush(ServerPackets.createKeepAlivePacket(ClientPackets.getKeepAliveId(msg)));
        } else if (ClientPackets.commonDisconnect.isInstance(msg)) {
            PlayerDollAPI.getLogger().log(Level.INFO, "Doll disconnected (Common): {0}", ClientPackets.getCommonDisconnectReason(msg));
            ctx.close();
        } else if (ClientPackets.loginDisconnect.isInstance(msg)) {
            PlayerDollAPI.getLogger().log(Level.INFO, "Doll disconnected (Login): {0}", ClientPackets.getLoginDisconnectReason(msg));
            ctx.close();
        } else if (ClientPackets.loginCompression.isInstance(msg)) {
            int i = ClientPackets.getCompressionThreshold(msg);
            if (i >= 0) {
                if (ClientPackets.isDeferredCompression) {
                    PlayerDollAPI.getLogger().info("Setup Deferred Compression (26.4+): " + i);
                    ctx.channel().attr(PENDING_COMPRESSION_THRESHOLD).set(i);
                } else {
                    PlayerDollAPI.getLogger().info("Setup Compression: " + i);
                    installCompression(ctx.pipeline(), i);
                }
            }
        } else if (ClientPackets.gameLogin.isInstance(msg)) {
            if (ctx.pipeline().get("play_handler") == null) {
                ctx.pipeline().addLast("play_handler", new GamePlayHandler(uuid));
            }
        } else if (ClientPackets.commonResourcePackPush_1204 != null && ClientPackets.commonResourcePackPush_1204.isInstance(msg)) {
            ctx.writeAndFlush(ServerPackets.createResourcePackResponsePacket(msg));
        } else if (ClientPackets.configSelectKnownPacks != null && ClientPackets.configSelectKnownPacks.isInstance(msg)) {
            ctx.channel().writeAndFlush(ServerPackets.createSelectKnownPacksPacket(ClientPackets.getSelectKnownPacks(msg)));
        } else if (ClientPackets.configCodeOfConduct != null && ClientPackets.configCodeOfConduct.isInstance(msg)) {
            Object acceptPacket = ServerPackets.createAcceptCodeOfConductPacket();
            if (acceptPacket != null) {
                ctx.channel().writeAndFlush(acceptPacket);
            }
        }
        super.channelRead(ctx, msg);
    }

    @Override
    public void exceptionCaught(ChannelHandlerContext ctx, Throwable cause) {
        PlayerDollAPI.getLogger().warning("Doll Client: Exception Caught");
        cause.printStackTrace();
        PlayerDollAPI.getLogger().warning("" + cause.getMessage());
        PlayerDollAPI.getLogger().warning("Client Shutdown");
        ctx.close();
    }
}
