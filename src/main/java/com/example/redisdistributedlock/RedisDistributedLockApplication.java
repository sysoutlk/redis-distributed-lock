package com.example.redisdistributedlock;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class RedisDistributedLockApplication {

    public static void main(String[] args) {
        SpringApplication.run(RedisDistributedLockApplication.class, args);
        System.out.println("\n=============================================");
        System.out.println("  Redis 分布式锁应用已启动");
        System.out.println("  访问: http://localhost:9002");
        System.out.println("===============================================\n");
    }

}
