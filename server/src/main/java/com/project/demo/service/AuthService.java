package com.project.demo.service;

import com.project.demo.entity.Auth;
import com.project.demo.service.base.BaseService;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 权限 Service（阶段 1 性能优化）
 * 权限信息变化少，缓存 1 小时
 */
@Service
public class AuthService extends BaseService<Auth> {

    /**
     * 按 ID 查询权限
     */
    @Cacheable(value = "auth", key = "'id:' + #id")
    public Auth findById(Integer id) {
        Map<String, String> query = new HashMap<>();
        query.put("auth_id", String.valueOf(id));
        List list = select(query, new HashMap<>()).getResultList();
        return list.isEmpty() ? null : (Auth) list.get(0);
    }

    /**
     * 按用户组 ID 查询其所有权限
     */
    @Cacheable(value = "auth", key = "'gid:' + #userGroupId")
    public List findByUserGroupId(Integer userGroupId) {
        Map<String, String> query = new HashMap<>();
        query.put("user_group_id", String.valueOf(userGroupId));
        return select(query, new HashMap<>()).getResultList();
    }

    /**
     * 清除缓存
     */
    @CacheEvict(value = "auth", allEntries = true)
    public void clearAuthCache() {
    }
}
