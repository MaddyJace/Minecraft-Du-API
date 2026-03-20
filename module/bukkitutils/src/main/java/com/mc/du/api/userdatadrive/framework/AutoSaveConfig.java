package com.mc.du.api.userdatadrive.framework;

public final class AutoSaveConfig {

    // 自动保存
    public boolean autoSave;
    public long saveIntervalMillis = 1000;

    // 守护线程
    public boolean waitOnClose;
    public long terminationTimeoutSeconds = 30;

    /**
     * 默认自动保存参数
     * <p>参数: 开启自动保存, 每过五分钟执行保存, 开启线程安全关闭, 等待线程执行30秒。
     */
    public AutoSaveConfig() {
        this.autoSave = true;
        this.saveIntervalMillis = 300000;
        this.waitOnClose = false;
    }

    /**
     * 自定义保存间隔(不涉及线程)
     */
    public AutoSaveConfig(boolean autoSave, long saveIntervalMillis) {
        this.autoSave = autoSave;
        this.saveIntervalMillis = saveIntervalMillis;
    }

    /**
     * 自定义自动保存参数
     */
    public AutoSaveConfig(boolean autoSave, long saveIntervalMillis, boolean waitOnClose, long terminationTimeoutSeconds) {
        this.autoSave = autoSave;
        this.saveIntervalMillis = saveIntervalMillis;
        this.waitOnClose = waitOnClose;
        this.terminationTimeoutSeconds = terminationTimeoutSeconds;
    }

}
