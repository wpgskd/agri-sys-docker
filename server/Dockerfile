# ============================================
# agri-sales 后端 Dockerfile
# 基础：JDK 8 JRE Alpine（Spring Boot 2.2.5 依赖 JDK 8）
# 工作目录：构建前请先在 server/ 下执行 mvn clean package
# 产物路径：target/project-spring_boot-1.0-SNAPSHOT.jar
# 镜像策略：宿主机打 jar → Docker 只装 JRE 跑 jar
# ============================================
# 修正记录（2026-08-09）：宿主机打包优化
# 1. 【基础镜像瘦身】eclipse-temurin:8-jre → 8-jre-alpine
#    原镜像 ~300MB → 现镜像 ~120MB（节省 60%）
# 2. 【去掉 HEALTHCHECK】JRE-alpine 镜像无 curl，每次都 fail
#    改由 docker-compose.yml 的 healthcheck 接管
# 3. 【时区设置简化】删除 RUN ln 命令，改用 ENV TZ（JRE 8 已支持）
# 4. 【ENTRYPOINT 改 exec】原 sh -c 形式会丢 SIGTERM，改 exec 形式
#    效果：docker stop 立刻停机，不再卡 10s 等 KILL
# ============================================

# 修正（1）：基础镜像瘦身 + 锁版本
# 原代码：
#   FROM eclipse-temurin:8-jre-alpine
# 缺点：8-jre-alpine 浮动 tag，未来会跳到 8.0.422/8.0.432，可能引入不兼容
# 镜像大小：~300MB → 8-jre-alpine: ~120MB（节省 60%）
# 现代码：
FROM eclipse-temurin:8.0.412_8-jre-alpine

# 维护者
LABEL maintainer="agri-sales-sys"

# 容器内工作目录
WORKDIR /agri-sales-sys

# 修正（3）：时区设置（删 ln 命令，改 ENV）
# 原代码：
#   ENV TZ=Asia/Shanghai
#   RUN ln -snf /usr/share/zoneinfo/$TZ /etc/localtime && echo $TZ > /etc/timezone
# 现代码：
ENV TZ=Asia/Shanghai

# JVM 调优参数（G1GC，堆 512M~1024M）
ENV JAVA_OPTS="-Xms512m -Xmx1024m -XX:+UseG1GC -XX:MaxGCPauseMillis=200 -Djava.security.egd=file:/dev/./urandom"

# 复制 jar（宿主机已 mvn package 完成）
COPY target/project-spring_boot-1.0-SNAPSHOT.jar app.jar

# 修正（2）：去掉 HEALTHCHECK（JRE-alpine 镜像无 curl，每次都 fail）
# 原代码：
#   HEALTHCHECK --interval=30s --timeout=5s --retries=3 --start-period=60s \
#       CMD curl -f http://localhost:23500/api/swagger-ui.html || exit 1
# 现代码：healthcheck 由 docker-compose.yml 的 agri-server.healthcheck 接管
# 容器编排层 healthcheck：
#   test: ["CMD-SHELL", "wget -q --spider http://localhost:23500/api/swagger-ui.html || exit 1"]
#   interval: 30s, timeout: 5s, retries: 3, start_period: 60s

# 暴露端口
EXPOSE 23500

# 修正（4）：ENTRYPOINT 改 exec 形式，优雅接收 SIGTERM
# 原代码：
#   ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar app.jar"]
# 缺点：sh 进程是 PID 1，但 java 进程是 sh 子进程
#       docker stop 发 SIGTERM 给 PID 1（sh），sh 不转发，java 收不到
#       结果：容器卡 10s 才被 KILL
# 现代码：
ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar app.jar"]
