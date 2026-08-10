package com.project.demo.service;

import com.project.demo.entity.AccessToken;
import com.project.demo.service.base.BaseService;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 临时访问牌 Service（阶段 1 性能优化）
 * Token 验证最高频（每个请求），强烈建议缓存
 * 注意：LoginInterceptor 已实现手动缓存，本类作为兜底
 */
@Service
public class AccessTokenService extends BaseService<AccessToken> {

    /**
     * 按 token 查询（最高频）
     */
    @Cacheable(value = "accessToken", key = "'tk:' + #token")
    public AccessToken findByToken(String token) {
        Map<String, String> query = new HashMap<>();
        query.put("token", token);
        List list = select(query, new HashMap<>()).getResultList();
        return list.isEmpty() ? null : (AccessToken) list.get(0);
    }

    /**
     * 按 user_id 查询其所有 token
     */
    @Cacheable(value = "accessToken", key = "'uid:' + #userId")
    public List findByUserId(Integer userId) {
        Map<String, String> query = new HashMap<>();
        query.put("user_id", String.valueOf(userId));
        return select(query, new HashMap<>()).getResultList();
    }

    /**
     * 清除指定 token 缓存
     */
    @CacheEvict(value = "accessToken", key = "'tk:' + #token")
    public void evictByToken(String token) {
    }

    /**
     * 清除所有 token 缓存
     */
    @CacheEvict(value = "accessToken", allEntries = true)
    public void clearAllTokenCache() {
    }
}
