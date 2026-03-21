package com.mc.du.api.userstorage.example.mysql.typeconversion;

import com.mc.du.api.userstorage.framework.DataSource;
import org.yaml.snakeyaml.Yaml;

import java.util.Optional;
import java.util.UUID;

public class MySqlYamlCodec implements DataSource<Yaml> {
    @Override
    public Optional<Yaml> loadRawData(UUID uuid) throws Exception {
        return Optional.empty();
    }

    @Override
    public void saveRawData(UUID uuid, Yaml rawData) throws Exception {
        Yaml yaml = new Yaml();
        yaml.
    }

    @Override
    public void deleteData(UUID uuid) throws Exception {

    }

    @Override
    public Yaml deepCopy(Yaml obj) {
        return null;
    }

    @Override
    public Yaml createEmpty() {
        return null;
    }

    @Override
    public void close() throws Exception {

    }
}
