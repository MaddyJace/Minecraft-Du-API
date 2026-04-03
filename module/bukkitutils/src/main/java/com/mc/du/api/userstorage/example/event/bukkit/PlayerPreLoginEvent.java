package com.mc.du.api.userstorage.example.event.bukkit;

import org.bukkit.event.Listener;

public final class PlayerPreLoginEvent implements Listener {

//    private final UserDataManager<?, ?> userDataManager;
//
//    public PlayerPreLoginEvent(UserDataManager<?, ?> userDataManager) {
//        this.userDataManager = userDataManager;
//    }
//
//    /**
//     *
//     * (异步): {@code Player}连接Server前从{@code MySQL}预缓存用户数据到{@link UserDataManager#getUserCache() userCache}。
//     *
//     */
//    @EventHandler(priority = EventPriority.LOWEST)
//    public void preLoginEvent(AsyncPlayerPreLoginEvent event) {
//        /*
//         * 若其它插件拒绝登录，则不需要加载数据
//         */
//        if (event.getLoginResult() != AsyncPlayerPreLoginEvent.Result.ALLOWED) {
//            return;
//        }
//        UUID uuid = event.getUniqueId();
//        onPlayerPreLogin(uuid);
//        userDataManager.loadCache("aaa")
//    }
}
