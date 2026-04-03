package com.mc.du.api.userstorage.framework;

import org.slf4j.LoggerFactory;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

public final class AutoSave implements AutoCloseable {
    private final DataManager<?, ?> dataManager;

    private final String threadName;
    private boolean safelyCloseThread;
    private long closeWaitingTime;
    private final ScheduledExecutorService ioExecutor;
    private static final AtomicInteger THREAD_ID = new AtomicInteger(1);

    private long autoSaveIntervalMillis;
    private ScheduledFuture<?> scheduledTask;

    public AutoSave(DataManager<?, ?> dataManager, long autoSaveIntervalMillis, boolean daemon, boolean safelyCloseThread ,long  closeWaitingTime, String threadName) {
        this.dataManager = dataManager;
        this.safelyCloseThread = safelyCloseThread;
        this.closeWaitingTime = closeWaitingTime;
        this.autoSaveIntervalMillis = autoSaveIntervalMillis;
        if (threadName == null || threadName.isEmpty()) {
            threadName = "DataManager-AutoSave-IO";
        }
        this.threadName = threadName;
        this.ioExecutor = Executors.newSingleThreadScheduledExecutor(r -> {
                    String name = String.format(this.threadName + "-%s", THREAD_ID.getAndIncrement());
                    Thread thread = new Thread(r, name);
                    thread.setDaemon(daemon); // 守护线程
                    return thread;
        });
    }

    /**
     * 安全关闭线程
     */
    public void setSafelyCloseThread(boolean close, long closeWaitingTime) {
        this.safelyCloseThread = close;
        this.closeWaitingTime = closeWaitingTime;
    }

    /** 启用自动保存 */
    public synchronized void enableScheduledSave() {
        disableAutoDataSave();
        scheduledTask = this.ioExecutor.scheduleAtFixedRate(() -> dataManager.saveAllData(false),
                1000, autoSaveIntervalMillis, TimeUnit.MILLISECONDS
        );
    }

    /** 禁用自动保存 */
    public synchronized void disableAutoDataSave() {
        if (scheduledTask != null && scheduledTask.isCancelled()) {
            scheduledTask.cancel(false);
        }
    }

    /** 是否启用自动保存 */
    public boolean isAutoDataSaveEnabled() {
        return scheduledTask != null && !scheduledTask.isCancelled();
    }

    /**
     * 重启并重新设定保存间隔
     */
    public void setAutoSaveInterval(long millis) {
        if (millis < 1000) {
            LoggerFactory.getLogger(AutoSave.class).warn("The save interval of {} is too low;" +
                    " the set interval should be higher than 1000 milliseconds " +
                    "(it has been forcibly set to 1000 milliseconds to prevent accidents).", millis);
            this.autoSaveIntervalMillis = 1000;
        } else {
            this.autoSaveIntervalMillis = millis;
        }
        enableScheduledSave();
    }

    @Override
    public void close() {
        if (scheduledTask != null) scheduledTask.cancel(true);
        if (this.safelyCloseThread) {
            ioExecutor.shutdown();
            try {
                if (!ioExecutor.awaitTermination(closeWaitingTime, TimeUnit.SECONDS)) {
                    ioExecutor.shutdownNow();
                }
            } catch (InterruptedException e) {
                ioExecutor.shutdownNow();
                Thread.currentThread().interrupt();
            }
        } else {
            ioExecutor.shutdownNow();
        }
    }

}
