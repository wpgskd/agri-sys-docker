package com.project.demo.service;

import com.project.demo.entity.CommodityClassification;
import com.project.demo.service.base.BaseService;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 商品分类 Service（阶段 1 性能优化）
 * 分类信息很少变化，缓存 30 分钟
 */
@Service
public class CommodityClassificationService extends BaseService<CommodityClassification> {

    /**
     * 按 ID 查询分类
     */
    @Cacheable(value = "classification", key = "'id:' + #id")
    public CommodityClassification findById(Integer id) {
        Map<String, String> query = new HashMap<>();
        query.put("classification_id", String.valueOf(id));
        List list = select(query, new HashMap<>()).getResultList();
        return list.isEmpty() ? null : (CommodityClassification) list.get(0);
    }

    /**
     * 按父分类 ID 查询子分类
     */
    @Cacheable(value = "classification", key = "'pid:' + #parentId")
    public List findByParentId(Integer parentId) {
        Map<String, String> query = new HashMap<>();
        query.put("parent_id", String.valueOf(parentId));
        return select(query, new HashMap<>()).getResultList();
    }

    /**
     * 清除分类缓存
     */
    @CacheEvict(value = "classification", allEntries = true)
    public void clearClassificationCache() {
    }
}
