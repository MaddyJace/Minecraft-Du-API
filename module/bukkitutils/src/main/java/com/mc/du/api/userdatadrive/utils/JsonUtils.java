package com.mc.du.api.userdatadrive.utils;


import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonSyntaxException;

public class JsonUtils {

    /**
     * 检查{@code Json}的语法，并转为{@link JsonObject}对象，
     * {@code Json}语法错误将抛出异常，由调用者处理异常行为！
     *
     * @param json 纯Json文本
     * @return {@link JsonObject}
     */
    public static JsonObject checkJson(String json) {
        if (json == null || json.isEmpty() || json.equalsIgnoreCase("null")) {
            // 给予一个空的 JSON 对象防止空指针
            return new JsonObject();
        }
        try {
            JsonParser parser = new JsonParser();
            return parser.parse(json).getAsJsonObject();
        } catch (JsonSyntaxException e) {
            throw new JsonSyntaxException(e);
        }
    }



}
