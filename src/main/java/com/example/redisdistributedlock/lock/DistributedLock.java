package com.example.redisdistributedlock.lock;

/**
 * 分布式锁接口
 @author lk
 @create 2026/02/08-21:12
 */
public interface DistributedLock {

    /**
     * 尝试获取锁
     * @param lockKey 锁的Key
     * @param requestId 请求ID (锁的值)
     * @param expireTime 过期时间(秒)
     * @return 是否成功获取锁
     */
    boolean tryLock(String lockKey, String requestId, long expireTime);

    /**
     * 尝试获取锁 (带有等待)
     * @param lockKey 锁的Key
     * @param requestId 请求ID
     * @param expireTime 过期时间(秒)
     * @param waitTime 等待时间(毫秒)
     * @return 是否成功获取锁
     */
    boolean tryLock(String lockKey, String requestId, long expireTime, long waitTime);

    /**
     * 释放锁
     * @param lockKey 锁的Key
     * @param requestId 请求ID(必须与加锁时的请求ID一致)
     * @return 是否成功释放锁
     */
    boolean unlock(String lockKey, String requestId);

    /**
     * 检查锁是否存在
     * @param lockKey 锁的Key
     * @return 是否存在
     */
    boolean isLocked(String lockKey);

    /**
     * 获取锁的剩余时间
     * @param lockKey 锁的Key
     * @return 剩余时间(秒)， -2表示Key不存在，-1表示没有设置过期时间
     */
    long getLockTTL(String lockKey);
}
