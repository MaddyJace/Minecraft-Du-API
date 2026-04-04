package com.mc.du.api.userstorage.framework;

import com.google.common.util.concurrent.ThreadFactoryBuilder;
import org.slf4j.LoggerFactory;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.*;

/**
 * 核心框架
 * <p>此类负责 数据加载, 数据缓存, 自动保存 功能
 *
 */
public final class DataManager<K, V> implements AutoCloseable {

    private AutoSave autoSave;

    private final DataSource<K, V> dataSource;
    private final Map<K, CompletableFuture<V>> dataCache = new ConcurrentHashMap<>();


    private boolean safelyCloseThread;
    private long closeWaitingTime;
    private final String threadName;
    private final ThreadPoolExecutor ioExecutor;

    /**
     * 默认配置预设(适用于简单场景)
     */
    public DataManager(DataSource<K, V> dataSource) {
        this(dataSource, "DataManager-IO");
    }

    /**
     * 默认配置预设(适用于简单场景)
     */
    public DataManager(DataSource<K, V> dataSource, String threadName) {
        this.dataSource = dataSource;
        if (threadName == null || threadName.isEmpty()) {
            threadName = "DataManager-IO";
        }
        this.threadName = threadName;
        this.ioExecutor = new ThreadPoolExecutor(
                1,
                4,
                60L,
                TimeUnit.SECONDS,
                new LinkedBlockingQueue<>(),
                new ThreadFactoryBuilder().setNameFormat( this.threadName + "-%d").build()
        );
        this.safelyCloseThread = true;
        this.closeWaitingTime = 60L;
    }

    /**
     * 动态线程大小
     */
    public void setConcurrency(int coreSize, int maxSize) {
        if (maxSize < coreSize) {
            throw new IllegalArgumentException("Maximum pool size cannot be less than core pool size");
        }
        if (maxSize > ioExecutor.getMaximumPoolSize()) {
            ioExecutor.setMaximumPoolSize(maxSize);
            ioExecutor.setCorePoolSize(coreSize);
        } else {
            ioExecutor.setCorePoolSize(coreSize);
            ioExecutor.setMaximumPoolSize(maxSize);
        }
    }

    /**
     * 线程空闲存活时间
     */
    public void setKeepAliveTime(long time, TimeUnit unit) {
        if (time < 0L) {
            throw new IllegalArgumentException("Time cannot be less than zero");
        }
        ioExecutor.setKeepAliveTime(time, unit);
    }

    /**
     * 安全关闭线程
     */
    public void setSafelyCloseThread(boolean close, long closeWaitingTime) {
        this.safelyCloseThread = close;
        this.closeWaitingTime = closeWaitingTime;
    }

    /** 启用自动保存 */
    public void enableAutoDataSave(long autoSaveIntervalMillis, boolean daemon) {
        if (autoSave != null) {
            this.autoSave.close();
        }
        this.autoSave = new AutoSave(this, autoSaveIntervalMillis, daemon, safelyCloseThread, closeWaitingTime, threadName);
        autoSave.enableScheduledSave();
    }

    /** 禁用自动保存 */
    public boolean disableAutoDataSave() {
        if (autoSave == null) return false;
        autoSave.disableAutoDataSave();
        return true;
    }

    /**
     * 重启并重新设定保存间隔
     */
    public boolean setAutoSaveInterval(long millis) {
        if (autoSave == null) return false;
        autoSave.setAutoSaveInterval(millis);
        return true;
    }

    /**
     * 关闭所有资源连接
     */
    @Override
    public void close() throws Exception {
        if (autoSave != null) autoSave.close();
        saveAllData(true);
        if (safelyCloseThread) {
            ioExecutor.shutdown();
            try {
                if (!ioExecutor.awaitTermination(closeWaitingTime, TimeUnit.SECONDS)) {
                    throw new RuntimeException("Executor did not terminate in time, some data might not be saved.");
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        } else {
            ioExecutor.shutdownNow();
        }

        dataSource.close();
        dataCache.clear();
    }

    /**
     * 获取数据缓存对象
     */
    public Map<K, CompletableFuture<V>> getDataCache() {
        return dataCache;
    }


    /**
     * <p>获取/加载缓存数据
     * <p>同步使用示例:
     * <blockquote><pre>
     *     // 若数据不存在抛出异常
     *     JsonObject json = defaultUserStorage.loadData(uuid).join();
     *     // 若数据不存在返回空对象
     *     JsonObject json = defaultUserStorage.loadData(uuid).getNow(null);
     * </pre></blockquote><p>
     * <p>同步使用示例:
     * <blockquote><pre>
     *     ?.loadData(uuid).thenAccept(json -> {
     *          if (json == null) return;
     *          json.addProperty("data", 123456);
     *     }).exceptionally(ex -> null);
     * </pre></blockquote><p>
     * <blockquote><pre>
     *     ?.loadData(uuid).thenApply(json -> {
     *          if (json == null) return;
     *          json.addProperty("data", 123456);
     *     });
     * </pre></blockquote><p>
     */
    public CompletableFuture<V> loadData(K kye) {
        /* 1. 优先尝试从缓存获取 2. 否则从数据源中获取 3. 若都没有返回空对象 */
        return dataCache.computeIfAbsent(kye, k -> {
            CompletableFuture<V> future = CompletableFuture.supplyAsync(() -> {
                try {
                    Optional<V> data = dataSource.loadRawData(kye);
                    return data.orElseGet(dataSource::createEmpty);
                } catch (Exception e) {
                    throw new RuntimeException(e.getMessage(), e);
                }
            }, ioExecutor);
            future.whenComplete((v, ex) -> {
                // 加载失败则清理缓存
                if (ex != null) dataCache.remove(k);
            });
            return future;
        });
    }

    /**
     * 获取缓存数据(<strong>线程安全</strong>)
     */
    public CompletableFuture<V> getData(K key) throws NullPointerException {
        return loadData(key).thenApply(json -> {
            return json; // 返回修改后的对象供下一步使用
        }).exceptionally(ex -> {
            LoggerFactory.getLogger(AutoSave.class).error(ex.getMessage(), ex);
            throw new NullPointerException();
        });
    }

    /** 获取离线数据 */
    public CompletableFuture<V> getOfflineData(K kye, boolean putInCache) {
        if (putInCache) return loadData(kye);
        return CompletableFuture.supplyAsync(() -> {
            try {
                Optional<V> data = dataSource.loadRawData(kye);
                return data.orElseGet(dataSource::createEmpty);
            } catch (Exception e) {
                throw new RuntimeException(
                        String.format("Failed to load data for %s. (%s)", kye, e.getMessage()), e);
            }
        }, ioExecutor);
    }

    /**
     * 保存单个缓存数据
     */
    public CompletableFuture<Void> saveData(K kye, boolean sync) {
        CompletableFuture<V> future = dataCache.get(kye);
        if (future == null) return Null();
        return future.thenCompose(data -> {
            if (data == null) return Null();
            // 快照复制
            V copyData = dataSource.deepCopy(data);

            // 同步保存
            if (sync) {
                try {
                    dataSource.saveRawData(kye, copyData);
                } catch (Exception e) {
                    throw new RuntimeException(String.format(
                            "Failed to save data for %s. (%s)", kye, e.getMessage()), e);
                }
                return Null();
            }
            // 异步保存
            return CompletableFuture.runAsync(() -> {
                try {
                    dataSource.saveRawData(kye, copyData);
                } catch (Exception e) {
                    throw new RuntimeException(String.format(
                            "Failed to save data for %s. (%s)", kye, e.getMessage()), e);
                }
            }, ioExecutor);
        });
    }

    /**
     * 保存所有缓存数据
     */
    public void saveAllData(boolean wait) {
        if (dataCache.isEmpty()) return;
        CompletableFuture<?>[] futures = dataCache.keySet().stream().map(uuid -> saveData(uuid, wait))
                .toArray(CompletableFuture[]::new);
        if (wait) {
            CompletableFuture.allOf(futures).join();
        }
    }

    private static CompletableFuture<Void> Null() {
        return CompletableFuture.completedFuture(null);
    }


    /**
     * 重新加载玩家缓存
     * <p>确保先将当前缓存的数据安全地保存到数据库后，再清理并重新从数据库加载新数据。
     *
     * @return 返回一个 CompletableFuture<T>，调用者可以借此等待重新加载完成，或捕获异常。
     */
    private CompletableFuture<V> reloadCache(K kye) {
        // 1. 调用 saveCache 并传入 false 进行异步保存。
        // 使用 thenCompose 意味着：当保存操作（saveCache 返回的 Future）完成时，再执行大括号里的逻辑。
        return saveData(kye, false).thenCompose(voidResult -> {

            // 2. 此时异步保存已经确信成功完成，安全地移除旧缓存
            getDataCache().remove(kye);

            // 3. 触发重新加载，它会从 DataSource 获取最新数据。
            // thenCompose 要求返回一个新的 CompletableFuture，刚好 getCacheOrLoad 符合要求。
            return loadData(kye);

        }).exceptionally(ex -> {
            // 4. 异常处理：如果保存或重新加载的任何一个环节发生异常，会在这里被捕获
            throw new RuntimeException("Reloading cache for " + kye.toString() + " failed.", ex);
        });
    }

}
