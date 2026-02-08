package com.example.redisdistributedlock.controller;

import com.example.redisdistributedlock.lock.DistributedLock;
import com.example.redisdistributedlock.model.LockResult;
import com.example.redisdistributedlock.service.InventoryService;
import com.example.redisdistributedlock.service.OrderService;
import com.example.redisdistributedlock.service.ScheduledTaskService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

/**
 * 分布式锁演示 Controller
 @author lk
 @create 2026/02/08-21:14
 */
@Slf4j
@RestController
@RequestMapping("/api/lock")
public class LockDemoController {

    @Autowired
    private DistributedLock distributedLock;

    @Autowired
    private OrderService orderService;

    @Autowired
    private InventoryService inventoryService;

    @Autowired
    private ScheduledTaskService scheduledTaskService;

    /**
     * 基础锁操作测试
     */
    @PostMapping("/test")
    public ResponseEntity<LockResult> testLock(
            @RequestParam String key,
            @RequestParam(defaultValue = "30") Long expireTime) {
        String requestId = UUID.randomUUID().toString();
        String lockKey = "test:" + key;

        boolean locked = distributedLock.tryLock(lockKey, requestId, expireTime);

        if (locked) {
            long ttl = distributedLock.getLockTTL(lockKey);

            return ResponseEntity.ok(LockResult.builder()
                    .success(true)
                    .lockKey(lockKey)
                    .lockValue(requestId)
                    .expireTime(ttl)
                    .message("获取锁成功, 请在" + ttl + "秒内释放")
                    .timestamp(System.currentTimeMillis())
                    .build());
        } else {
            return ResponseEntity.ok(LockResult.builder()
                    .success(false)
                    .lockKey(lockKey)
                    .message("获取锁失败，锁已被占用")
                    .timestamp(System.currentTimeMillis())
                    .build());
        }
    }

    /**
     * 释放锁
     */
    @DeleteMapping("/unlock")
    public ResponseEntity<LockResult> unlock(
            @RequestParam String key,
            @RequestParam String requestId) {
        String lockKey = "test:" + key;
        boolean unlocked = distributedLock.unlock(lockKey, requestId);

        return ResponseEntity.ok(LockResult.builder()
                .success(unlocked)
                .lockKey(lockKey)
                .lockValue(requestId)
                .message(unlocked ? "释放锁成功" : "释放锁失败(锁不存在或值不匹配)")
                .timestamp(System.currentTimeMillis())
                .build());
    }

    /**
     * 创建订单(防止重复提交)
     */
    @PostMapping("/order/create")
    public ResponseEntity<LockResult> createOrder(
            @RequestParam Long userId,
            @RequestParam String orderId,
            @RequestParam Double amount) {
        LockResult result = orderService.createOrder(userId, orderId, amount);
        return ResponseEntity.ok(result);
    }

    /**
     * 支付订单
     */
    @PostMapping("/order/pay")
    public ResponseEntity<LockResult> payOrder(
            @RequestParam String orderId,
            @RequestParam String payMethod) {
        LockResult result = orderService.payOrder(orderId, payMethod);
        return ResponseEntity.ok(result);
    }

    /**
     * 初始化商品库存
     */
    @PostMapping("/inventory/init")
    public ResponseEntity<String> initInventory(
            @RequestParam Long productId,
            @RequestParam Integer stock) {
        inventoryService.initInventory(productId, stock);
        return ResponseEntity.ok("库存初始化成功: productId=" + productId + ", stock=" + stock);
    }

    /**
     * 扣减库存(秒杀场景)
     */
    @PostMapping("/inventory/deduct")
    public ResponseEntity<LockResult> deductInventory(
            @RequestParam Long productId,
            @RequestParam Integer quantity) {
        LockResult result = inventoryService.deductInventory(productId, quantity);
        return ResponseEntity.ok(result);
    }

    /**
     * 查询库存
     */
    @GetMapping("/inventory/get")
    public ResponseEntity<Integer> getInventory(@RequestParam Long productId) {
        Integer stock = inventoryService.getInventory(productId);
        return ResponseEntity.ok(stock);
    }

    /**
     * 执行定时任务(数据同步)
     */
    @PostMapping("/task/sync")
    public ResponseEntity<String> syncDataTask() {
        scheduledTaskService.syncData();
        return ResponseEntity.ok("数据同步任务已触发");
    }

    /**
     * 执行定时任务(报表生成)
     */
    @PostMapping("/task/report")
    public ResponseEntity<String> generateReportTask() {
        scheduledTaskService.generateReport();
        return ResponseEntity.ok("报表生成任务已触发");
    }

    /**
     * 检查锁状态
     */
    @GetMapping("/status")
    public ResponseEntity<LockResult> getLockStatus(@RequestParam String key) {
        String lockKey = "test:" + key;

        boolean locked = distributedLock.isLocked(lockKey);
        long ttl = distributedLock.getLockTTL(lockKey);

        return ResponseEntity.ok(LockResult.builder()
                .success(locked)
                .lockKey(lockKey)
                .expireTime(ttl)
                .message(locked ? "锁存在，剩余时间: " + ttl + "秒" : "锁不存在")
                .timestamp(System.currentTimeMillis())
                .build());
    }
}
