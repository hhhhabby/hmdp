package com.hmdp.service.impl;

import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONUtil;
import com.hmdp.dto.Result;
import com.hmdp.entity.Shop;
import com.hmdp.mapper.ShopMapper;
import com.hmdp.service.IShopService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;

import static com.hmdp.utils.RedisConstants.CACHE_SHOP_KEY;

/**
 * <p>
 * 服务实现类
 * </p>
 *
 * @author 虎哥
 * @since 2021-12-22
 */
@Service
public class ShopServiceImpl extends ServiceImpl<ShopMapper, Shop> implements IShopService {
    @Resource
    private StringRedisTemplate stringredisTemplate;


    @Override
    public Result queryById(Long id) {
        String key =CACHE_SHOP_KEY+ id;
        //1.写入缓存查询缓存
        String shopJson = stringredisTemplate.opsForValue().get(key);

        //1.2缓存中存在
        if (StrUtil.isNotBlank(shopJson)) {
            return Result.ok(shopJson);
        }
        //2.缓存中不存在，进入数据库再次查询
        Shop shop = getById(id);
        //2.1查询不到
        if (shop == null) {
            return Result.fail("店铺不存在");
        }
        // 2.2查询到了缓存中写入
        stringredisTemplate.opsForValue().set(key, JSONUtil.toJsonStr(shop));
        return Result.ok(shop);
    }
}
