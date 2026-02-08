package com.example.redisdistributedlock.aspect;

import com.example.redisdistributedlock.lock.DistributedLock;
import com.example.redisdistributedlock.lock.annotation.RedisLock;
import com.example.redisdistributedlock.model.LockResult;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.DefaultParameterNameDiscoverer;
import org.springframework.expression.EvaluationContext;
import org.springframework.expression.Expression;
import org.springframework.expression.spel.standard.SpelExpressionParser;
import org.springframework.expression.spel.support.StandardEvaluationContext;
import org.springframework.stereotype.Component;

import java.lang.reflect.Method;
import java.util.UUID;

/**
 * Redis分布式锁的AOP切面
 @author lk
 @create 2026/02/08-21:13
 */
@Slf4j
@Aspect
@Component
public class RedisLockAspect {

    @Autowired
    private DistributedLock distributedLock;

    @Value("${redis.lock.lock-prefix:distributed:lock:}")
    private String lockPrefix;

    private final SpelExpressionParser parser = new SpelExpressionParser();
    private final DefaultParameterNameDiscoverer discoverer = new DefaultParameterNameDiscoverer();

    @Around("@annotation(com.example.redisdistributedlock.lock.annotation.RedisLock)")
    public Object around(ProceedingJoinPoint joinPoint) throws Throwable {
        MethodSignature signature = (MethodSignature) joinPoint.getSignature();
        Method method = signature.getMethod();
        RedisLock redisLock = method.getAnnotation(RedisLock.class);

        //解析锁的Key (支持SpEL表达式)
        String lockKey = lockPrefix + parseKey(redisLock.key(), method, joinPoint.getArgs());
        String requestId = UUID.randomUUID().toString();

        log.info("尝试获取分布式锁: lockKey={}, requestId={}", lockKey, requestId);

        boolean locked = false;
        try {
            //尝试获取锁
            if (redisLock.waitTime() > 0) {
                locked = distributedLock.tryLock(lockKey, requestId, redisLock.expireTime(), redisLock.waitTime());
            } else {
                locked = distributedLock.tryLock(lockKey, requestId, redisLock.expireTime());
            }

            if (!locked) {
                log.warn("获取分布式锁失败: lockKey={}", lockKey);
                //返回失败结果
                return LockResult.builder()
                        .success(false)
                        .lockKey(lockKey)
                        .message(redisLock.failMessage())
                        .timestamp(System.currentTimeMillis())
                        .build();
            }
            //执行业务方法
            log.info("成功获取锁，执行业务逻辑: lockKey={}", lockKey);
            return joinPoint.proceed();
        } finally {
            //释放锁
            if (locked) {
                boolean unlocked = distributedLock.unlock(lockKey, requestId);
                log.info("释放分布式锁: lockKey={}, unlocked={}", lockKey, unlocked);
            }
        }
    }

    /**
     * 解析SpEL表达式
     */
    private String parseKey(String key, Method method, Object[] args) {
        if (!key.contains("#")) {
            return key;
        }

        //获取参数名称
        String[] parameterNames = discoverer.getParameterNames(method);
        if (parameterNames == null) {
            return key;
        }

        //创建SpEL上下文
        EvaluationContext context = new StandardEvaluationContext();
        for (int i = 0; i < parameterNames.length; i++) {
            context.setVariable(parameterNames[i], args[i]);
        }

        //解析表达式
        Expression expression = parser.parseExpression(key);
        return expression.getValue(context, String.class);
    }
}
