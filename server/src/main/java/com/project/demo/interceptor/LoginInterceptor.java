package com.project.demo.interceptor;

import com.alibaba.fastjson.JSONObject;
import com.project.demo.entity.AccessToken;
import com.project.demo.entity.User;
import com.project.demo.service.AccessTokenService;
import com.project.demo.service.UserService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.http.HttpStatus;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.ModelAndView;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 企业级鉴权拦截器
 * - 白名单放行（登录/注册/Swagger/静态资源）
 * - token 校验（从 x-auth-token 头获取）
 * - 角色判断（admin/普通用户/商家）
 * - 返回标准 JSON 错误
 */
@Slf4j
public class LoginInterceptor implements HandlerInterceptor {

    private String tokenName = "x-auth-token";

    @Autowired
    private AccessTokenService tokenService;

    @Autowired
    private UserService userService;

    /**
     * 缓存管理器（阶段 1 性能优化：Token 验证走缓存）
     */
    @Autowired
    private CacheManager cacheManager;

    /**
     * 获取 accessToken 缓存
     */
    private Cache getTokenCache() {
        return cacheManager.getCache("accessToken");
    }

    /**
     * 获取 user 缓存
     */
    private Cache getUserCache() {
        return cacheManager.getCache("user");
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        // 1. 跨域头（所有请求都需要）
        setHeader(request, response);

        String method = request.getMethod();
        String uri = request.getRequestURI();
        log.info("[请求] {} {}", method, uri);

        // 2. OPTIONS 预检请求直接放行（CORS）
        if ("OPTIONS".equalsIgnoreCase(method)) {
            return true;
        }

        // 3. 白名单路径直接放行
        if (isWhiteList(uri)) {
            return true;
        }

        // 4. 获取 token
        String token = request.getHeader(tokenName);
        if (token == null || token.trim().isEmpty()) {
            returnJson(response, 401, "未登录，请先登录");
            return false;
        }

        // 5. 校验 token（先查缓存，再查数据库）
        AccessToken accessToken = getTokenWithCache(token);
        if (accessToken == null) {
            returnJson(response, 401, "token 无效");
            return false;
        }

        // 6. 校验 token 是否过期
        if (isTokenExpired(accessToken)) {
            // 过期时主动清除缓存
            evictTokenCache(token);
            returnJson(response, 401, "token 已过期，请重新登录");
            return false;
        }

        // 7. 校验用户是否存在 + 可用（用户信息也走缓存）
        User user = getUserByIdWithCache(accessToken.getUser_id());
        if (user == null) {
            returnJson(response, 401, "用户不存在");
            return false;
        }
        if (user.getState() != null && user.getState() != 1) {
            returnJson(response, 403, "用户已被禁用");
            return false;
        }

        // 8. 把 user 信息放入 request 供后续 Controller 使用
        request.setAttribute("currentUser", user);
        request.setAttribute("currentUserId", user.getUserId());
        request.setAttribute("currentUserGroup", user.getUserGroup());

        return true;
    }

    @Override
    public void postHandle(HttpServletRequest request, HttpServletResponse response, Object handler, ModelAndView modelAndView) {
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) throws Exception {
    }

    /**
     * 白名单判断
     */
    private boolean isWhiteList(String uri) {
        // 登录/注册/退出/状态
        if (uri.contains("/user/login")) return true;
        if (uri.contains("/user/register")) return true;
        if (uri.contains("/user/state")) return true;
        if (uri.contains("/user/forget_password")) return true;

        // Swagger / OpenAPI 文档
        if (uri.contains("/swagger")) return true;
        if (uri.contains("/v3/api-docs")) return true;
        if (uri.contains("/v2/api-docs")) return true;
        if (uri.contains("/doc.html")) return true;  // knife4j
        if (uri.contains("/webjars/")) return true;
        if (uri.contains("/swagger-resources/")) return true;
        if (uri.contains("/csrf")) return true;

        // 静态资源 + 上传文件
        if (uri.contains("/upload/")) return true;
        if (uri.contains("/static/")) return true;
        if (uri.contains("/resources/")) return true;
        if (uri.contains("/public/")) return true;
        if (uri.contains("/favicon")) return true;
        if (uri.contains("/error")) return true;

        return false;
    }

    /**
     * 从 DB 查询 token
     */
    private AccessToken getTokenFromDB(String token) {
        try {
            Map<String, String> query = new HashMap<>();
            query.put("token", token);
            return tokenService.findOne(query);
        } catch (Exception e) {
            log.error("查询 token 失败", e);
            return null;
        }
    }

    /**
     * 判断 token 是否过期
     */
    private boolean isTokenExpired(AccessToken token) {
        if (token == null) return true;
        // maxage 单位：秒
        // 【已废弃】默认 7200 秒（2 小时）
        // Integer maxage = token.getMaxage();
        // if (maxage == null || maxage <= 0) {
        //     maxage = 7200;  // 默认 2 小时
        // }

        // 【新策略】默认 28800 秒（8 小时）= 8 * 60 * 60
        // - 2026-08-06 修改：根据业务需求延长 token 有效期到 8 小时
        // - 业务场景：用户希望一次登录可以工作更长时间，避免频繁重新登录
        Integer maxage = token.getMaxage();
        if (maxage == null || maxage <= 0) {
            maxage = 28800;  // 8 小时
        }
        long now = System.currentTimeMillis() / 1000;
        long createdAt = token.getCreateTime() != null
            ? token.getCreateTime() / 1000
            : 0;
        return (now - createdAt) > maxage;
    }

    /**
     * 根据 user_id 查询用户
     */
    private User getUserById(Integer userId) {
        try {
            Map<String, String> query = new HashMap<>();
            query.put("user_id", String.valueOf(userId));
            List list = userService.select(query, new HashMap<>()).getResultList();
            if (list != null && !list.isEmpty()) {
                return (User) list.get(0);
            }
        } catch (Exception e) {
            log.error("查询用户失败", e);
        }
        return null;
    }

    /**
     * 返回 JSON 响应
     */
    private void returnJson(HttpServletResponse response, int code, String message) throws IOException {
        response.setStatus(HttpStatus.OK.value());
        response.setContentType("application/json;charset=UTF-8");
        response.setCharacterEncoding("UTF-8");
        PrintWriter writer = response.getWriter();
        JSONObject ret = new JSONObject();
        ret.put("code", code);
        ret.put("message", message);
        ret.put("timestamp", System.currentTimeMillis());
        writer.write(ret.toJSONString());
        writer.flush();
        writer.close();
    }

    /**
     * 跨域头
     */
    private void setHeader(HttpServletRequest request, HttpServletResponse response) {
        response.setHeader("Access-Control-Allow-Origin", request.getHeader("Origin"));
        response.setHeader("Access-Control-Allow-Methods", "GET, HEAD, POST, PUT, DELETE, TRACE, OPTIONS, PATCH");
        response.setHeader("Access-Control-Allow-Credentials", "true");
        response.setHeader("Access-Control-Allow-Headers", request.getHeader("Access-Control-Request-Headers"));
        response.setHeader("Access-Control-Max-Age", "1800");
        response.setHeader("Content-Type", "application/json;charset=UTF-8");
        response.setStatus(HttpStatus.OK.value());
    }

    // ============================================================
    // 阶段 1 性能优化：Token 验证 + 用户信息查询走缓存
    // ============================================================

    /**
     * 带缓存的 Token 查询（性能关键：每个请求都调用）
     * - 先查缓存（O(1)）
     * - 缓存未命中再查 DB
     * - 查 DB 成功后写入缓存
     */
    private AccessToken getTokenWithCache(String token) {
        Cache cache = getTokenCache();
        if (cache == null) {
            return getTokenFromDB(token);
        }

        // 1. 查缓存
        String cacheKey = "tk:" + token;
        Cache.ValueWrapper wrapper = cache.get(cacheKey);
        if (wrapper != null && wrapper.get() != null) {
            log.debug("[Token 缓存命中] {}", token);
            return (AccessToken) wrapper.get();
        }

        // 2. 查数据库
        AccessToken accessToken = getTokenFromDB(token);
        if (accessToken != null) {
            // 3. 写入缓存（缓存 60s）
            cache.put(cacheKey, accessToken);
            log.debug("[Token 缓存写入] userId={}", accessToken.getUser_id());
        }
        return accessToken;
    }

    /**
     * 清除 Token 缓存
     */
    private void evictTokenCache(String token) {
        Cache cache = getTokenCache();
        if (cache != null) {
            cache.evict("tk:" + token);
        }
    }

    /**
     * 带缓存的用户信息查询
     */
    private User getUserByIdWithCache(Integer userId) {
        if (userId == null) return null;

        Cache cache = getUserCache();
        if (cache == null) {
            return getUserById(userId);
        }

        // 1. 查缓存
        String cacheKey = "uid:" + userId;
        Cache.ValueWrapper wrapper = cache.get(cacheKey);
        if (wrapper != null && wrapper.get() != null) {
            log.debug("[用户缓存命中] userId={}", userId);
            return (User) wrapper.get();
        }

        // 2. 查数据库
        User user = getUserById(userId);
        if (user != null) {
            // 3. 写入缓存（缓存 5 分钟）
            cache.put(cacheKey, user);
        }
        return user;
    }
}
