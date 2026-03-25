package com.mc.du.api.userstorage.framework;

import java.util.Optional;
import java.util.UUID;

/**
 * 负责从存储介质中读取原始数据，数据类型的转换由接口的实现者处理！
 *
 * @param <T>
 */
public interface DataSource<T> {
    /** {@code 方法} 从存储介质中读取原始字符串 */
    Optional<T> loadRawData(UUID uuid) throws Exception;

    /** {@code 方法} 原始数据() 将原始字符串保存到存储介质 */
    void saveRawData(UUID uuid, T rawData) throws Exception;

    /** {@code 方法} 删除数据 (可选) */
    void deleteData(UUID uuid, T rawData) throws Exception;

    /**
     * {@code 方法} 深拷贝对象
     */
    T deepCopy(T obj);

    /**
     * {@code 方法} 创建空对象。
     * <p>注意: 请勿依赖此方法获取空{@link T}对象，应当在{@link DataSource#loadRawData(UUID)}阶段时若对象不存在就创建空{@link T}对象，
     * 如果在{@link DataSource#loadRawData(UUID)}阶段获取到的是{@code null}对象那么{@link UserDataManager}就会调用此方法来帮你
     * 初始化新用户数据，但是某些实现(如: {@link com.mc.du.api.userstorage.example.local.typeconversion.JsonLocalCodec JsonLocalCodec})比较复杂无法处理该问题。
     */
    T createEmpty();

    /**
     * {@code 方法} 关闭资源
     */
    void close() throws Exception;

}
