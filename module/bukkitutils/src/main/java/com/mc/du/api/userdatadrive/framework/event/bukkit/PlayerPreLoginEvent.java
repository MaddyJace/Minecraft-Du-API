package com.mc.du.api.userdatadrive.framework.event.bukkit;

import com.mc.du.api.userdatadrive.framework.UserDataManager;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerPreLoginEvent;

import java.util.UUID;

public final class PlayerPreLoginEvent implements Listener, AutoCloseable, com.mc.du.api.userdatadrive.framework.event.PlayerPreLoginEvent {

    private final UserDataManager<?> userDataManager;

    public PlayerPreLoginEvent(UserDataManager<?> userDataManager) {
        this.userDataManager = userDataManager;
    }

    /**
     *
     * (异步): {@code Player}连接Server前从{@code MySQL}预缓存用户数据到{@link UserDataManager#getUserCache() userCache}。
     *
     */
    @EventHandler(priority = EventPriority.LOWEST)
    public void preLoginEvent(AsyncPlayerPreLoginEvent event) {
        /*
         * 若其它插件拒绝登录，则不需要加载数据
         */
        if (event.getLoginResult() != AsyncPlayerPreLoginEvent.Result.ALLOWED) {
            return;
        }
        UUID uuid = event.getUniqueId();
        onPlayerPreLogin(uuid);
    }

    @Override
    public void onPlayerPreLogin(UUID uuid) {
        userDataManager.getCacheOrLoad(uuid).join();
    }

    @Override
    public void close() {
        HandlerList.unregisterAll(this);
    }
}
