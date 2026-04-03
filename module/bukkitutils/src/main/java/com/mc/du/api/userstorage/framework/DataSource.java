package com.mc.du.api.userstorage.framework;

import java.util.Optional;

/**
 * 负责从存储介质中读取原始数据，数据类型的转换由接口的实现者处理！
 *
 * @param <V>
 */
public interface DataSource<K, V> {

    /** {@code 方法} 从存储介质中读取原始字符串 */
    Optional<V> loadRawData(K key) throws Exception;

    /** {@code 方法} 原始数据() 将原始字符串保存到存储介质 */
    void saveRawData(K key, V value) throws Exception;

    /** {@code 方法} 删除数据 (可选) */
    void deleteRawData(K key, V value) throws Exception;

    /**
     * {@code 方法} 深拷贝对象
     */
    V deepCopy(V value);

    /**
     * {@code 方法} 创建空对象。
     * <p>注意: 请勿依赖此方法获取空{@link V}对象，应当在{@link DataSource#loadRawData(K kye)}阶段时若对象不存在就创建空{@link V}对象，
     * 如果在{@link DataSource#loadRawData(K kye)}阶段获取到的是{@code null}对象那么{@link DataManager}就会调用此方法来帮你
     * 初始化新用户数据，但是某些实现(如: {@link com.mc.du.api.userstorage.example.local.typeconversion.JsonLocalCodec JsonLocalCodec})比较复杂无法处理该问题。
     */
    V createEmpty();

    /**
     * {@code 方法} 关闭资源
     */
    void close() throws Exception;

}
