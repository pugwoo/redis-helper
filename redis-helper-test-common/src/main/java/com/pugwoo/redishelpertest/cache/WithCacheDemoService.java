package com.pugwoo.redishelpertest.cache;

import com.pugwoo.wooutils.cache.HiSpeedCache;

import java.text.SimpleDateFormat;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 这里测试的接口都sleep 3秒，故意制造比较慢的
 */
public class WithCacheDemoService {

    private AtomicInteger getSomething = new AtomicInteger(0);

    public String getSomething(int sleepSecond) throws Exception {
        getSomething.incrementAndGet();
        Thread.sleep(sleepSecond * 1000L);
        return "hello";
    }

    public Integer getSomethingCount() {
        return getSomething.get();
    }

    //////////////////////////////////////

    private AtomicInteger getSomethingWithCache = new AtomicInteger(0);

    @HiSpeedCache(expireSecond = 1, continueFetchSecond = 10, cloneReturn = false, cacheNullValue = true)
    public String getSomethingWithCache() throws Exception {
        getSomethingWithCache.incrementAndGet();
        Thread.sleep(3000);
        SimpleDateFormat df = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        System.out.println("String getSomethingWithCache is executed @ " + df.format(new Date()));
        return null; // 测试缓存null值
    }
    
    @HiSpeedCache(expireSecond = 4, continueFetchSecond = 10,
            useRedis = true, cacheRedisDataMillisecond = 300, cloneReturn = false, cacheNullValue = true)
    public String getSomethingWithCache2() throws Exception {
        SimpleDateFormat df = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        System.out.println("String getSomethingWithCache is start    @ " + df.format(new Date()));
        getSomethingWithCache.incrementAndGet();
        Thread.sleep(3000);
        System.out.println("String getSomethingWithCache is executed @ " + df.format(new Date()));
        return null;
    }
    
    @HiSpeedCache(expireSecond = 1, continueFetchSecond = 10, cacheNullValue = false, cloneReturn = false)
    public String getSomethingWithNotCacheNullValue() throws Exception {
        getSomethingWithCache.incrementAndGet();
        Thread.sleep(3000);
        SimpleDateFormat df = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        System.out.println("String getSomethingWithCache is executed @ " + df.format(new Date()));
        return null; // 测试不缓存null值
    }

    public Integer getSomethingWithCacheCount() {
        return getSomethingWithCache.get();
    }

    public void resetSomethingWithCacheCount() {
        getSomethingWithCache.set(0);
    }


    /////////////////////////////////////

    @HiSpeedCache(continueFetchSecond = 10, cloneReturn = true, keyScript = "args[0]", cacheNullValue = true)
    public Date getSomethingWithCacheCloneReturn(String name) throws Exception {
        Thread.sleep(3000);
        return new Date();
    }

    @HiSpeedCache(continueFetchSecond = 10, useRedis = true, cacheRedisDataMillisecond = 100,
      cloneReturn = false, cacheNullValue = true) // 测试极端情况下，只缓存1毫秒，qps能达到8万
    public List<Date> getSomethingWithRedis() throws Exception {
        Thread.sleep(3000);
        List<Date> result = new ArrayList<>();
        result.add(new Date());
        result.add(new Date());

        return result;
    }

    // 支持克隆情况下的泛型
    @HiSpeedCache(continueFetchSecond = 10, cloneReturn = true, cacheNullValue = true)
    public List<Date> getSomeDateWithCache() throws Exception {
        Thread.sleep(3000);
        List<Date> dates = new ArrayList<>();
        dates.add(new Date());
        dates.add(new Date());
        dates.add(new Date());
        return dates;
    }

    // 支持克隆情况下的泛型
    @HiSpeedCache(continueFetchSecond = 10, cloneReturn = true, cacheNullValue = true)
    public Map<String, Date> getSomeDateWithCache2() throws Exception {
        Thread.sleep(3000);
        Map<String, Date> map = new HashMap<>();
        map.put("11", new Date());
        map.put("22", new Date());
        map.put("33", new Date());
        return map;
    }

    // 用于测试超时时间是否准时
    @HiSpeedCache(expireSecond = 1, cloneReturn = false, cacheNullValue = true)
    public String getRandomString() {
        return UUID.randomUUID().toString();
    }

    // 有参数，但是keyScript为空，应该打印出log告警
    @HiSpeedCache(expireSecond = 10, keyScript = "", cacheNullValue = true)
    public String withParam(String param) {
        return param;
    }


    // cacheCondition测试
    @HiSpeedCache(expireSecond = 10, cacheConditionScript = "'pugwoo'.equals(args[0])",
            keyScript = "args[0]", cacheNullValue = true)
    public String getSomethingWithCacheCondition(String name) throws Exception {
        Thread.sleep(1000);
        return "hello";
    }

    // cacheCondition根据返回值判断是否缓存测试，返回值为参数本身，只缓存以ok开头的返回值
    @HiSpeedCache(expireSecond = 10, cacheConditionScript = "ret != null && ret.startsWith('ok')",
            keyScript = "args[0]", cacheNullValue = true)
    public String getSomethingWithRetCacheCondition(String name) throws Exception {
        Thread.sleep(1000);
        return name;
    }

    // 一个可以控制抛出异常的方法
    @HiSpeedCache(continueFetchSecond = 30)
    public String getSomethingWithException(boolean isThrow) throws Exception {
        if (isThrow) {
            throw new Exception("getSomethingWithException");
        }
        Thread.sleep(3000); // 睡眠放在抛异常后面，配合测试
        return "ok";
    }

    //////////////////////////////////////
    // cacheRebuildWaitMs 测试相关方法

    private AtomicInteger cacheRebuildWaitMsCallCount = new AtomicInteger(0);
    private AtomicInteger leaderFailureFirstCall = new AtomicInteger(0);

    // 测试 cacheRebuildWaitMs > 0 的情况，follower等待leader的结果
    @HiSpeedCache(expireSecond = 10, cacheRebuildWaitMs = 2000, cloneReturn = false)
    public String getSlowDataWithWait() throws Exception {
        cacheRebuildWaitMsCallCount.incrementAndGet();
        Thread.sleep(1000); // 睡眠1秒，模拟慢查询
        return "result-" + System.currentTimeMillis();
    }

    // 测试 cacheRebuildWaitMs = 0 的情况，follower不等待直接调用
    @HiSpeedCache(expireSecond = 10, cacheRebuildWaitMs = 0, cloneReturn = false)
    public String getSlowDataWithoutWait() throws Exception {
        cacheRebuildWaitMsCallCount.incrementAndGet();
        Thread.sleep(1000); // 睡眠1秒，模拟慢查询
        return "result-" + System.currentTimeMillis();
    }

    // 测试 cacheRebuildWaitMs 超时的情况
    @HiSpeedCache(expireSecond = 10, cacheRebuildWaitMs = 500, cloneReturn = false)
    public String getVerySlowDataWithShortWait() throws Exception {
        cacheRebuildWaitMsCallCount.incrementAndGet();
        Thread.sleep(2000); // 睡眠2秒，超过等待时间500ms
        return "result-" + System.currentTimeMillis();
    }

    // 测试 leader 调用失败的情况 - 第一次调用失败，后续调用成功
    @HiSpeedCache(expireSecond = 10, cacheRebuildWaitMs = 2000, cloneReturn = false)
    public String getDataWithLeaderFailure() throws Exception {
        int callNumber = leaderFailureFirstCall.incrementAndGet();
        cacheRebuildWaitMsCallCount.incrementAndGet();
        Thread.sleep(500);
        // 第一次调用失败，后续调用成功
        if (callNumber == 1) {
            throw new RuntimeException("Leader call failed");
        }
        return "result-" + System.currentTimeMillis();
    }

    // 测试 useRedis且不缓存到本地时，并发等待leader结果的调用方不共享同一个返回对象
    @HiSpeedCache(expireSecond = 10, useRedis = true, keyScript = "args[0]", cacheRebuildWaitMs = 3000)
    public List<String> getRedisDataWithWait(String key) throws Exception {
        cacheRebuildWaitMsCallCount.incrementAndGet();
        Thread.sleep(1000);
        List<String> result = new ArrayList<>();
        result.add(key);
        return result;
    }

    public Integer getCacheRebuildWaitMsCallCount() {
        return cacheRebuildWaitMsCallCount.get();
    }

    public void resetCacheRebuildWaitMsCallCount() {
        cacheRebuildWaitMsCallCount.set(0);
    }

    public void resetLeaderFailureFirstCall() {
        leaderFailureFirstCall.set(0);
    }

}
