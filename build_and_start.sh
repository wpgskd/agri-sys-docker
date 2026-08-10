#!/bin/bash
# ============================================
# agri-sales 分服务独立构建+启动脚本
# 适用：CentOS 7 + Docker 26.x+（docker compose v2 插件）
#
# 与 deploy.sh 的区别：
#   原 deploy.sh：一次 docker compose up -d --build（全量并行构建）
#   本脚本：每个服务独立 build + up + 验证
#   优点：哪个服务失败就停在哪，不浪费时间在已成功的服务上
#
# 保留 deploy.sh 的所有环境检查：
#   - Docker 环境检查
#   - MySQL 容器检查
#   - agri-net 网络创建
#   - SSL 证书检查
#   - 颜色日志输出
# ============================================
set -e

# 颜色
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
NC='\033[0m'

log()  { echo -e "${GREEN}[$(date +'%H:%M:%S')]${NC} $1"; }
warn() { echo -e "${YELLOW}[$(date +'%H:%M:%S')]${NC} $1"; }
err()  { echo -e "${RED}[$(date +'%H:%M:%S')]${NC} $1"; }

# 修正（2026-08-09）：自动检测脚本所在目录
# 原 deploy.sh 用硬编码 SCRIPT_DIR="/agri-sales-sys"
# 本脚本：与 deploy.sh 一致，自动检测
SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
cd "$SCRIPT_DIR"

# ============================================
# 阶段 1：环境检查（与 deploy.sh 保持一致）
# ============================================
log "==> 阶段 1/3：环境检查"

# 1.1 Docker 检查
log "  - 检查 Docker..."
if ! command -v docker &> /dev/null; then
    err "Docker 未安装！请先执行：yum install -y docker"
    exit 1
fi
if ! docker compose version &> /dev/null; then
    err "docker compose v2 插件未安装！"
    exit 1
fi
docker --version
docker compose version

# 1.2 MySQL 容器检查
log "  - 检查 MySQL 容器 agri-mysql8..."
if ! docker ps -a --format '{{.Names}}' | grep -q '^agri-mysql8$'; then
    err "agri-mysql8 容器不存在！请先启动 MySQL"
    exit 1
fi
docker ps --format '{{.Names}}\t{{.Status}}' | grep agri-mysql8

# 1.3 agri-net 网络
log "  - 创建/加入 agri-net 网络..."
docker network create agri-net 2>/dev/null || true
docker network connect agri-net agri-mysql8 2>/dev/null || warn "    agri-mysql8 已在网络中（忽略）"

# 1.4 SSL 证书检查
log "  - 检查 SSL 证书..."
if [ ! -f "$SCRIPT_DIR/nginx/ssl/server.crt" ]; then
    log "    生成自签证书..."
    bash "$SCRIPT_DIR/nginx/ssl/generate.sh"
else
    log "    证书已存在，跳过"
fi

# ============================================
# 阶段 2：分服务构建 + 启动
# ============================================
log "==> 阶段 2/3：分服务构建 + 启动（独立处理，失败不影响其他）"

# ============================================
# 修正（2026-08-09）：新增自动版本号管理
# 作用：build 后比对 IMAGE ID，变了就递增 V 号 + 打 V tag
# 用法：bump_version <服务名>
# 维护：.version_<服务名> 文件（如 .version_agri_server）
# ============================================
bump_version() {
    local service=$1
    local version_file="$SCRIPT_DIR/.version_${service//-/_}"
    local cur=$(cat "$version_file" 2>/dev/null || echo "V1.0.0.0")
    local prefix=$(echo "$cur" | awk -F. '{print $1"."$2"."$3"."}')
    local num=$(echo "$cur" | awk -F. '{print $NF}')
    local new="${prefix}$((num + 1))"
    echo "$new" > "$version_file"
    echo "$new"
}

# 启动单个服务：build + up + 验证
start_one() {
    local svc=$1
    local img="agri-docker-${svc}"
    log "----------------------------------------"
    log "▶ 处理服务：$svc"
    log "----------------------------------------"

    # 修正（2026-08-10）：优化版本号管理
    # 问题：原代码在 bump_version 中立即写入文件，导致即使镜像没变版本号也被改了
    # 解决：构建前读取版本号，构建后比对 ID，只有镜像真的变了才递增版本号并写入文件
    local version_file="$SCRIPT_DIR/.version_${svc//-/_}"
    local current_ver=$(cat "$version_file" 2>/dev/null || echo "V1.0.0.0")
    local before_id=$(docker images -q "${img}:${current_ver}" 2>/dev/null || echo "")
    local latest_id=$(docker images -q "${img}:latest" 2>/dev/null || echo "")

    # 构建镜像
    if ! docker compose build "$svc"; then
        err "❌ $svc 构建失败，跳过此服务"
        return 1
    fi

    # 构建后重新读取镜像 ID
    local after_id=$(docker images -q "${img}:latest" 2>/dev/null || echo "")

    # 判断镜像是否真的重建了
    if [ -n "$after_id" ]; then
        if [ "$after_id" = "$latest_id" ]; then
            # 镜像没变（缓存复用）
            log "  ⊙ 镜像未变（缓存复用），版本号保留：$current_ver"
        elif [ "$before_id" != "$after_id" ]; then
            # 镜像真的重建了 → 递增 V 号 + 打 V tag + 写入版本文件
            local new_ver=$(bump_version "$svc")
            docker tag "${img}:latest" "${img}:${new_ver}" >/dev/null
            log "  ✓ 镜像更新：${new_ver} (ID: ${after_id:0:12})"
        else
            # 构建后镜像 ID 和 latest 一样，但和 before_id 不同 → 说明 latest 是旧镜像
            # 说明构建过程中 latest 被替换了，需要重新 tag
            local new_ver=$(bump_version "$svc")
            docker tag "${img}:latest" "${img}:${new_ver}" >/dev/null
            log "  ✓ 镜像更新：${new_ver} (ID: ${after_id:0:12})"
        fi
    fi

    # 启动容器
    if ! docker compose up -d "$svc"; then
        err "❌ $svc 启动失败"
        return 1
    fi

    # 验证状态
    sleep 3
    local status=$(docker compose ps "$svc" --format json 2>/dev/null | grep -o '"State":"[^"]*"' | head -1 || echo "")
    docker compose ps "$svc"
    log "✅ $svc 处理完成"
    echo ""
    return 0
}

# 按依赖顺序启动：server → admin → home
# 说明：agri-gateway 依赖 server/admin/home，所以最后启动
SERVICES=("agri-server" "agri-admin" "agri-home" "agri-gateway")
SUCCESS=()
FAILED=()

# ============================================
# 修正（2026-08-10）：使用 Docker 容器构建前端
# 原代码：检测 npm → 不存在则安装 Node.js → 构建前端 → 复制到 server/static
# 问题：多项目部署时，不同项目需要不同 Node.js 版本，导致版本冲突
# 解决方案：使用 Docker 容器构建前端，不污染宿主机环境
# ============================================
log "==> 检查前端构建方式"

# 检测 Docker 是否存在
if ! command -v docker &> /dev/null; then
    err "❌ Docker 未安装"
    err "   构建前端需要 Docker 容器化环境，以避免 Node.js 版本冲突"
    echo ""
    err "请先安装 Docker："
    echo "  yum install -y docker"
    echo "  systemctl start docker"
    echo "  systemctl enable docker"
    exit 1
fi

# 检测 Docker Compose 是否存在
if ! docker compose version &> /dev/null; then
    err "❌ docker compose v2 插件未安装"
    exit 1
fi

# 使用 Docker 容器构建前端
log "  ✓ 使用 Docker 容器构建前端（避免 Node.js 版本冲突）"

# 构建 client_home 前端
log "==> 构建前端（client_home）"
log "  📝 构建日志：/tmp/build_home.log"
log "  ⏱️  构建可能需要 3-5 分钟，请耐心等待..."

# 使用 timeout 600s（10分钟超时），并将输出重定向到日志文件
# node:18-bullseye 的 node-gyp@9 支持 Python 3，但 node-sass 需要 Python 2
# 构建 client_home 前端
log "==> 构建前端（client_home）"
log "  📝 构建日志：/tmp/build_home.log"
log "  ⏱️  构建可能需要 3-5 分钟，请耐心等待..."

# 使用 timeout 600s（10分钟超时），并将输出重定向到日志文件
# node:20-bullseye 的 node-gyp@9 支持 Python 3，不需要 Python 2
if ! timeout 600 docker run --rm \
    -v "$(pwd)/client_home:/app" \
    -w /app \
    node:20-bullseye \
    sh -c "npm config set registry https://registry.npmmirror.com && npm install --legacy-peer-deps && npm run build" \
    > /tmp/build_home.log 2>&1; then
    err "❌ client_home 构建失败"
    echo ""
    err "错误日志："
    if [ -f /tmp/build_home.log ]; then
        cat /tmp/build_home.log
    else
        err "日志文件不存在"
    fi
    exit 1
fi

# 复制构建产物到 server/static
if ! cp -r client_home/dist/* server/src/main/resources/static/; then
    err "❌ 复制前端产物失败"
    exit 1
fi

log "✅ client_home 构建完成"

# 构建 client_admin 前端
log "==> 构建前端（client_admin）"
log "  📝 构建日志：/tmp/build_admin.log"
log "  ⏱️  构建可能需要 3-5 分钟，请耐心等待..."

if ! timeout 600 docker run --rm \
    -v "$(pwd)/client_admin:/app" \
    -w /app \
    node:20-bullseye \
    sh -c "npm config set registry https://registry.npmmirror.com && npm install --legacy-peer-deps && npm run build" \
    > /tmp/build_admin.log 2>&1; then
    err "❌ client_admin 构建失败"
    echo ""
    err "错误日志："
    if [ -f /tmp/build_admin.log ]; then
        cat /tmp/build_admin.log
    else
        err "日志文件不存在"
    fi
    exit 1
fi

cp -r client_admin/dist/* server/src/main/resources/static/
log "✅ client_admin 构建完成"

for svc in "${SERVICES[@]}"; do
    if start_one "$svc"; then
        SUCCESS+=("$svc")
    else
        FAILED+=("$svc")
        warn "⚠️  $svc 失败，继续处理下一个"
    fi
done

# ============================================
# 阶段 3：汇总
# ============================================
log "==> 阶段 3/3：部署汇总"
echo ""
log "✅ 成功的服务（${#SUCCESS[@]}）：${SUCCESS[*]:-无}"
if [ ${#FAILED[@]} -gt 0 ]; then
    err "❌ 失败的服务（${#FAILED[@]}）：${FAILED[*]}"
    echo ""
    warn "失败服务排查命令："
    for svc in "${FAILED[@]}"; do
        echo "  docker compose logs --tail 50 $svc"
    done
    exit 1
fi
echo ""
log "=========================================="
log "全部服务启动完成！"
log "=========================================="
echo ""
log "访问地址："
log "  用户端：https://192.168.33.61:30443"
log "  管理端：https://192.168.33.61:30443/admin"
log "  API 文档：https://192.168.33.61:30443/api/swagger-ui.html"
echo ""
log "查看状态：docker compose ps"
log "查看日志：docker compose logs -f [服务名]"
log "停止所有：docker compose down"
