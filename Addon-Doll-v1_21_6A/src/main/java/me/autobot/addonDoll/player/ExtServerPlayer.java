package me.autobot.addonDoll.player;

import com.mojang.authlib.GameProfile;
import me.autobot.addonDoll.action.PackPlayerImpl;
import me.autobot.playerdoll.api.PlayerDollAPI;
import me.autobot.playerdoll.api.ReflectionUtil;
import me.autobot.playerdoll.api.action.pack.ActionPack;
import me.autobot.playerdoll.api.doll.BaseEntity;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import org.bukkit.entity.Player;
import java.util.logging.Level;

public abstract class ExtServerPlayer extends ServerPlayer implements BaseEntity {

    public static final ClientInformation DEFAULT_DOLL_CLIENT_INFO = createFullSkinClientInfo();

    private static ClientInformation createFullSkinClientInfo() {
        ClientInformation base = ClientInformation.createDefault();
        try {
            var components = ClientInformation.class.getRecordComponents();
            Class<?>[] types = new Class<?>[components.length];
            Object[] args = new Object[components.length];
            int intIndex = 0;
            for (int i = 0; i < components.length; i++) {
                types[i] = components[i].getType();
                Object val = components[i].getAccessor().invoke(base);
                if (types[i] == int.class) {
                    if (intIndex == 1) {
                        val = 0x7F;
                    }
                    intIndex++;
                }
                args[i] = val;
            }
            var ctor = ClientInformation.class.getDeclaredConstructor(types);
            ctor.setAccessible(true);
            return ctor.newInstance(args);
        } catch (Throwable ignored) {
            return base;
        }
    }

    public static net.minecraft.server.network.CommonListenerCookie createDollCookie(GameProfile profile) {
        net.minecraft.server.network.CommonListenerCookie base = net.minecraft.server.network.CommonListenerCookie.createInitial(profile, false);
        try {
            var components = net.minecraft.server.network.CommonListenerCookie.class.getRecordComponents();
            Class<?>[] types = new Class<?>[components.length];
            Object[] args = new Object[components.length];
            for (int i = 0; i < components.length; i++) {
                types[i] = components[i].getType();
                args[i] = (types[i] == ClientInformation.class)
                        ? DEFAULT_DOLL_CLIENT_INFO
                        : components[i].getAccessor().invoke(base);
            }
            var ctor = net.minecraft.server.network.CommonListenerCookie.class.getDeclaredConstructor(types);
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
