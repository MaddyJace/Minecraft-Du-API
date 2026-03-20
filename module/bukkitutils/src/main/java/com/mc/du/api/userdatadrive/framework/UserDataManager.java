package com.mc.du.api.userdatadrive.framework;

import com.mc.du.api.userdatadrive.framework.event.PlayerEvent;
import com.mc.du.api.userdatadrive.framework.event.PlayerLeaveEvent;
import com.mc.du.api.userdatadrive.framework.event.PlayerPreLoginEvent;
import com.google.common.util.concurrent.ThreadFactoryBuilder;
import com.mc.du.api.userdatadrive.mysql.MySqlDataSource;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.*;
import java.util.concurrent.locks.ReentrantReadWriteLock;

/**
 * 核心框架
 * <p>此类负责 数据加载, 数据缓存, 自动保存 功能，不负责玩家进入和退出的数据管理，
 * 你可以根据Minecraft所属平台实现{@link PlayerEvent}或者{@link PlayerPreLoginEvent}和{@link PlayerLeaveEvent}接口来达到数据管理的需求。
 * @see PlayerEvent
 * @see PlayerPreLoginEvent
 * @see PlayerLeaveEvent
 * @see DataCodec
 * @see DataSource
 * @see MySqlDataSource
 *
 */
public final class UserDataManager<T> implements AutoCloseable {

    /** {@code 数据来源} */
    private final DataSource dataSource;
    /** {@code 数据缓存} */
    private final Map<UUID, CompletableFuture<T>> userCache = new ConcurrentHashMap<>();
    /** {@code 解码工具} */
    public final DataCodec<T> dataCodec;
    /** {@code 自动保存} */
    private AutoSave autoSave;
    boolean autoSaveWaitOnClose;
    /** {@code 独立相关} */
    private final ExecutorService ioExecutor;
    public boolean waitOnClose;
    public long terminationTimeoutSeconds;
    private final ReentrantReadWriteLock lock = new ReentrantReadWriteLock();

    /**
     * 默认构造器参数(用于简单场景)
     */
    public UserDataManager(DataSource dataSource,
                           DataCodec<T> dataCodec,
                           AutoSaveConfig config
    ) {
        this.dataSource = dataSource;
        this.dataCodec = dataCodec;
        this.ioExecutor = new ThreadPoolExecutor(
                1,
                4,
                60L,
                TimeUnit.SECONDS,
                new LinkedBlockingQueue<>(),
                new ThreadFactoryBuilder().setNameFormat("UserDataManager-IO-%d").build()
        );
        this.waitOnClose = config.waitOnClose;
        this.terminationTimeoutSeconds = config.terminationTimeoutSeconds;
        if (config.autoSave) {
            this.autoSave = new AutoSave(this, config.saveIntervalMillis);
        }
    }

    /**
     * 自定义参数构造器
     */
    public UserDataManager(DataSource dataSource,
                           DataCodec<T> dataCodec,
                           ThreadPoolExecutor ioExecutor,
                           AutoSaveConfig config,
                           boolean waitOnClose,
                           long terminationTimeoutSeconds
    ) {
        this.dataSource = dataSource;
        this.dataCodec = dataCodec;
        this.ioExecutor = ioExecutor;
        this.waitOnClose = waitOnClose;
        this.terminationTimeoutSeconds = terminationTimeoutSeconds;
        if (config.autoSave) {
            this.autoSave = new AutoSave(this, config.saveIntervalMillis);
        }
    }

    /** 关闭所有资源连接 */
    @Override
    public void close() {
        if (autoSave != null) autoSave.close();
        saveAllCache(true);
        if (waitOnClose) {
            ioExecutor.shutdownNow();
        } else {
            ioExecutor.shutdown();
            try {
                if (!ioExecutor.awaitTermination(terminationTimeoutSeconds, TimeUnit.SECONDS)) {
                    throw new RuntimeException("Executor did not terminate in time, some data might not be saved.");
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
        dataSource.close();
        userCache.clear();
    }

    /** 关闭内部自动保存任务 */
    public void closeAutoSave() {
        if (autoSave != null) autoSave.close();
    }

    /**
     *
     * 获取用户缓存对象
     *
     */
    public Map<UUID, CompletableFuture<T>> getUserCache() {
        return userCache;
    }

    /**
     * 获取指定{@link UUID}的{@link CompletableFuture<T>数据对象}。
     * <p>获取到的是{@link UserDataManager#getUserCache() 缓存}，
     * 玩家不在线会从{@link DataSource 数据源}获取并且{@link DataSource 数据源}没有该{@link UUID}的数据将抛出异常。
     * <p>同步使用示例(阻塞主线程):
     * <p>1. 通过加载方式获取{@link CompletableFuture<T>数据对象}优先从{@link UserDataManager#getUserCache() 缓存}
     * 获取在从{@link DataSource 数据源}获取，线程阻塞取决于{@link DataSource 数据源}。
     * <blockquote><pre>
     *     JsonObject data = defaultUserStorage.getOrLoad(uuid).join();
     * </pre></blockquote><p>
     * <p>2. 通过{@link UserDataManager#getUserCache() 缓存}方式获取{@link CompletableFuture<T>数据对象}，
     * 需要玩家在线否则会抛出运行异常。
     * <blockquote><pre>
     *     JsonObject json = defaultUserStorage.getOrLoad(uuid).getNow(null);
     * </pre></blockquote><p>
     * <p>异步使用示例:
     * <p> 可能存在数据竞争，使用{@link CompletableFuture#thenApply}或
     * {@link UserDataManager#getCache(UUID uuid)}解决该问题！
     * <blockquote><pre>
     *     defaultUserStorage.getOrLoad(uuid).thenAccept(json -> {
     *          if (json != null) {
     *              json.addProperty("data", 123456);
     *          }
     *     }).exceptionally(ex -> null);
     *
     *     defaultUserStorage.getOrLoad(uuid).thenApply(json -> {
     *          if (json != null) {
     *              json.addProperty("data", 123456);
     *          }
     *     });
     * </pre></blockquote><p>
     */
    public CompletableFuture<T> getCacheOrLoad(UUID uuid) {
        // 1. 尝试从缓存获取数据
        return userCache.computeIfAbsent(uuid, k -> CompletableFuture.supplyAsync(() -> {
            try {
                // 2. 无缓存，尝试从数据库获取
                Optional<String> data = dataSource.loadRawData(uuid);
                if (data.isPresent()) {
                    return dataCodec.deserialize(data.get().getBytes());
                } else {
                    // 3. 数据库没有数据，返回一个空对象
                    return dataCodec.createEmpty();
                }
            } catch (Exception e) {
                throw new RuntimeException(
                        "Failed to load data for " + uuid + ". " +
                        "Due to a lack of error handling by the developer, " +
                        "the exact cause of the failure cannot be pinpointed.",
                        e);
            }
        }, ioExecutor));
    }

    public CompletableFuture<T> getCache(UUID uuid) {
        return getCacheOrLoad(uuid).thenApply(json -> {
            return json; // 返回修改后的对象供下一步使用
        }).exceptionally(ex -> null);
    }

    /** 获取玩家的离线数据 */
    public CompletableFuture<T> getOfflineCache(UUID uuid, boolean putInCache) {
        if (putInCache) {
            return getCacheOrLoad(uuid);
        } else {
            return CompletableFuture.supplyAsync(() -> {
                try {
                    Optional<String> data = dataSource.loadRawData(uuid);
                    if (data.isPresent()) {
                        return dataCodec.deserialize(data.get().getBytes());
                    }
                    return dataCodec.createEmpty();
                } catch (Exception e) {
                    throw new RuntimeException(
                            "Failed to load data for " + uuid + ". " +
                                    "Due to a lack of error handling by the developer, " +
                                    "the exact cause of the failure cannot be pinpointed.",
                            e);
                }
            }, ioExecutor);
        }
    }

    /**
     * 保存缓存数据
     */
    public CompletableFuture<Void> saveCache(UUID uuid, boolean sync) {
        CompletableFuture<T> future = userCache.get(uuid);
        if (future == null) return CompletableFuture.completedFuture(null);

        return future.thenCompose(data -> {
            if (data == null) return CompletableFuture.completedFuture(null);

            // 快照
            String dataString;
            lock.readLock().lock();
            try {
                T copy = dataCodec.deepCopy(data);
                dataString = new String(dataCodec.serialize(copy));
            } finally {
                lock.readLock().unlock();
            }

            String exceptionMessage = String.format(
                    "Failed to save data for %s. " +
                            "Due to a lack of error handling by the developer, " +
                            "the exact cause of the failure cannot be pinpointed.", uuid
            );

            if (sync) { // 同步保存
                lock.readLock().lock();
                try {
                    dataSource.saveRawData(uuid, dataString);
                } catch (Exception e) {
                    throw new RuntimeException(exceptionMessage, e);
                }
                return CompletableFuture.completedFuture(null);
            } else return CompletableFuture.runAsync(() -> { // 异步保存
                try {
                    dataSource.saveRawData(uuid, dataString);
                } catch (Exception e) {
                    throw new RuntimeException(exceptionMessage, e);
                }
            }, ioExecutor);
        });
    }

    /**
     * 保存所有缓存数据
     */
    public void saveAllCache(boolean wait) {
        if (userCache.isEmpty()) return;
        CompletableFuture<?>[] futures = userCache.keySet().stream().map(uuid -> saveCache(uuid, wait))
                .toArray(CompletableFuture[]::new);
        if (wait) {
            CompletableFuture.allOf(futures).join();
        }
    }

    /**
     * 如果需要根据Minecraft平台玩家注册连接时(如果有)监听器逻辑并调用该方法！
     * <p>该方法需要异步运行！
     */
    public void onPlayerPreLogin(UUID uuid) {
        getCacheOrLoad(uuid).join();
    }

    /**
     * 如果需要根据Minecraft平台注册玩家退出时(如果有)监听器逻辑并调用该方法！
     */
    public void onPlayerLeave(UUID uuid) {
        saveCache(uuid,false);
    }
}
