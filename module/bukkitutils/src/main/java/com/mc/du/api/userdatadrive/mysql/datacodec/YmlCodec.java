package com.mc.du.api.userdatadrive.mysql.datacodec;

import com.mc.du.api.userdatadrive.framework.DataCodec;
import com.mc.du.api.userdatadrive.utils.YmlUtils;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;

public final class YmlCodec implements DataCodec<YamlConfiguration> {

    @Override
    public YamlConfiguration deserialize(byte[] data) throws InvalidConfigurationException {
        return YmlUtils.checkJson(new String(data));
    }

    @Override
    public byte[] serialize(YamlConfiguration yml) {
        return yml.saveToString().getBytes();
    }

    @Override
    public YamlConfiguration createEmpty() {
        return new YamlConfiguration();
    }

    @Override
    public YamlConfiguration deepCopy(YamlConfiguration yml) {
        YamlConfiguration result = new YamlConfiguration();
        try {
            result.loadFromString(new String(serialize(yml)));
            return result;
        } catch (InvalidConfigurationException e) {
            throw new RuntimeException(String.format("Unable to deep copy %s data (reason: %s)",
                    yml.getName(),
                    e.getMessage()),
                    e);
        }
    }

    public static ConfigurationSection getConfigurationSection(YamlConfiguration yml) {
        return yml.getConfigurationSection(yml.getName());
    }

}
