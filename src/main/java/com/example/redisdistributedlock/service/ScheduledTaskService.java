package com.example.redisdistributedlock.service;

import com.example.redisdistributedlock.lock.annotation.RedisLock;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * 定时任务服务
 * 演示多实例部署时只允许一个实例执行定时任务
 @author lk
 @create 2026/02/08-21:14
 */
@Slf4j
@Service
public class ScheduledTaskService {

    /**
     * 数据同步任务
     * 多实例部署时，只有一个实例能执行
     */
    @RedisLock(key = "scheduled:task:sync-data", expireTime = 60, waitTime = -1, failMessage = "其他实例正在执行同步任务")
    public void syncData() {
        String now = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
        log.info("[{}] 开始执行数据同步任务...", now);

        try {
            //模拟任务执行
            Thread.sleep(5000);
            log.info("[{}] 数据同步任务执行完成", now);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            log.error("任务执行被中断", e);
        }
    }

    /**
     * 报表生成任务
     */
    @RedisLock(key = "scheduled:task:generate-report", expireTime = 120, waitTime = -1, failMessage = "报表正在生成中")
    public void generateReport() {
        String now = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
        log.info("[{}] 开始生成报表...", now);

        try {
            Thread.sleep(3000);
            log.info("[{}] 报表生成完成", now);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            log.error("报表生成被中断", e);
        }
    }
}
