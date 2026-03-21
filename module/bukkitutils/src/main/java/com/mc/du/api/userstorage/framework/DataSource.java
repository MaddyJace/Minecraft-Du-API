package com.mc.du.api.userstorage.framework;

import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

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
    void deleteData(UUID uuid) throws Exception;

    /** {@code 方法} 深拷贝对象 */
    T deepCopy(T obj);

    /** {@code 方法} 创建空对象 */
    T createEmpty();

    void close() throws Exception;

}
