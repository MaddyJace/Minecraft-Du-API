package mj;

import com.mc.du.api.userstorage.example.local.BasicResourceInfo;
import com.mc.du.api.userstorage.example.local.LocalStorage;
import com.mc.du.api.userstorage.example.local.typeconversion.JsonLocalCodec;
import com.mc.du.api.userstorage.framework.AutoSaveConfig;
import com.mc.du.api.userstorage.framework.UserDataManager;
import com.mc.du.api.userstorage.example.event.bukkit.PlayerPreLoginEvent;
import com.mc.du.api.userstorage.example.event.bukkit.PlayerQuitEvent;
import com.google.gson.JsonObject;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.IOException;
import java.nio.file.Paths;
import java.util.UUID;

public class Main extends JavaPlugin implements Listener {

    private UserDataManager<BasicResourceInfo> userDataManager;
    private PlayerPreLoginEvent preLoginEvent;
    private PlayerQuitEvent quitEvent;

    @Override
    public void onEnable() {
        String address = "127.0.0.1";
        int port = 3306;
        String user = "root";
        String pass = "2004";
        String db = "hsp_db02";
        String table = "players_v5";
        String params = "useUnicode=true&characterEncoding=UTF-8&serverTimezone=GMT%2B8&useSSL=false&allowPublicKeyRetrieval=true";
        System.out.println("正在尝试连接(" + address + ":" + port + ")MyQSL数据库....");
        try {

            // JsonMySqlCodec jsonMySqlCodec = new JsonMySqlCodec(new MySqlConnectExample(address, port, user, pass, db, table, params, false));
            JsonLocalCodec jsonLocalCodec = new JsonLocalCodec(new LocalStorage(Paths.get("E:\\IDEA\\Minecraft Server\\1.12.2\\plugins\\json"), ".json", true), true);
            userDataManager = new UserDataManager<>(jsonLocalCodec, new AutoSaveConfig());

            // MySqlDataSource dataSource = new MySqlDataSource();
            // userDataManager = new UserDataManager<>(new JsonCodec(dataSource), new AutoSaveConfig());
            preLoginEvent = new PlayerPreLoginEvent(userDataManager);
            quitEvent = new PlayerQuitEvent(userDataManager);
            this.getServer().getPluginManager().registerEvents(preLoginEvent, this);
            this.getServer().getPluginManager().registerEvents(quitEvent, this);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }

        this.getServer().getPluginManager().registerEvents(this, this);
    }
    @Override
    public void onDisable() {
        preLoginEvent.close();
        quitEvent.close();
        try {
            userDataManager.close();
        } catch (Exception e) {
            throw new RuntimeException(e.getMessage(), e);
        }
    }

    @EventHandler
    private void joinEvent(PlayerJoinEvent event) {
        UUID uuid = event.getPlayer().getUniqueId();
        userDataManager.getCache(uuid).thenAccept(obj -> {
            JsonObject json = (JsonObject) obj.getResource();
            json.addProperty("测试数据", 114514);
        });
        userDataManager.getCache(uuid).thenAccept(obj -> {
            JsonObject json = (JsonObject) obj.getResource();
            if (json.get("测试数据").getAsLong() == 114514) {
                json.addProperty("测试数据", 114514000);
            }
        });
        userDataManager.getCache(uuid).thenAccept(obj -> {
            JsonObject json = (JsonObject) obj.getResource();
            json.addProperty("测试数据1", 114514);
            json.addProperty("测试数据2", 114514);
            json.addProperty("测试数据3", 114514);
            json.addProperty("测试数据4", 114514);
        });
    }

}
