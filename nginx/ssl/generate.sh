#!/bin/bash
# ============================================
# 自签 SSL 证书生成脚本（兼容老版本 OpenSSL）
#
# 在 nginx/ssl/ 目录下执行
# 有效期：10 年（3650 天）
# 用途：开发/测试环境 HTTPS
# 生产环境请替换为正规 CA 签发的证书
#
# 修正记录（2026-08-09）：
# 1. 【OpenSSL 兼容】CentOS 7 默认 OpenSSL 1.0.2 不支持 -addext 参数
#    原代码：openssl req ... -addext "subjectAltName=IP:...,DNS:..."
#    现代码：用临时 .openssl.tmp 配置文件 + -config 参数指定 SAN 扩展
# 2. 【输出增强】增加证书主题和 SAN 扩展的打印输出
# ============================================
set -e

SSL_DIR="$(cd "$(dirname "$0")" && pwd)"
cd "$SSL_DIR"

# 写临时 openssl 配置文件（兼容老版本）
cat > .openssl.tmp <<'CNFEND'
[req]
default_bits = 2048
prompt = no
default_md = sha256
distinguished_name = dn
x509_extensions = v3_ca
[dn]
C=CN
ST=Beijing
L=Beijing
O=AgriSales
OU=Dev
CN=192.168.33.61
[v3_ca]
subjectAltName = @alt_names
[alt_names]
IP.1 = 192.168.33.61
IP.2 = 127.0.0.1
DNS.1 = localhost
DNS.2 = 192.168.33.61
CNFEND

echo "[1/2] 生成私钥和自签证书（含 SAN）..."
# 修正：删除 -addext 参数，改用 -config .openssl.tmp
# 原代码：
#   openssl req -new -x509 -days 3650 -key ca.key -out server.crt \
#       -subj "/C=CN/.../CN=192.168.33.61" \
#       -addext "subjectAltName=IP:192.168.33.61,DNS:localhost"
# 现代码：
openssl req -x509 -newkey rsa:2048 -nodes \
    -keyout server.key \
    -out server.crt \
    -days 3650 \
    -config .openssl.tmp

echo "[2/2] 设置权限..."
chmod 600 server.key
chmod 644 server.crt
rm -f .openssl.tmp ca.key

echo ""
echo "✅ 证书生成成功："
ls -lh "$SSL_DIR"
echo ""
echo "=== 证书主题 ==="
openssl x509 -in server.crt -noout -subject

echo ""
echo "=== SAN 扩展 ==="
openssl x509 -in server.crt -noout -text | grep -A1 "Subject Alternative Name" -A3 | head -5
