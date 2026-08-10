package com.project.demo.service;

import com.project.demo.entity.User;
import com.project.demo.service.base.BaseService;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 用户 Service（阶段 1 性能优化：高频查询加缓存）
 */
@Service
public class UserService extends BaseService<User> {

    /**
     * 按用户名查询（登录高频）
     * 缓存 5 分钟
     */
    @Cacheable(value = "user", key = "'username:' + #username")
    public User findByUsername(String username) {
        Map<String, String> query = new HashMap<>();
        query.put("username", username);
        List list = select(query, new HashMap<>()).getResultList();
        return list.isEmpty() ? null : (User) list.get(0);
    }

    /**
     * 按手机号查询
     */
    @Cacheable(value = "user", key = "'phone:' + #phone")
    public User findByPhone(String phone) {
        Map<String, String> query = new HashMap<>();
        query.put("phone", phone);
        List list = select(query, new HashMap<>()).getResultList();
        return list.isEmpty() ? null : (User) list.get(0);
    }

    /**
     * 按邮箱查询
     */
    @Cacheable(value = "user", key = "'email:' + #email")
    public User findByEmail(String email) {
        Map<String, String> query = new HashMap<>();
        query.put("email", email);
        List list = select(query, new HashMap<>()).getResultList();
        return list.isEmpty() ? null : (User) list.get(0);
    }

    /**
     * 按 userId 查询
     */
    @Cacheable(value = "user", key = "'uid:' + #userId")
    public User findByUserId(Integer userId) {
        Map<String, String> query = new HashMap<>();
        query.put("user_id", String.valueOf(userId));
        List list = select(query, new HashMap<>()).getResultList();
        return list.isEmpty() ? null : (User) list.get(0);
    }

    /**
     * 清除用户缓存（用户信息变更时调用）
     */
    @CacheEvict(value = "user", allEntries = true)
    public void clearUserCache() {
    }
}
