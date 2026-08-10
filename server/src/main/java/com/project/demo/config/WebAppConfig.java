package com.project.demo.config;

import com.project.demo.interceptor.LoginInterceptor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Web 配置 - 注册拦截器
 */
@Configuration
@Slf4j
public class WebAppConfig implements WebMvcConfigurer {

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        // 登录拦截的管理器
        InterceptorRegistration registration = registry.addInterceptor(loginInterceptor());
        // 拦截所有路径
        registration.addPathPatterns("/**");
        // 放行的白名单
        registration.excludePathPatterns(
            // 登录/注册相关
            "/api/user/login",
            "/api/user/register",
            "/api/user/state",
            "/api/user/forget_password",

            // Swagger 文档
            "/swagger-ui.html",
            "/swagger-ui/**",
            "/swagger-resources/**",
            "/v3/api-docs",
            "/v3/api-docs/**",
            "/v2/api-docs",
            "/v2/api-docs/**",
            "/doc.html",
            "/doc.html/**",
            "/webjars/**",
            "/csrf",

            // 静态资源
            "/upload/**",
            "/static/**",
            "/resources/**",
            "/public/**",
            "/favicon.ico",
            "/error",

            // 健康检查
            "/actuator/**"
        );
    }

    @Bean
    public LoginInterceptor loginInterceptor(){
        return new LoginInterceptor();
    }
}
