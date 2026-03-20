package com.mc.du.api.userdatadrive.framework.event.bukkit;

import com.mc.du.api.userdatadrive.framework.event.PlayerLeaveEvent;
import com.mc.du.api.userdatadrive.framework.UserDataManager;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;

import java.util.UUID;

public final class PlayerQuitEvent implements Listener, AutoCloseable, PlayerLeaveEvent {

    private final UserDataManager<?> userDataManager;

    public PlayerQuitEvent(UserDataManager<?> userDataManager) {
        this.userDataManager = userDataManager;
    }

    /**
     *
     * (异步): {@code Player}退出Server时保存缓存到{@code MySQL}并从{@link UserDataManager#getUserCache() userCache}移除本地缓存。
     *
     */
    @EventHandler(priority = EventPriority.MONITOR)
    public void quitEvent(org.bukkit.event.player.PlayerQuitEvent event) {
        UUID uuid = event.getPlayer().getUniqueId();
        onPlayerLeave(uuid);
    }

    @Override
    public void onPlayerLeave(UUID uuid) {
        userDataManager.saveCache(uuid,false);
    }

    @Override
    public void close() {
        HandlerList.unregisterAll(this);
    }

}
