# ============================================
# 网关 Nginx Dockerfile
# 作用：统一对外入口（80/443）→ 反代到后端 / 前端
# ============================================
# 修正（2026-08-09）：Nginx 版本从浮动 tag 锁定到具体版本
# 原代码：
#   FROM nginx:1.25-alpine
# 缺点：1.25-alpine 浮动 tag，未来会跳到 1.27/1.29，可能引入不兼容
# 现代码：
FROM nginx:1.25.4-alpine

# 删除默认配置
RUN rm /etc/nginx/conf.d/default.conf

# 复制主配置和站点配置
COPY nginx.conf /etc/nginx/nginx.conf
COPY conf.d/agri.conf /etc/nginx/conf.d/agri.conf

# 复制自签证书（由 ssl/generate.sh 生成）
COPY ssl/ /etc/nginx/ssl/

# 暴露 HTTP 和 HTTPS
EXPOSE 80 443

CMD ["nginx", "-g", "daemon off;"]
