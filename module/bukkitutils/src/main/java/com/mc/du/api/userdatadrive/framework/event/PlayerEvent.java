package com.mc.du.api.userdatadrive.framework.event;

import java.util.UUID;

public interface PlayerEvent {

    /**
     * 如果需要根据Minecraft平台玩家注册连接时(如果有)监听器逻辑并调用该方法！
     * <p>其它平台没有PreLogin监听器的话就在PlayerJoin监听器调用方法。
     */
    void onPlayerPreLogin(UUID uuid);

    /**
     * 如果需要根据Minecraft平台注册玩家退出时(如果有)监听器逻辑并调用该方法！
     */
    void onPlayerLeave(UUID uuid);

    /**
     * 用于对象生命周期结束时调用的方法
     */
    void close() throws Exception;

}
