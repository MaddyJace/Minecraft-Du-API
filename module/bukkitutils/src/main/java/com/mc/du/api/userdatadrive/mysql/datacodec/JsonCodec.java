package com.mc.du.api.userdatadrive.mysql.datacodec;

import com.google.gson.JsonParser;
import com.google.gson.JsonSyntaxException;
import com.mc.du.api.userdatadrive.framework.DataCodec;
import com.mc.du.api.userdatadrive.utils.JsonUtils;
import com.google.gson.JsonObject;

public final class JsonCodec implements DataCodec<JsonObject> {

    @Override
    public JsonObject deserialize(byte[] data) throws JsonSyntaxException {
        return JsonUtils.checkJson(new String(data));
    }

    @Override
    public byte[] serialize(JsonObject json) {
        return json.toString().getBytes();
    }

    @Override
    public JsonObject createEmpty() {
        return new JsonObject();
    }

    @Override
    public JsonObject deepCopy(JsonObject json) {
        if (json == null) return null;
        return new JsonParser().parse(json.toString()).getAsJsonObject();
    }

}
