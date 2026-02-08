package com.example.redisdistributedlock.lock.annotation;

import java.lang.annotation.*;

/**
 * Redis 分布式锁注解
 * 使用方法：在需要加锁的方法上添加此注解
 @author lk
 @create 2026/02/08-21:13
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface RedisLock {

    /**
     * @return 锁的key， 支持SpEL表达式 如: "order:#{orderId}"
     */
    String key();

    /**
     * @return 锁的过期时间(秒)，默认30秒过期
     */
    long expireTime() default 30;

    /**
     * @return 等待锁的时间(毫秒)，默认等待5000毫秒
     */
    long waitTime() default 5000;

    /**
     * @return 获取锁失败的提示信息
     */
    String failMessage() default "系统繁忙，请稍后重试";
}
