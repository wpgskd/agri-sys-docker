package com.project.demo.service;

import com.project.demo.entity.Notice;
import com.project.demo.service.base.BaseService;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 公告 Service（阶段 1 性能优化）
 * 公告信息变化少，缓存 30 分钟
 */
@Service
public class NoticeService extends BaseService<Notice> {

    /**
     * 按 ID 查询公告
     */
    @Cacheable(value = "notice", key = "'id:' + #id")
    public Notice findById(Integer id) {
        Map<String, String> query = new HashMap<>();
        query.put("notice_id", String.valueOf(id));
        List list = select(query, new HashMap<>()).getResultList();
        return list.isEmpty() ? null : (Notice) list.get(0);
    }

    /**
     * 清除公告缓存
     */
    @CacheEvict(value = "notice", allEntries = true)
    public void clearNoticeCache() {
    }
}
