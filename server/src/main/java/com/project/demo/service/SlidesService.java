package com.project.demo.service;

import com.project.demo.entity.Slides;
import com.project.demo.service.base.BaseService;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 轮播图 Service（阶段 1 性能优化）
 * 轮播图很少变化，缓存 1 小时
 */
@Service
public class SlidesService extends BaseService<Slides> {

    /**
     * 按 ID 查询轮播图
     */
    @Cacheable(value = "slides", key = "'id:' + #id")
    public Slides findById(Integer id) {
        Map<String, String> query = new HashMap<>();
        query.put("slides_id", String.valueOf(id));
        List list = select(query, new HashMap<>()).getResultList();
        return list.isEmpty() ? null : (Slides) list.get(0);
    }

    /**
     * 按状态查询（首页轮播用）
     */
    @Cacheable(value = "slides", key = "'state:' + #state")
    public List findByState(Integer state) {
        Map<String, String> query = new HashMap<>();
        query.put("state", String.valueOf(state));
        return select(query, new HashMap<>()).getResultList();
    }

    /**
     * 清除缓存
     */
    @CacheEvict(value = "slides", allEntries = true)
    public void clearSlidesCache() {
    }
}
