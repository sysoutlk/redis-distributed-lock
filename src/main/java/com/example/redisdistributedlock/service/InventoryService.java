package com.example.redisdistributedlock.service;

import com.example.redisdistributedlock.lock.DistributedLock;
import com.example.redisdistributedlock.model.LockResult;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.util.UUID;

/**
 * 库存服务
 * 演示秒杀场景下的库存扣减
 @author lk
 @create 2026/02/08-21:14
 */
@Slf4j
@Service
public class InventoryService {

    @Autowired
    private DistributedLock distributedLock;

    @Autowired
    private StringRedisTemplate redisTemplate;

    @Value("${redis.lock.lock-prefix:distributed:lock}")
    private String lockPrefix;

    /**
     * 扣减库存(手动加锁方式)
     * @param productId 商品ID
     * @param quantity 扣减数量
     * @return 扣减结果
     */
    public LockResult deductInventory(Long productId, Integer quantity) {
        String lockKey = lockPrefix + "inventory:" + productId;
        String requestId = UUID.randomUUID().toString();

        //尝试获取锁(等待3秒)
        boolean locked = distributedLock.tryLock(lockKey, requestId, 10, 3000);

        if (!locked) {
            log.warn("获取库存锁失败: productId={}", productId);
            return LockResult.builder()
                    .success(false)
                    .lockKey(lockKey)
                    .message("当前购买人数过多，请稍后重试")
                    .timestamp(System.currentTimeMillis())
                    .build();
        }

        try {
            //获取当前库存
            String inventoryKey = "inventory:product:" + productId;
            String currentStock = redisTemplate.opsForValue().get(inventoryKey);

            if (currentStock == null) {
                return LockResult.builder()
                        .success(false)
                        .message("商品不存在")
                        .timestamp(System.currentTimeMillis())
                        .build();
            }

            int stock = Integer.parseInt(currentStock);

            //检查库存是否充足
            if (stock < quantity) {
                log.warn("库存不足: productId={}, 当前库存={}, 需要={}", productId, stock, quantity);
                return LockResult.builder()
                        .success(false)
                        .message("库存不足，当前库存: " + stock)
                        .data(stock)
                        .timestamp(System.currentTimeMillis())
                        .build();
            }

            //扣减库存
            long newStock = redisTemplate.opsForValue().decrement(inventoryKey, quantity);

            log.info("库存扣减成功: productId={}, 扣减数量={}, 剩余库存={}", productId, quantity, newStock);

            return LockResult.builder()
                    .success(true)
                    .message("库存扣减成功")
                    .data("剩余库存: " + newStock)
                    .timestamp(System.currentTimeMillis())
                    .build();
        } catch (Exception e) {
            log.error("库存扣减异常: productId={}", productId, e);
            return LockResult.builder()
                    .success(false)
                    .message("库存扣减失败: " + e.getMessage())
                    .timestamp(System.currentTimeMillis())
                    .build();
        } finally {
            //释放锁
            distributedLock.unlock(lockKey, requestId);
        }

    }

    /**
     * 初始化商品库存
     * @param productId 商品ID
     * @param stock 库存
     */
    public void initInventory(Long productId, Integer stock) {
        String inventoryKey = "inventory:product:" + productId;
        redisTemplate.opsForValue().set(inventoryKey, String.valueOf(stock));
        log.info("初始化库存: productId={}, stock={}", productId, stock);
    }

    /**
     * 查询库存
     * @param productId 商品ID
     * @return 库存数量
     */
    public Integer getInventory(Long productId) {
        String inventoryKey = "inventory:product:" + productId;
        String stock = redisTemplate.opsForValue().get(inventoryKey);
        return stock != null ? Integer.parseInt(stock) : 0;
    }
}
