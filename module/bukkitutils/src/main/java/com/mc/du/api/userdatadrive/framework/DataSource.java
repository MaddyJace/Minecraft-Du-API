package com.mc.du.api.userdatadrive.framework;

import java.util.Optional;
import java.util.UUID;

public interface DataSource {
    /** {@code 方法} 从存储介质中读取原始字符串 */
    Optional<String> loadRawData(UUID uuid) throws Exception;

    /** {@code 方法} 将原始字符串保存到存储介质 */
    void saveRawData(UUID uuid, String rawData) throws Exception;

    /** {@code 方法} 删除数据 (可选) */
    void deleteData(UUID uuid) throws Exception;

    void close();

}
