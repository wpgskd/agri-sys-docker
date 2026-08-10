package com.project.demo.service;

import com.project.demo.entity.UserGroup;
import com.project.demo.service.base.BaseService;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 用户组 Service（阶段 1 性能优化）
 * 用户组信息变化少，缓存 30 分钟
 */
@Service
public class UserGroupService extends BaseService<UserGroup> {

    /**
     * 按名称查询用户组
     */
    @Cacheable(value = "userGroup", key = "'name:' + #name")
    public UserGroup findByName(String name) {
        Map<String, String> query = new HashMap<>();
        query.put("name", name);
        List list = select(query, new HashMap<>()).getResultList();
        return list.isEmpty() ? null : (UserGroup) list.get(0);
    }

    /**
     * 清除用户组缓存
     */
    @CacheEvict(value = "userGroup", allEntries = true)
    public void clearUserGroupCache() {
    }
}
