package com.project.demo.service;

import com.project.demo.entity.SalesData;
import com.project.demo.service.base.BaseService;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 销售数据 Service（阶段 1 性能优化）
 * 销售数据查询，缓存 10 分钟
 */
@Service
public class SalesDataService extends BaseService<SalesData> {

    /**
     * 按 ID 查询销售记录
     */
    @Cacheable(value = "salesData", key = "'id:' + #id")
    public SalesData findById(Integer id) {
        Map<String, String> query = new HashMap<>();
        query.put("sales_data_id", String.valueOf(id));
        List list = select(query, new HashMap<>()).getResultList();
        return list.isEmpty() ? null : (SalesData) list.get(0);
    }

    /**
     * 按用户 ID 查询其销售记录
     */
    @Cacheable(value = "salesData", key = "'uid:' + #userId")
    public List findByUserId(Integer userId) {
        Map<String, String> query = new HashMap<>();
        query.put("user_id", String.valueOf(userId));
        return select(query, new HashMap<>()).getResultList();
    }

    /**
     * 清除缓存
     */
    @CacheEvict(value = "salesData", allEntries = true)
    public void clearSalesDataCache() {
    }
}
