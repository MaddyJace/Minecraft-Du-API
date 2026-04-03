package com.mc.du.api.userstorage.example.event.bukkit;

import org.bukkit.event.Listener;

public final class PlayerQuitEvent implements Listener {

//    private final UserDataManager<?, ?> userDataManager;
//
//    public PlayerQuitEvent(UserDataManager<?, ?> userDataManager) {
//        this.userDataManager = userDataManager;
//    }
//
//    /**
//     *
//     * (异步): {@code Player}退出Server时保存缓存到{@code MySQL}并从{@link UserDataManager#getUserCache() userCache}移除本地缓存。
//     *
//     */
//    @EventHandler(priority = EventPriority.MONITOR)
//    public void quitEvent(org.bukkit.event.player.PlayerQuitEvent event) {
//        UUID uuid = event.getPlayer().getUniqueId();
//        onPlayerLeave(uuid);
//    }
//
//    @Override
//    public void onPlayerLeave(UUID uuid) {
//        userDataManager.saveCache(uuid,false);
//    }
//
//    @Override
//    public void close() {
//        HandlerList.unregisterAll(this);
//    }

}
