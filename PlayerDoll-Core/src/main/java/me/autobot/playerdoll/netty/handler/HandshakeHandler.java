package me.autobot.playerdoll.netty.handler;

import com.mojang.authlib.GameProfile;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import io.netty.channel.ChannelDuplexHandler;
import io.netty.channel.ChannelHandler;
import io.netty.channel.ChannelHandlerContext;
import me.autobot.playerdoll.api.PlayerDollAPI;
import me.autobot.playerdoll.api.ReflectionUtil;
import me.autobot.playerdoll.api.connection.Connection;
import me.autobot.playerdoll.api.connection.ConnectionFetcher;
import me.autobot.playerdoll.api.connection.PacketVarIntHelper;
import me.autobot.playerdoll.connection.DollConnection;
import me.autobot.playerdoll.netty.decoder.login.Post1_20_R4_LoginDecoder;
import me.autobot.playerdoll.netty.decoder.login.Pre1_20_R4_LoginDecoder;
import me.autobot.playerdoll.netty.encoder.login.Post1_20_R4_LoginEncoder;
import me.autobot.playerdoll.netty.encoder.login.Pre1_20_R4_LoginEncoder;
import me.autobot.playerdoll.netty.protocol.Pre1_20_R4_Protocols;
import org.bukkit.entity.Player;

import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;

public class HandshakeHandler extends ChannelDuplexHandler {
    private static final int MAX_ATTEMPTS = 15;
    private final GameProfile profile;
    private final InetSocketAddress address;
    private final Player caller;

    public HandshakeHandler(InetSocketAddress address, GameProfile profile, Player caller) {
        this.profile = profile;
        this.address = address;
        this.caller = caller;
    }

    @Override
    public void channelActive(ChannelHandlerContext ctx) throws Exception {
        DollConnection.DOLL_CONNECTIONS.put(ReflectionUtil.getGameProfileId(profile), ctx.channel());
        PlayerDollAPI.getLogger().log(Level.INFO, "Doll client {0} started", ReflectionUtil.getGameProfileName(profile));

        Connection connection = PlayerDollAPI.getConnection();

        String hostString = address.getHostString();
        byte[] hostBytes = hostString.getBytes(StandardCharsets.UTF_8);

        ByteBuf byteBuf = Unpooled.buffer();
        byteBuf.writeByte(0x00); // packet id for handshake
        PacketVarIntHelper.writeVarInt(byteBuf, connection.protocolNumber());
        PacketVarIntHelper.writeVarInt(byteBuf, hostBytes.length);
        byteBuf.writeBytes(hostBytes);
        byteBuf.writeShort(address.getPort());
        PacketVarIntHelper.writeVarInt(byteBuf, 2);

        ctx.channel().writeAndFlush(byteBuf);

        attemptAttachLoginListener(ctx, connection, 0);
        super.channelActive(ctx);
    }

    private void attemptAttachLoginListener(ChannelHandlerContext ctx, Connection connection, int attempt) {
        if (!ctx.channel().isActive()) {
            return;
        }
        if (ConnectionFetcher.startCursedConnection(ctx.channel().localAddress(), profile, caller)) {
            sendLoginHello(ctx, connection);
            return;
        }
        if (attempt >= MAX_ATTEMPTS) {
            PlayerDollAPI.getLogger().info(String.format("Client %s wait too Long", ReflectionUtil.getGameProfileName(profile)));
            ctx.close();
            return;
        }
        PlayerDollAPI.getLogger().info(String.format("%s Wait for Login Listener", ReflectionUtil.getGameProfileName(profile)));
        ctx.executor().schedule(() -> attemptAttachLoginListener(ctx, connection, attempt + 1), 150L, TimeUnit.MILLISECONDS);
    }

    private void sendLoginHello(ChannelHandlerContext ctx, Connection connection) {
        if (!ctx.channel().isActive()) {
            return;
        }
        byte[] nameBytes = ReflectionUtil.getGameProfileName(profile).getBytes(StandardCharsets.UTF_8);
        ByteBuf loginHelloBuf = Unpooled.buffer();
        loginHelloBuf.writeByte(0x00); // packet id for login start
        PacketVarIntHelper.writeVarInt(loginHelloBuf, nameBytes.length);
        loginHelloBuf.writeBytes(nameBytes);
        loginHelloBuf.writeLong(ReflectionUtil.getGameProfileId(profile).getMostSignificantBits());
        loginHelloBuf.writeLong(ReflectionUtil.getGameProfileId(profile).getLeastSignificantBits());

        ctx.channel().writeAndFlush(loginHelloBuf);

        if (connection.pre_1204()) {
            ctx.pipeline().replace("encoder", "encoder", new Pre1_20_R4_LoginEncoder());
            ctx.pipeline().replace("decoder", "decoder", new Pre1_20_R4_LoginDecoder());
            ctx.channel().attr(Pre1_20_R4_Protocols.ATTRIBUTE_CLIENTBOUND_PROTOCOL).set(Pre1_20_R4_Protocols.CLIENT_LOGIN_PROTOCOL);
            ctx.channel().attr(Pre1_20_R4_Protocols.ATTRIBUTE_SERVERBOUND_PROTOCOL).set(Pre1_20_R4_Protocols.SERVER_LOGIN_PROTOCOL);
        } else {
            ChannelHandler handler = ctx.pipeline().get("inbound_config");
            if (handler != null) {
                ctx.pipeline().replace("encoder", "encoder", new Post1_20_R4_LoginEncoder());
                ctx.pipeline().replace(handler, "decoder", new Post1_20_R4_LoginDecoder());
            }
        }
    }

    @Override
    public void channelInactive(ChannelHandlerContext ctx) throws Exception {
        DollConnection.DOLL_CONNECTIONS.remove(ReflectionUtil.getGameProfileId(profile));
        PlayerDollAPI.getLogger().log(Level.INFO, "Doll client {0} ended", ReflectionUtil.getGameProfileName(profile));
        super.channelInactive(ctx);
    }
}
