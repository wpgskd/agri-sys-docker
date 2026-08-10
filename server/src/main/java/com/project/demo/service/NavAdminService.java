package com.project.demo.service;

import com.project.demo.entity.NavAdmin;
import com.project.demo.service.base.BaseService;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 后台导航 Service（阶段 1 性能优化）
 * 后台导航菜单，缓存 1 小时
 */
@Service
public class NavAdminService extends BaseService<NavAdmin> {

    /**
     * 按 ID 查询后台导航
     */
    @Cacheable(value = "navAdmin", key = "'id:' + #id")
    public NavAdmin findById(Integer id) {
        Map<String, String> query = new HashMap<>();
        query.put("nav_admin_id", String.valueOf(id));
        List list = select(query, new HashMap<>()).getResultList();
        return list.isEmpty() ? null : (NavAdmin) list.get(0);
    }

    /**
     * 按状态查询（启用的导航菜单）
     */
    @Cacheable(value = "navAdmin", key = "'state:' + #state")
    public List findByState(Integer state) {
        Map<String, String> query = new HashMap<>();
        query.put("state", String.valueOf(state));
        return select(query, new HashMap<>()).getResultList();
    }

    /**
     * 清除缓存
     */
    @CacheEvict(value = "navAdmin", allEntries = true)
    public void clearNavAdminCache() {
    }
}
