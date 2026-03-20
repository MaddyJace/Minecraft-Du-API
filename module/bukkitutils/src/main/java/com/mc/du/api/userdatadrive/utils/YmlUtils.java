package com.mc.du.api.userdatadrive.utils;

import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;

public class YmlUtils {

    /**
     * 检查{@code Yml}的语法，并转为{@link YamlConfiguration}对象，
     * {@code Yml}语法错误将抛出异常，由调用者处理异常行为！
     *
     * @param yml 纯Yml文本
     * @return {@link YamlConfiguration}
     */
    public static YamlConfiguration checkJson(String yml) throws InvalidConfigurationException {
        if (yml == null || yml.isEmpty()) {
            return new YamlConfiguration();
        }
        try {
            YamlConfiguration parser = new YamlConfiguration();
            parser.loadFromString(yml);
            return parser;
        } catch (InvalidConfigurationException e) {
            throw new InvalidConfigurationException(e);
        }
    }

}
