package com.hmdp.utils;

import cn.hutool.core.lang.UUID;
import org.springframework.core.io.ClassPathResource;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.data.redis.core.script.RedisScript;

import java.util.Collections;
import java.util.concurrent.TimeUnit;

public class SimpleRedisLock implements ILock{
    
    private String name;
    private RedisUtil redisUtil;
    public SimpleRedisLock(String name, RedisUtil redisUtil) {
        this.name = name;
        this.redisUtil=redisUtil;
    }
    
    private static final String KEY_PREFIX="lock:";
    private static final String ID_PREFIX= UUID.randomUUID().toString(true)+"-";
    private static final DefaultRedisScript<Long> UNLOCK_SCRIPT;
    static {
        UNLOCK_SCRIPT=new DefaultRedisScript<>();
        UNLOCK_SCRIPT.setLocation(new ClassPathResource("unlock.lua"));
        UNLOCK_SCRIPT.setResultType(Long.class);
    }
    
    @Override
    public boolean tryLock(long timeoutSec) {
        //获取线程表示
        String threadId = ID_PREFIX+Thread.currentThread().getId();
        // 获取锁
        Boolean success = redisUtil.redis.opsForValue().setIfAbsent(KEY_PREFIX + name, threadId, timeoutSec, TimeUnit.MINUTES);
        return Boolean.TRUE.equals(success);
    }
    
    @Override
    public void unlock() {
        //调用lua脚本
        redisUtil.redis.execute(
                UNLOCK_SCRIPT,
                Collections.singletonList(KEY_PREFIX+name)
                ,ID_PREFIX+Thread.currentThread().getId());
    }
    
    /*    @Override
    public void unlock() {
        //获取线程标示
        String threadId = ID_PREFIX+Thread.currentThread().getId();
        //获取锁中的标示
        String id = redisUtil.redis.opsForValue().get(KEY_PREFIX + name);
        if (threadId.equals(id)){
            redisUtil.redis.opsForValue().get(KEY_PREFIX + name);
        }
        // 释放锁
        redisUtil.redis.delete(KEY_PREFIX + name);
    }*/
}
