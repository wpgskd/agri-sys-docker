package com.project.demo.service;

import com.project.demo.entity.OrderManagement;
import com.project.demo.service.base.BaseService;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 订单管理 Service（阶段 1 性能优化）
 * 订单查询频繁，缓存 5 分钟
 * 注意：订单状态变更时需清除缓存
 */
@Service
public class OrderManagementService extends BaseService<OrderManagement> {

    /**
     * 按 ID 查询订单
     */
    @Cacheable(value = "order", key = "'id:' + #id")
    public OrderManagement findById(Integer id) {
        Map<String, String> query = new HashMap<>();
        query.put("order_id", String.valueOf(id));
        List list = select(query, new HashMap<>()).getResultList();
        return list.isEmpty() ? null : (OrderManagement) list.get(0);
    }

    /**
     * 按用户 ID 查询订单
     */
    @Cacheable(value = "order", key = "'uid:' + #userId")
    public List findByUserId(Integer userId) {
        Map<String, String> query = new HashMap<>();
        query.put("user_id", String.valueOf(userId));
        return select(query, new HashMap<>()).getResultList();
    }

    /**
     * 按订单号查询
     */
    @Cacheable(value = "order", key = "'no:' + #orderNumber")
    public OrderManagement findByOrderNumber(String orderNumber) {
        Map<String, String> query = new HashMap<>();
        query.put("order_number", orderNumber);
        List list = select(query, new HashMap<>()).getResultList();
        return list.isEmpty() ? null : (OrderManagement) list.get(0);
    }

    /**
     * 清除订单缓存
     */
    @CacheEvict(value = "order", allEntries = true)
    public void clearOrderCache() {
    }
}
