# ============================================
# client_home 前端 Dockerfile
# 多阶段构建：Node 编译 → Nginx 托管
# ============================================

# -------- 阶段 1：Node 构建 --------
FROM node:16-bullseye AS builder
# 作用：使用 Node.js 16 (Bullseye 版本) 作为构建基础镜像
# 预期结果：创建一个基于 Node.js 16 的 Docker 镜像，包含 Python 2 环境

WORKDIR /build
# 作用：设置容器内的工作目录为 /build
# 预期结果：后续所有操作都在 /build 目录下执行

COPY package*.json ./
# 作用：将 package.json 和 package-lock.json 复制到容器的 /build 目录
# 预期结果：将项目的依赖配置文件复制到容器内

RUN apt-get update && apt-get install -y python2 python2-dev && apt-get clean && rm -rf /var/lib/apt/lists/*
# 作用：更新系统包列表，安装 Python 2 和 Python 2 开发库，清理系统包缓存
# 预期结果：安装 Python 2（node-sass 编译需要），并清理临时文件，减小镜像体积

RUN npm cache clean --force && npm config set registry https://registry.npmmirror.com && npm install --legacy-peer-deps --prefer-offline --no-audit --no-fund --no-optional --fetch-retries=3 --fetch-retry-mintimeout=10000 --fetch-retry-maxtimeout=60000
# 作用：清理 npm 缓存，设置 npm 镜像源为淘宝镜像，安装项目依赖
# 预期结果：npm 使用淘宝镜像源下载依赖，优先使用本地缓存，安装所有项目依赖（包括 bootstrap-vue 和 element-ui 的 node-sass 依赖）
# --legacy-peer-deps：忽略 peerDependencies 版本冲突，允许安装不兼容的依赖版本

COPY . .
# 作用：将项目源代码复制到容器的 /build 目录
# 预期结果：将所有源代码文件复制到容器内，包括 .vue、.js、.css 等文件

RUN npm run build
# 作用：执行 npm run build 命令，使用 Vue CLI 编译前端项目
# 预期结果：编译前端项目，生成生产环境的静态文件到 /build/dist 目录

# -------- 阶段 2：Nginx 托管 --------
FROM nginx:1.25.4-alpine
# 作用：使用 Nginx 1.25.4 Alpine 版本作为托管镜像
# 预期结果：创建一个基于 Nginx 1.25.4 的 Docker 镜像，体积小，适合生产环境

RUN rm /etc/nginx/conf.d/default.conf
# 作用：删除 Nginx 默认配置文件
# 预期结果：移除默认配置，准备使用自定义配置

COPY nginx.conf /etc/nginx/conf.d/default.conf
# 作用：将自定义的 nginx.conf 复制到容器的 Nginx 配置目录
# 预期结果：配置 Nginx 使用自定义配置文件

COPY --from=builder /build/dist /usr/share/nginx/html
# 作用：从 builder 阶段复制编译好的前端文件到 Nginx 托管目录
# 预期结果：将编译好的前端静态文件复制到 Nginx 的默认网页目录

EXPOSE 80
# 作用：声明容器运行时监听 80 端口
# 预期结果：Docker 容器在 80 端口提供服务

CMD ["nginx", "-g", "daemon off;"]
# 作用：设置容器的启动命令，启动 Nginx 并以后台模式运行
# 预期结果：容器启动后自动运行 Nginx 服务，提供前端网页访问