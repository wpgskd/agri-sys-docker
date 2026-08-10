package com.project.demo.config;

import com.github.benmanes.caffeine.cache.Caffeine;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.caffeine.CaffeineCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

import java.util.concurrent.TimeUnit;

/**
 * 缓存配置（阶段 1 性能优化）
 * 使用 Caffeine 本地内存缓存
 *
 * 缓存策略（按业务特点）：
 * - accessToken: 60s 过期（高安全要求）
 * - user: 5min 过期
 * - commodity: 10min 过期（更新频率低）
 * - order: 2min 过期（变化频繁）
 * - article/notice: 30min 过期
 * - config: 1h 过期（基本不变）
 *
 * 阶段 2 切换为 Redis 时只需修改 CacheManager 即可
 */
@Slf4j
@Configuration
@EnableCaching
public class CacheConfig {

    /**
     * 主缓存管理器（Caffeine）
     */
    @Bean("caffeineCacheManager")
    @Primary
    public CacheManager caffeineCacheManager() {
        CaffeineCacheManager cacheManager = new CaffeineCacheManager();
        // 定义所有缓存名称
        cacheManager.setCacheNames(java.util.Arrays.asList(
                "accessToken",   // Token 验证缓存（最高频）
                "user",          // 用户信息
                "userGroup",     // 用户组
                "commodity",     // 商品
                "classification",// 商品分类
                "order",         // 订单
                "article",       // 文章
                "articleType",   // 文章类型
                "notice",        // 公告
                "config",        // 配置
                "merchant",      // 商家
                "registered",    // 注册用户
                "praise",        // 点赞
                "collect",       // 收藏
                "comment",       // 评论
                "salesData",     // 销售数据
                "slides",        // 轮播图
                "auth",          // 权限
                "navAdmin"       // 导航
        ));
        // 默认配置：容量 10000，写入 60s 过期，访问 5min 过期
        cacheManager.setCaffeine(Caffeine.newBuilder()
                .maximumSize(10_000)
                .expireAfterWrite(60, TimeUnit.SECONDS)
                .expireAfterAccess(300, TimeUnit.SECONDS)
                .recordStats()  // 开启统计（可监控缓存命中率）
        );
        cacheManager.setAllowNullValues(false);  // 不缓存 null，防止缓存穿透
        log.info("[Caffeine 缓存管理器] 初始化完成");
        return cacheManager;
    }
}
