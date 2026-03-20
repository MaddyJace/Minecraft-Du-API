package com.mc.du.api.userdatadrive;

public class Main {

//    public static void main(String[] args) {
//        // 1. 准备连接参数
//        String address = "127.0.0.1";
//        int port = 3306;
//        String user = "root";
//        String pass = "2004";
//        String db = "hsp_db02";
//        String table = "players_v1";
//        String params = "useUnicode=true&characterEncoding=UTF-8&serverTimezone=GMT%2B8&useSSL=false&allowPublicKeyRetrieval=true";
//
//        System.out.println("正在尝试连接(" + address + ":" + port + ")MyQSL数据库....");
//        // 2. 使用 try-with-resources 确保测试完后关闭连接池
//        try {
//            MySqlData mySqlData = new MySqlData(address, port, user, pass, db, table, params, true);
//            System.out.println("已成功连接至: " + db + "/" + table);
//
//            UUID playerUuid = UUID.fromString("5ab953de-89e8-4b77-9106-eb6dd9b783a7");
//            if (mySqlData.hasPlayerData(playerUuid)) {
//                System.out.println("玩家数据存在！");
//            } else {
//                System.out.println("玩家数据不存在");
//            }
//
//
//            /*
//            // 3. 模拟一个玩家数据
//            UUID playerUuid = UUID.fromString("5ab953de-89e8-4b77-9106-eb6dd9b783a1"); // UUID.randomUUID();
//            String playerName = "Gemini_Tester";
//            String playerJson = "{}";
//
//
//            // 4. 测试保存数据 (INSERT)
//            System.out.println("正在保存新玩家数据...");
//            mySqlData.setPlayerData(playerUuid, playerName, playerJson);
//            System.out.println("数据保存成功！");
//
//            // 5. 测试读取数据 (SELECT)
//            System.out.println("正在读取玩家数据...");
//            Optional<String> retrievedJson = mySqlData.getPlayerData(playerUuid);
//
//            if (retrievedJson.isPresent()) {
//                System.out.println("读取到的 JSON: " + retrievedJson.get());
//            } else {
//                System.out.println("未找到该玩家数据！");
//            }
//
//
//            // 6. 测试更新数据 (UPSERT 逻辑)
//            String updatedJson = "{\"level\": 11, \"health\": 18.5, \"inventory\": [\"diamond\"]}";
//            System.out.println("正在更新同一个玩家的数据...");
//            mySqlData.setPlayerData(playerUuid, playerName, updatedJson);
//
//            // 再次读取验证
//            mySqlData.getPlayerData(playerUuid).ifPresent(s -> System.out.println("更新后的 JSON: " + s));
//            */
//
//            mySqlData.close();
//        } catch (SQLException e) {
//            System.err.println("数据库操作发生异常：");
//            e.printStackTrace();
//        } catch (Exception e) {
//            System.err.println("发生其他异常：");
//            e.printStackTrace();
//        }
//    }
}
