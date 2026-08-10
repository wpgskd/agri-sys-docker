package com.project.demo;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.web.embedded.tomcat.TomcatServletWebServerFactory;
import org.springframework.boot.web.server.WebServerFactoryCustomizer;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.annotation.Bean;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.scheduling.annotation.EnableAsync;

/**
 * 农业销售系统启动类
 * 阶段 1 性能优化：
 * - 启用 Spring Cache 抽象（@EnableCaching）
 * - 启用异步处理（@EnableAsync）
 * - Tomcat 容器调优（NIO 2 + 压缩）
 */
@SpringBootApplication
@EnableJpaRepositories
@EnableCaching          // 启用缓存（@Cacheable/@CacheEvict 生效）
@EnableAsync            // 启用异步（@Async 生效）
public class Application {
    public static void main(String[] args) {
        SpringApplication.run(Application.class, args);
    }

    /**
     * Tomcat 容器调优
     * - 启用 NIO 2（更高性能）
     * - 启用压缩
     * - 设置请求体最大 10MB
     */
    @Bean
    public WebServerFactoryCustomizer<TomcatServletWebServerFactory> tomcatCustomizer() {
        return factory -> factory.addConnectorCustomizers(connector -> {
            // 启用 NIO 2 协议（性能优于默认 NIO）
            connector.setProperty("protocol", "org.apache.coyote.http11.Http11Nio2Protocol");
            // 启用 Gzip 压缩
            connector.setProperty("compression", "on");
            connector.setProperty("compressionMinSize", "1024");
            connector.setProperty("compressableMimeType",
                    "application/json,application/xml,text/html,text/xml,text/css,application/javascript,text/javascript");
            // 请求体最大 10MB
            connector.setProperty("maxPostSize", "10485760");
            // URI 编码
            connector.setProperty("URIEncoding", "UTF-8");
        });
    }
}
