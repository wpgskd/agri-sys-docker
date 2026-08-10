package com.project.demo.service;

import com.project.demo.entity.CommodityCenter;
import com.project.demo.service.base.BaseService;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 商品中心 Service（阶段 1 性能优化）
 * 商品查询是系统最高频操作，必须加缓存
 * 缓存策略：商品信息 10 分钟过期
 */
@Service
public class CommodityCenterService extends BaseService<CommodityCenter> {

    /**
     * 按 ID 查询商品（最高频）
     */
    @Cacheable(value = "commodity", key = "'id:' + #id")
    public CommodityCenter findById(Integer id) {
        Map<String, String> query = new HashMap<>();
        query.put("commodity_id", String.valueOf(id));
        List list = select(query, new HashMap<>()).getResultList();
        return list.isEmpty() ? null : (CommodityCenter) list.get(0);
    }

    /**
     * 按用户 ID 查询其所有商品
     */
    @Cacheable(value = "commodity", key = "'uid:' + #userId")
    public List findByUserId(Integer userId) {
        Map<String, String> query = new HashMap<>();
        query.put("user_id", String.valueOf(userId));
        return select(query, new HashMap<>()).getResultList();
    }

    /**
     * 按分类 ID 查询商品
     */
    @Cacheable(value = "commodity", key = "'cid:' + #classificationId")
    public List findByClassificationId(Integer classificationId) {
        Map<String, String> query = new HashMap<>();
        query.put("classification_id", String.valueOf(classificationId));
        return select(query, new HashMap<>()).getResultList();
    }

    /**
     * 清除商品缓存
     */
    @CacheEvict(value = "commodity", allEntries = true)
    public void clearCommodityCache() {
    }
}
