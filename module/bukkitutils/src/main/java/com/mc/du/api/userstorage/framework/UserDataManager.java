package com.mc.du.api.userstorage.framework;

import com.mc.du.api.userstorage.framework.event.PlayerEvent;
import com.mc.du.api.userstorage.framework.event.PlayerLeaveEvent;
import com.mc.du.api.userstorage.framework.event.PlayerPreLoginEvent;
import com.google.common.util.concurrent.ThreadFactoryBuilder;
import com.mc.du.api.userstorage.example.mysql.MySqlRawDataSource;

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
 * @see DataSource
 * @see MySqlRawDataSource
 *
 */
public final class UserDataManager<T> implements AutoCloseable {

    /** {@code 数据来源} */
    private final DataSource<T> dataSource;
    /** {@code 数据缓存} */
    private final Map<UUID, CompletableFuture<T>> userCache = new ConcurrentHashMap<>();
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
    public UserDataManager(DataSource<T> dataSource, AutoSaveConfig config
    ) {
        this.dataSource = dataSource;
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
    public UserDataManager(DataSource<T> dataSource,
                           ThreadPoolExecutor ioExecutor,
                           AutoSaveConfig config,
                           boolean waitOnClose,
                           long terminationTimeoutSeconds
    ) {
        this.dataSource = dataSource;
        this.ioExecutor = ioExecutor;
        this.waitOnClose = waitOnClose;
        this.terminationTimeoutSeconds = terminationTimeoutSeconds;
        if (config.autoSave) {
            this.autoSave = new AutoSave(this, config.saveIntervalMillis);
        }
    }

    /** 关闭所有资源连接 */
    @Override
    public void close() throws Exception {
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
     * <p>3. 用户数据可能无法获取，调用者应当捕获{@code .exceptionally}来处理异常行为。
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
                Optional<T> data = dataSource.loadRawData(uuid);
                // 3. 数据库没有数据，返回一个空对象
                return data.orElseGet(dataSource::createEmpty);
            } catch (Exception e) {
                throw new RuntimeException(e.getMessage(), e);
            }
        }, ioExecutor));
    }

    /**
     * 获取用户缓存数据(<strong>线程安全</strong>)
     *
     * @return {@link CompletableFuture}
     * <br>注意：若数据获取失败将打印异常信息，结果可能为 {@code null}，调用者<strong>必须</strong>对返回的结果对象进行非空判断。
     */
    public CompletableFuture<T> getCache(UUID uuid) {
        return getCacheOrLoad(uuid).thenApply(json -> {
            return json; // 返回修改后的对象供下一步使用
        }).exceptionally(ex -> {
            ex.printStackTrace();
            return null;
        });
    }

    /** 获取玩家的离线数据 */
    public CompletableFuture<T> getOfflineCache(UUID uuid, boolean putInCache) {
        if (putInCache) {
            return getCacheOrLoad(uuid);
        } else {
            return CompletableFuture.supplyAsync(() -> {
                try {
                    Optional<T> data = dataSource.loadRawData(uuid);
                    return data.orElseGet(dataSource::createEmpty);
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
     * 重新加载玩家缓存
     * <p>确保先将当前缓存的数据安全地保存到数据库后，再清理并重新从数据库加载新数据。
     *
     * @param uuid 玩家的 UUID
     * @return 返回一个 CompletableFuture<T>，调用者可以借此等待重新加载完成，或捕获异常。
     */
    public CompletableFuture<T> reloadCache(UUID uuid) {
        // 1. 调用 saveCache 并传入 false 进行异步保存。
        // 使用 thenCompose 意味着：当保存操作（saveCache 返回的 Future）完成时，再执行大括号里的逻辑。
        return saveCache(uuid, false).thenCompose(voidResult -> {

            // 2. 此时异步保存已经确信成功完成，安全地移除旧缓存
            getUserCache().remove(uuid);

            // 3. 触发重新加载，它会从 DataSource 获取最新数据。
            // thenCompose 要求返回一个新的 CompletableFuture，刚好 getCacheOrLoad 符合要求。
            return getCacheOrLoad(uuid);

        }).exceptionally(ex -> {
            // 4. 异常处理：如果保存或重新加载的任何一个环节发生异常，会在这里被捕获
            throw new RuntimeException("Reloading cache for " + uuid + " failed.", ex);
        });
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
            T copyData;
            lock.readLock().lock();
            try {
                copyData = dataSource.deepCopy(data);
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
                    dataSource.saveRawData(uuid, copyData);
                } catch (Exception e) {
                    throw new RuntimeException(exceptionMessage, e);
                }
                return CompletableFuture.completedFuture(null);
            } else return CompletableFuture.runAsync(() -> { // 异步保存
                try {
                    dataSource.saveRawData(uuid, copyData);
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

}
