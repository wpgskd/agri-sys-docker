# ============================================
# client_admin 前端 Dockerfile
# 多阶段构建：Node 编译 → Nginx 托管
# ============================================

# -------- 阶段 1：Node 构建 --------
FROM node:20-bullseye AS builder

WORKDIR /build

# 复制 package 文件
COPY package*.json ./

# 安装依赖（国内镜像加速）
RUN npm config set registry https://registry.npmmirror.com \
    && npm install --no-audit --no-fund --ignore-scripts --no-optional --no-package-lock

# 复制源码
COPY . .

# 构建生产包
RUN npm run build

# -------- 阶段 2：Nginx 托管 --------
FROM nginx:1.25.4-alpine

# 删除默认配置
RUN rm /etc/nginx/conf.d/default.conf

# 复制自定义 nginx 配置
COPY nginx.conf /etc/nginx/conf.d/default.conf

# 从 builder 阶段复制构建产物
COPY --from=builder /build/dist /usr/share/nginx/html

# 暴露端口
EXPOSE 80

# 启动 nginx
CMD ["nginx", "-g", "daemon off;"]