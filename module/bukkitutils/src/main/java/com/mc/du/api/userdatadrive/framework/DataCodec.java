package com.mc.du.api.userdatadrive.framework;
/**
 * 数据转换编解码器接口
 * @param <T> 数据对象的类型 (例如 JsonObject 或 YamlConfiguration)
 */
public interface DataCodec<T> {
    /** 将数据库中读取到的字符串反序列化为对象 */
    T deserialize(byte[] data) throws Exception;

    /** 将对象序列化为字符串以便存入数据库 */
    byte[] serialize(T obj);

    /** 创建一个空的数据对象（当数据库中没有数据时使用） */
    T createEmpty();

    /** 深拷贝一个对象（用于在异步保存时创建快照，防止数据竞争） */
    T deepCopy(T obj);
}
