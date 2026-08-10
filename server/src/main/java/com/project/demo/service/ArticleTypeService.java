package com.project.demo.service;

import com.project.demo.entity.ArticleType;
import com.project.demo.service.base.BaseService;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 文章类型 Service（阶段 1 性能优化）
 * 类型信息变化少，缓存 30 分钟
 */
@Service
public class ArticleTypeService extends BaseService<ArticleType> {

    /**
     * 按 ID 查询文章类型
     */
    @Cacheable(value = "articleType", key = "'id:' + #id")
    public ArticleType findById(Integer id) {
        Map<String, String> query = new HashMap<>();
        query.put("article_type_id", String.valueOf(id));
        List list = select(query, new HashMap<>()).getResultList();
        return list.isEmpty() ? null : (ArticleType) list.get(0);
    }

    /**
     * 按名称查询
     */
    @Cacheable(value = "articleType", key = "'name:' + #name")
    public ArticleType findByName(String name) {
        Map<String, String> query = new HashMap<>();
        query.put("name", name);
        List list = select(query, new HashMap<>()).getResultList();
        return list.isEmpty() ? null : (ArticleType) list.get(0);
    }

    /**
     * 清除缓存
     */
    @CacheEvict(value = "articleType", allEntries = true)
    public void clearArticleTypeCache() {
    }
}
