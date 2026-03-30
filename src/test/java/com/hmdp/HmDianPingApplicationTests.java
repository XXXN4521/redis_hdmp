package com.hmdp;

import com.hmdp.entity.Shop;
import com.hmdp.service.impl.ShopServiceImpl;
import com.hmdp.utils.CacheClient;
import com.hmdp.utils.RedisIdWorker;
import com.hmdp.utils.RedisUtil;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.geo.Point;
import org.springframework.data.redis.connection.RedisGeoCommands;
import org.springframework.data.redis.domain.geo.GeoLocation;
import org.springframework.web.bind.annotation.PostMapping;

import java.util.*;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

import static com.hmdp.utils.RedisConstants.CACHE_SHOP_KEY;
import static com.hmdp.utils.RedisConstants.SHOP_GEO_KEY;

@SpringBootTest
class HmDianPingApplicationTests {
//
//    @Autowired
//    private CacheClient cacheClient;
//
//
//    @Autowired
//    private ShopServiceImpl shopService;
//
//    @Autowired
//    private RedisIdWorker redisIdWorker;
//
//    @Autowired
//    private RedisUtil redisUtil;
//
//    private ExecutorService es = Executors.newFixedThreadPool(500);
//
//    @Test
//    void testIdWorker() throws InterruptedException {
//        CountDownLatch latch = new CountDownLatch(300);
//        Runnable task = () -> {//lamada表达式
//            for (int i = 0; i < 100; i++) {
//                long id = redisIdWorker.nextId("order");
//                System.out.println("id = " + id);
//            }
//            latch.countDown();
//        };
//        long begin = System.currentTimeMillis();
//        for (int i = 0; i < 300; i++) {
//            es.submit(task);
//        }
//        latch.await();
//        long end = System.currentTimeMillis();
//        System.out.println("time = " + (end - begin));
//    }
//
//    @Test
//    void testSaveShop() throws InterruptedException {
//        Shop shop = shopService.getById(1L);
//        cacheClient.setWithLogicalExpire(CACHE_SHOP_KEY + 1L, shop, 10L, TimeUnit.SECONDS);
//    }
//
//    @Test
//    void loadShopData() {
//        //1.查询店铺信息
//        List<Shop> list = shopService.list();
//        //2.把店铺分组，按照typeId分组，typeId一致的放到一个集合
//        //Map<Long ,List<Shop >> map = new HashMap <> ();
//        Map<Long, List<Shop>> map = list.stream().collect(Collectors.groupingBy(shop -> shop.getTypeId()));//Stream流会自动按照typeId分组
//        //3.分批完成写入Redis
//        for (Map.Entry<Long, List<Shop>> entry : map.entrySet()) {
//            //3.1获取类型id
//            Long typeId = entry.getKey();
//            String key = SHOP_GEO_KEY + typeId;
//            //3.2获取同类型的店铺的集合
//            List<Shop> value = entry.getValue();
//            //店铺的集合转换成location的集合
//            List<RedisGeoCommands.GeoLocation<String>> locations = new ArrayList<>(value.size());
//            //3.3写入Redis GEOADD key 经度 维度 memeber
//            for (Shop shop : value) {
//                //Long add = redisUtil.redis.opsForGeo().add(SHOP_GEO_KEY + typeId, new Point(shop.getX(), shop.getY()), shop.getId().toString());
//                locations.add(new RedisGeoCommands.GeoLocation<>(
//                        shop.getId().toString(),
//                        new Point(shop.getX(), shop.getY())));
//            }
//            redisUtil.redis.opsForGeo().add(key, locations);
//        }
//    }
//
//    //@Test
//    //void testHyperLogLog() {
//    //    String[] values = new String[1000];
//    //    int j = 0;
//    //    for (int i = 0; i < 1000000; i++) {
//    //        j = i % 1000;
//    //        values[i] = "user_" + i;
//    //        if (j == 999) {
//    //            //发送到redis
//    //            redisUtil.redis.opsForHyperLogLog().add("hl2", values);
//    //        }
//    //    }
//    //    //统计数量
//    //    Long count = redisUtil.redis.opsForHyperLogLog().size("hl2");
//    //    System.out.println("count="+count);
//    //}
//    @Test
//    void testHyperLogLog() {
//        String[] values = new String[1000];
//        int j = 0;
//        for (int i = 0; i < 1000000; i++) {
//            values[j] = "user_" + i; // 使用j作为索引
//            j++;
//            if (j == 1000) { // 当收集了1000个元素后
//                //发送到redis
//                redisUtil.redis.opsForHyperLogLog().add("hl2", values);
//                j = 0; // 重置计数器
//            }
//        }
//        // 对于最后不足1000个元素的情况，进行处理
//        if (j > 0) {
//            redisUtil.redis.opsForHyperLogLog().add("hl2", Arrays.copyOfRange(values, 0, j));
//        }
//
//        //统计数量
//        Long count = redisUtil.redis.opsForHyperLogLog().size("hl2");
//        System.out.println("count=" + count);
//    }


}
