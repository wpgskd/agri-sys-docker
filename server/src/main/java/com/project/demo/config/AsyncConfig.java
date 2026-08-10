package com.project.demo.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.aop.interceptor.AsyncUncaughtExceptionHandler;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.AsyncConfigurer;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.util.concurrent.Executor;
import java.util.concurrent.ThreadPoolExecutor;

/**
 * 异步线程池配置（阶段 1 性能优化）
 * 作用：
 * - @Async 注解生效的线程池
 * - 业务耗时操作（发邮件、生成报表、写日志）放到异步线程，不阻塞主请求
 * - 默认 SimpleAsyncTaskExecutor 是无界线程池，会 OOM
 */
@Slf4j
@Configuration
public class AsyncConfig implements AsyncConfigurer {

    @Override
    @Bean(name = "taskExecutor")
    public Executor getAsyncExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        // 核心线程数
        executor.setCorePoolSize(10);
        // 最大线程数
        executor.setMaxPoolSize(50);
        // 队列容量
        executor.setQueueCapacity(200);
        // 线程名前缀
        executor.setThreadNamePrefix("agri-async-");
        // 线程存活时间（空闲线程超过这个时间会被回收）
        executor.setKeepAliveSeconds(60);
        // 拒绝策略：由调用者线程执行（保证任务不丢失）
        executor.setRejectedExecutionHandler(new ThreadPoolExecutor.CallerRunsPolicy());
        // 等待所有任务完成再关闭
        executor.setWaitForTasksToCompleteOnShutdown(true);
        // 关闭时最多等待 30s
        executor.setAwaitTerminationSeconds(30);
        executor.initialize();
        log.info("[异步线程池] 初始化完成: corePoolSize=10, maxPoolSize=50, queueCapacity=200");
        return executor;
    }

    /**
     * 异步异常处理
     */
    @Override
    public AsyncUncaughtExceptionHandler getAsyncUncaughtExceptionHandler() {
        return (ex, method, params) -> {
            log.error("[异步任务异常] method={}, params={}", method.getName(), params, ex);
        };
    }
}
