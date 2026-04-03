package com.mc.du.api.userstorage.framework;

import java.util.concurrent.locks.ReentrantReadWriteLock;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;

public class DataContainer<T> {
    private final T data;
    private final StorageMetadata metadata;
    private final ReentrantReadWriteLock lock = new ReentrantReadWriteLock();

    public DataContainer(T data, StorageMetadata metadata) {
        this.data = data;
        this.metadata = metadata;
    }

    public StorageMetadata getMetadata() {
        return metadata;
    }

    public Source getSource() {
        return metadata.getSourceType();
    }

    /**
     * {@code 线程不安全} 仅用于只读引用
     */
    public T getInternalData() {
        return data;
    }

    protected T getData() {
        return data;
    }

    /**
     * 安全地更新数据 (写锁)
     */
    public void update(Consumer<T> action) {
        lock.writeLock().lock();
        try {
            action.accept(data);
        } finally {
            lock.writeLock().unlock();
        }
    }

    /**
     * 安全地读取或创建快照 (读锁)
     */
    public <R> R read(Function<T, R> action) {
        lock.readLock().lock();
        try {
            return action.apply(data);
        } finally {
            lock.readLock().unlock();
        }
    }

    /**
     * 判断内部 data 引用是否为 null
     * * 即使 data 是 final 的，在构造函数发布对象时，
     * 使用锁或确保可见性也是严谨的做法。
     */
    public boolean isNull() {
        lock.readLock().lock();
        try {
            return data == null;
        } finally {
            lock.readLock().unlock();
        }
    }

    /**
     * 通用检查逻辑
     */
    public boolean check(Predicate<T> predicate) {
        lock.readLock().lock();
        try {
            if (data == null) return true;
            return predicate.test(data);
        } finally {
            lock.readLock().unlock();
        }
    }

}
