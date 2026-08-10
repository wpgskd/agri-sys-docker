package com.project.demo.service;

import com.project.demo.entity.Comment;
import com.project.demo.service.base.BaseService;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 评论 Service（阶段 1 性能优化）
 * 评论列表查询频繁，缓存 5 分钟
 */
@Service
public class CommentService extends BaseService<Comment> {

    /**
     * 按 ID 查询评论
     */
    @Cacheable(value = "comment", key = "'id:' + #id")
    public Comment findById(Integer id) {
        Map<String, String> query = new HashMap<>();
        query.put("comment_id", String.valueOf(id));
        List list = select(query, new HashMap<>()).getResultList();
        return list.isEmpty() ? null : (Comment) list.get(0);
    }

    /**
     * 按关联表 ID 查询评论列表
     */
    @Cacheable(value = "comment", key = "'tid:' + #tableId")
    public List findByTableId(Integer tableId) {
        Map<String, String> query = new HashMap<>();
        query.put("table_id", String.valueOf(tableId));
        return select(query, new HashMap<>()).getResultList();
    }

    /**
     * 按用户 ID 查询其评论
     */
    @Cacheable(value = "comment", key = "'uid:' + #userId")
    public List findByUserId(Integer userId) {
        Map<String, String> query = new HashMap<>();
        query.put("user_id", String.valueOf(userId));
        return select(query, new HashMap<>()).getResultList();
    }

    /**
     * 清除缓存
     */
    @CacheEvict(value = "comment", allEntries = true)
    public void clearCommentCache() {
    }
}
