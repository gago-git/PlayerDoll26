package me.autobot.addonDoll.player;

import com.mojang.authlib.GameProfile;
import me.autobot.addonDoll.action.PackPlayerImpl;
import me.autobot.playerdoll.api.PlayerDollAPI;
import me.autobot.playerdoll.api.ReflectionUtil;
import me.autobot.playerdoll.api.action.pack.ActionPack;
import me.autobot.playerdoll.api.doll.BaseEntity;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ParticleStatus;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.entity.player.ChatVisiblity;
import org.bukkit.entity.Player;
import java.util.logging.Level;

public abstract class ExtServerPlayer extends ServerPlayer implements BaseEntity {

    public static final ClientInformation DEFAULT_DOLL_CLIENT_INFO = new ClientInformation(
            "en_us",
            2,
            ChatVisiblity.FULL,
            true,
            0x7F,
            net.minecraft.world.entity.player.Player.DEFAULT_MAIN_HAND,
            false,
            false,
            ParticleStatus.ALL
    );

    public static CommonListenerCookie createDollCookie(GameProfile profile) {
        CommonListenerCookie base = CommonListenerCookie.createInitial(profile, false);
        try {
            var components = CommonListenerCookie.class.getRecordComponents();
            Class<?>[] types = new Class<?>[components.length];
            Object[] args = new Object[components.length];
            for (int i = 0; i < components.length; i++) {
                types[i] = components[i].getType();
                args[i] = (types[i] == ClientInformation.class)
                        ? DEFAULT_DOLL_CLIENT_INFO
                        : components[i].getAccessor().invoke(base);
            }
            var ctor = CommonListenerCookie.class.getDeclaredConstructor(types);
            ctor.setAccessible(true);
            return ctor.newInstance(args);
        } catch (Throwable ignored) {
            return base;
        }
    }

    protected final ActionPack actionPack = new ActionPack(this, new PackPlayerImpl(this));
    private boolean loggedTickNpe = false;

    public ExtServerPlayer(MinecraftServer server, ServerLevel level, GameProfile profile, ServerPlayer serverPlayer) {
        super(server, level, profile, DEFAULT_DOLL_CLIENT_INFO);
    }

    @Override
    public boolean isDoll() {
        return false;
    }
    @Override
    public boolean isPlayer() {
        return false;
    }
    @Override
    public Player getBukkitPlayer() {
        return ReflectionUtil.NMSToBukkitPlayer(this);
    }

    @Override
    public ActionPack getActionPack() {
        return actionPack;
    }
    @Override
    public void updateActionPack() {
        actionPack.onUpdate();
    }


    @Override
    public void tick() {
        try {
            beforeTick();
            super.tick();
            afterTick();
        } catch (NullPointerException e) {
            if (!loggedTickNpe) {
                loggedTickNpe = true;
                PlayerDollAPI.getLogger().log(Level.WARNING, "NullPointerException during ExtServerPlayer tick", e);
            }
        }
    }

    abstract void beforeTick();
    abstract void afterTick();
}
