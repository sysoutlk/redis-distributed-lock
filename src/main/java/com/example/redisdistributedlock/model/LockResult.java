package com.example.redisdistributedlock.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 锁操作结果
 @author lk
 @create 2026/02/08-21:14
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LockResult {

    /**
     * 是否成功
     */
    private Boolean success;

    /**
     * 锁的Key
     */
    private String lockKey;

    /**
     * 锁的Value(用于释放锁时验证)
     */
    private String lockValue;

    /**
     * 消息
     */
    private String message;

    /**
     * 时间戳
     */
    private Long timestamp;

    /**
     * 过期时间
     */
    private Long expireTime;

    /**
     * 执行结果数据
     */
    private Object data;
}
