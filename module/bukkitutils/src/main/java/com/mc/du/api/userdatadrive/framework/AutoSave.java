package com.mc.du.api.userdatadrive.framework;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

public final class AutoSave implements AutoCloseable {
    private static final AtomicInteger THREAD_ID = new AtomicInteger(1);
    private static final Logger LOGGER = LoggerFactory.getLogger(AutoSave.class);

    private final ScheduledExecutorService executor = Executors.newSingleThreadScheduledExecutor(r -> {
        String name = String.format("UserData-AutoSave-%s",THREAD_ID.getAndIncrement());
        Thread thread = new Thread(r, name);
        thread.setDaemon(true); // 守护线程
        return thread;
    });

    private ScheduledFuture<?> scheduledTask;
    private long autoSaveIntervalMillis;
    private final UserDataManager<?> dus;

    AutoSave(UserDataManager<?> userDataManager, long saveIntervalMillis) {
        this.dus = userDataManager;
        this.setAutoSaveIntervalMillis(saveIntervalMillis);
    }

    /** 定时保存用户数据 */
    private synchronized void enableScheduledSave() {
        if (scheduledTask != null && !scheduledTask.isCancelled()) {
            scheduledTask.cancel(false);
        }
        scheduledTask = executor.scheduleAtFixedRate(() -> dus.saveAllCache(false),
                1000, autoSaveIntervalMillis, TimeUnit.MILLISECONDS
        );
    }

    /**
     * 重新设定保存间隔，并自动触发线程任务重启！
     */
    @SuppressWarnings("unused")
    public void setAutoSaveIntervalMillis(long intervalMillis) {
        if (intervalMillis < 1000) {
            LOGGER.warn("The save interval of {} is too low; the set interval should be higher than 1000 " +
                    "milliseconds (it has been forcibly set to 1000 milliseconds to prevent accidents).", intervalMillis);
            this.autoSaveIntervalMillis = 1000;
        } else {
            this.autoSaveIntervalMillis = intervalMillis;
        }
        enableScheduledSave();
    }

    @Override
    public void close() {
        if (scheduledTask != null) {
            scheduledTask.cancel(true);
        }
        if (dus.autoSaveWaitOnClose) {
            executor.shutdownNow();
        } else {
            executor.shutdown();
            try {
                if (!executor.awaitTermination(5, TimeUnit.SECONDS)) {
                    executor.shutdownNow();
                }
            } catch (InterruptedException e) {
                executor.shutdownNow();
                Thread.currentThread().interrupt();
            }
        }
    }

}
