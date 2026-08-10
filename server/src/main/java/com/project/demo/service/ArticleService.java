package com.project.demo.service;

import com.project.demo.entity.Article;
import com.project.demo.service.base.BaseService;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 文章 Service（阶段 1 性能优化）
 * 文章查询频繁，缓存 15 分钟
 */
@Service
public class ArticleService extends BaseService<Article> {

    /**
     * 按 ID 查询文章
     */
    @Cacheable(value = "article", key = "'id:' + #id")
    public Article findById(Integer id) {
        Map<String, String> query = new HashMap<>();
        query.put("article_id", String.valueOf(id));
        List list = select(query, new HashMap<>()).getResultList();
        return list.isEmpty() ? null : (Article) list.get(0);
    }

    /**
     * 按用户 ID 查询其所有文章
     */
    @Cacheable(value = "article", key = "'uid:' + #userId")
    public List findByUserId(Integer userId) {
        Map<String, String> query = new HashMap<>();
        query.put("user_id", String.valueOf(userId));
        return select(query, new HashMap<>()).getResultList();
    }

    /**
     * 按文章类型查询
     */
    @Cacheable(value = "article", key = "'type:' + #typeId")
    public List findByTypeId(Integer typeId) {
        Map<String, String> query = new HashMap<>();
        query.put("article_type_id", String.valueOf(typeId));
        return select(query, new HashMap<>()).getResultList();
    }

    /**
     * 清除文章缓存
     */
    @CacheEvict(value = "article", allEntries = true)
    public void clearArticleCache() {
    }
}
