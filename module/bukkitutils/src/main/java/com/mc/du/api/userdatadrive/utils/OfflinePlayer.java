package com.mc.du.api.userdatadrive.utils;

import org.bukkit.Bukkit;

import java.util.UUID;

public class OfflinePlayer {

    /**
     * 获取离线{@link org.bukkit.entity.Player Player}的名称，获取不到将返回{@code Unknown}。
     */
    public static String getName(UUID uuid) {
        String name = Bukkit.getOfflinePlayer(uuid).getName();
        if (name == null) {
            name = "Unknown";
        }
        return name;
    }

}
