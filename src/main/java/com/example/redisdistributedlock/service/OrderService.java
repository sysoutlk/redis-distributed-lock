package com.example.redisdistributedlock.service;

import com.example.redisdistributedlock.lock.annotation.RedisLock;
import com.example.redisdistributedlock.model.LockResult;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.concurrent.TimeUnit;

/**
 * 订单服务
 * 演示防止重复提交
 @author lk
 @create 2026/02/08-21:13
 */
@Slf4j
@Service
public class OrderService {

    /**
     * 创建订单(防止重复提交)
     * @param userId 用户ID
     * @param orderId 订单ID
     * @param amount 金额
     * @return 创建结果
     */
    @RedisLock(key = "'order:create:' + #userId + ':' + #orderId", expireTime = 10, waitTime = 3000, failMessage = "订单正在处理中，请勿重复提交")
    public LockResult createOrder(Long userId, String orderId, Double amount) {
        log.info("开始创建订单: userId={}, orderId={}, amount={}", userId, orderId, amount);

        try {
            //模拟订单创建耗时
            TimeUnit.SECONDS.sleep(2);

            log.info("订单创建成功: orderId={}", orderId);

            return LockResult.builder()
                    .success(true)
                    .message("订单创建成功")
                    .data("订单号: " + orderId + ", 金额: " + amount)
                    .timestamp(System.currentTimeMillis())
                    .build();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            log.error("订单创建被中断", e);

            return LockResult.builder()
                    .success(false)
                    .message("订单创建失败")
                    .timestamp(System.currentTimeMillis())
                    .build();
        }
    }

    /**
     * 支付订单(防止重复支付)
     * @param orderId 订单ID
     * @param payMethod 支付方式
     * @return 支付结果
     */
    @RedisLock(key = "'order:pay:'+ #orderId", expireTime = 30, waitTime = 5000, failMessage = "订单支付处理中，请勿重复操作")
    public LockResult payOrder(String orderId, String payMethod) {
        log.info("开始支付订单: orderId={}, payMethod={}", orderId, payMethod);

        try {
            //模拟支付处理
            TimeUnit.SECONDS.sleep(3);

            log.info("订单支付成功: orderId={}", orderId);

            return LockResult.builder()
                    .success(true)
                    .message("支付成功")
                    .data("订单: " + orderId + ", 支付方式: " + payMethod)
                    .timestamp(System.currentTimeMillis())
                    .build();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            log.error("订单支付被中断", e);

            return LockResult.builder()
                    .success(false)
                    .message("支付失败")
                    .timestamp(System.currentTimeMillis())
                    .build();
        }
    }
}
