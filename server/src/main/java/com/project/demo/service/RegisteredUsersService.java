package com.project.demo.service;

import com.project.demo.entity.RegisteredUsers;
import com.project.demo.service.base.BaseService;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 注册用户 Service（阶段 1 性能优化）
 * 前台用户信息查询，缓存 10 分钟
 */
@Service
public class RegisteredUsersService extends BaseService<RegisteredUsers> {

    /**
     * 按 ID 查询注册用户
     */
    @Cacheable(value = "registered", key = "'id:' + #id")
    public RegisteredUsers findById(Integer id) {
        Map<String, String> query = new HashMap<>();
        query.put("registered_users_id", String.valueOf(id));
        List list = select(query, new HashMap<>()).getResultList();
        return list.isEmpty() ? null : (RegisteredUsers) list.get(0);
    }

    /**
     * 按用户名查询
     */
    @Cacheable(value = "registered", key = "'username:' + #username")
    public RegisteredUsers findByUsername(String username) {
        Map<String, String> query = new HashMap<>();
        query.put("username", username);
        List list = select(query, new HashMap<>()).getResultList();
        return list.isEmpty() ? null : (RegisteredUsers) list.get(0);
    }

    /**
     * 按手机号查询
     */
    @Cacheable(value = "registered", key = "'phone:' + #phone")
    public RegisteredUsers findByPhone(String phone) {
        Map<String, String> query = new HashMap<>();
        query.put("phone", phone);
        List list = select(query, new HashMap<>()).getResultList();
        return list.isEmpty() ? null : (RegisteredUsers) list.get(0);
    }

    /**
     * 清除缓存
     */
    @CacheEvict(value = "registered", allEntries = true)
    public void clearRegisteredCache() {
    }
}
