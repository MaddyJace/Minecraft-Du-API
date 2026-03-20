package com.mc.du.api.userdatadrive.framework.event;

import java.util.UUID;

public interface PlayerLeaveEvent {

    /**
     * 如果需要根据Minecraft平台注册玩家退出时(如果有)监听器逻辑并调用该方法！
     */
    void onPlayerLeave(UUID uuid);

    /**
     * 用于对象生命周期结束时调用的方法
     */
    void close() throws Exception;

}
