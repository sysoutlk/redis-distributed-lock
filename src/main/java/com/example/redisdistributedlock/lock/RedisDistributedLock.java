package com.example.redisdistributedlock.lock;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.concurrent.TimeUnit;

/**
 * Redis 分布式锁实现(核心实现)
 * 使用SET NX EX 命令实现
 @author lk
 @create 2026/02/08-21:13
 */
@Slf4j
@Component
public class RedisDistributedLock implements DistributedLock {

    @Autowired
    private StringRedisTemplate redisTemplate;

    /**
     * 使用Lua脚本: 释放锁
     * 只有当锁的值等于传入的值时才删除，保证只能释放自己加的锁
     */
    private static final String UNLOCK_LUA_SCRIPT =
            "if redis.call('get', KEYS[1]) == ARGV[1] then " +
                    "    return redis.call('del', KEYS[1]) " +
                    "else " +
                    "    return 0 " +
                    "end";

    /**
     * 尝试获取锁
     * @param lockKey 锁的Key
     * @param requestId 请求ID (锁的值) 用于释放锁时验证
     * @param expireTime 过期时间(秒)
     * @return 是否成功获取锁
     */
    @Override
    public boolean tryLock(String lockKey, String requestId, long expireTime) {
        try {
            //SET key value NX EX seconds
            //NX:只有key不存在时才设置
            //EX:设置过期时间(秒)
            Boolean result = redisTemplate.opsForValue().setIfAbsent(lockKey, requestId, expireTime, TimeUnit.SECONDS);

            if (result != null && result) {
                log.debug("成功获取锁: lockKey={}, requestId={}, expireTime={}", lockKey, requestId, expireTime);
                return true;
            } else {
                log.debug("获取锁失败: lockKey={}, requestId={}", lockKey, requestId);
                return false;
            }
        } catch (Exception e) {
            log.error("获取锁异常: lockKey={}, requestId={}", lockKey, requestId, e);
            return false;
        }
    }

    /**
     * 尝试获取锁(带有等待时间)
     * @param lockKey 锁的Key
     * @param requestId 请求ID
     * @param expireTime 过期时间(秒)
     * @param waitTime 等待时间(毫秒)
     * @return 是否成功获取锁
     */
    @Override
    public boolean tryLock(String lockKey, String requestId, long expireTime, long waitTime) {
        long startTime = System.currentTimeMillis();
        long endTime = startTime + waitTime;

        //在等待时间内不断尝试获取锁
        while (System.currentTimeMillis() < endTime) {
            //尝试获取锁
            if (tryLock(lockKey, requestId, expireTime)) {
                log.info("等待后成功获取锁: lockKey={}, waitedTime={}ms", lockKey, System.currentTimeMillis() - startTime);
                return true;
            }

            //短暂休眠后重试，避免CPU空转
            try {
                //每50ms重试一次
                Thread.sleep(50);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                log.error("等待锁被中断: lockKey={}", lockKey, e);
                return false;
            }
        }

        log.warn("等待超时,未能获取锁: lockKey={}, waitTime={}ms", lockKey, waitTime);
        return false;
    }

    /**
     * 释放锁
     * 使用Lua脚本保证原子性： 只有值匹配时才删除
     * @param lockKey 锁的Key
     * @param requestId 请求ID(必须与加锁时的请求ID一致)
     * @return 是否成功释放锁
     */
    @Override
    public boolean unlock(String lockKey, String requestId) {
        try {
            //执行Lua脚本
            DefaultRedisScript<Long> redisScript = new DefaultRedisScript<>();
            redisScript.setScriptText(UNLOCK_LUA_SCRIPT);
            redisScript.setResultType(Long.class);

            Long result = redisTemplate.execute(redisScript, Collections.singletonList(lockKey), requestId);

            if (result != null && result == 1L) {
                log.debug("成功释放锁: lockKey={}, requestId={}", lockKey, requestId);
                return true;
            } else {
                log.warn("释放锁失败(锁不存在或值不匹配): lockKey={}, requestId={}", lockKey, requestId);
                return false;
            }

        } catch (Exception e) {
            log.error("释放锁异常: lockKey={}, requestId={}", lockKey, requestId, e);
            return false;
        }
    }

    /**
     * 检查锁是否存在
     * @param lockKey 锁的Key
     * @return 是否存在
     */
    @Override
    public boolean isLocked(String lockKey) {
        try {
            Boolean hasKey = redisTemplate.hasKey(lockKey);
            return hasKey != null && hasKey;
        } catch (Exception e) {
            log.error("检查锁存在性异常: lockKey={}", lockKey, e);
            return false;
        }
    }

    /**
     * 获取锁的剩余时间
     * @param lockKey 锁的Key
     * @return 剩余时间(秒) -2表示Key不存在 -1表示没有设置过期时间
     */
    @Override
    public long getLockTTL(String lockKey) {
        try {
            Long ttl = redisTemplate.getExpire(lockKey, TimeUnit.SECONDS);
            return ttl != null ? ttl : -2;
        } catch (Exception e) {
            log.error("获取锁TTL异常: lockKey={}", lockKey, e);
            return -2;
        }
    }
}
