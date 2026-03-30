package com.hmdp.service.impl;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONUtil;
import com.hmdp.dto.Result;
import com.hmdp.entity.ShopType;
import com.hmdp.mapper.ShopTypeMapper;
import com.hmdp.service.IShopTypeService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.hmdp.utils.RedisUtil;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

import static com.hmdp.utils.RedisConstants.*;

/**
 * <p>
 *  服务实现类
 * </p>
 *
 * @author 虎哥
 * @since 2021-12-22
 */
@Service
public class ShopTypeServiceImpl extends ServiceImpl<ShopTypeMapper, ShopType> implements IShopTypeService {
    @Override
    public Result queryShopType() {
        String key=CACHE_SHOPTYPE_KEY;
        //1.从redis查询店铺类型缓存
        List<String>  typeJson= RedisUtil.redis.opsForList().range(key,0,-1);
        //将string类型转换为list类型
        
        //2.判断是否存在
        if(CollectionUtil.isNotEmpty(typeJson)){
            //2.0如果未空对象(防止缓存穿透时存入的空对象)
            if(StrUtil.isBlank(typeJson.get(0))){
                return Result.fail("店铺类型不存在");
            }
            //2.1命中则转换List<String>->List<ShopType>并返回
            List<ShopType> typeList=new ArrayList<>();
            for(String jsonString:typeJson){
                ShopType shopType=JSONUtil.toBean(jsonString,ShopType.class);
                typeList.add(shopType);
            }
            return Result.ok(typeList);
        }
        //3.未命中，查询数据库
        List<ShopType> typeList=query().orderByAsc("sort").list();
        //3.1.数据库中不存在
        if(CollectionUtil.isEmpty(typeList)){
            //添加空对象到redis，解决缓存穿透
            RedisUtil.redis.opsForList().rightPushAll(key,CollectionUtil.newArrayList(""));
            RedisUtil.redis.expire(key,CACHE_NULL_TTL, TimeUnit.MINUTES);
            //返回错误
            return Result.fail("店铺类型不存在");
        }
        //3.2数据库中存在，转换未List<ShopType>->List<String>类型
        List<String> shopTypeList=new ArrayList<>();
        for(ShopType shopType:typeList){
            String jsonStr=JSONUtil.toJsonStr(shopType);
            shopTypeList.add(jsonStr);
        }
        //4.写入redis缓存，有顺序只能RPUSH
        RedisUtil.redis.opsForList().rightPushAll(key,shopTypeList);
        return Result.ok(shopTypeList);
    }
}
