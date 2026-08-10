package com.project.demo.service;

import com.project.demo.entity.MerchantUsers;
import com.project.demo.service.base.BaseService;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 商家用户 Service（阶段 1 性能优化）
 * 商家信息查询，缓存 10 分钟
 */
@Service
public class MerchantUsersService extends BaseService<MerchantUsers> {

    /**
     * 按 ID 查询商家
     */
    @Cacheable(value = "merchant", key = "'id:' + #id")
    public MerchantUsers findById(Integer id) {
        Map<String, String> query = new HashMap<>();
        query.put("merchant_users_id", String.valueOf(id));
        List list = select(query, new HashMap<>()).getResultList();
        return list.isEmpty() ? null : (MerchantUsers) list.get(0);
    }

    /**
     * 按用户名查询
     */
    @Cacheable(value = "merchant", key = "'username:' + #username")
    public MerchantUsers findByUsername(String username) {
        Map<String, String> query = new HashMap<>();
        query.put("username", username);
        List list = select(query, new HashMap<>()).getResultList();
        return list.isEmpty() ? null : (MerchantUsers) list.get(0);
    }

    /**
     * 按手机号查询
     */
    @Cacheable(value = "merchant", key = "'phone:' + #phone")
    public MerchantUsers findByPhone(String phone) {
        Map<String, String> query = new HashMap<>();
        query.put("phone", phone);
        List list = select(query, new HashMap<>()).getResultList();
        return list.isEmpty() ? null : (MerchantUsers) list.get(0);
    }

    /**
     * 清除缓存
     */
    @CacheEvict(value = "merchant", allEntries = true)
    public void clearMerchantCache() {
    }
}
