package com.project.demo.service;

import com.project.demo.entity.Collect;
import com.project.demo.service.base.BaseService;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 收藏 Service（阶段 1 性能优化）
 * 收藏列表查询，缓存 5 分钟
 */
@Service
public class CollectService extends BaseService<Collect> {

    /**
     * 按用户 ID 查询其收藏
     */
    @Cacheable(value = "collect", key = "'uid:' + #userId")
    public List findByUserId(Integer userId) {
        Map<String, String> query = new HashMap<>();
        query.put("user_id", String.valueOf(userId));
        return select(query, new HashMap<>()).getResultList();
    }

    /**
     * 按关联表 ID 查询
     */
    @Cacheable(value = "collect", key = "'tid:' + #tableId")
    public List findByTableId(Integer tableId) {
        Map<String, String> query = new HashMap<>();
        query.put("table_id", String.valueOf(tableId));
        return select(query, new HashMap<>()).getResultList();
    }

    /**
     * 清除缓存
     */
    @CacheEvict(value = "collect", allEntries = true)
    public void clearCollectCache() {
    }
}
