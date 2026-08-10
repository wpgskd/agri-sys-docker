package com.project.demo.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * SpringDoc OpenAPI 配置
 * 浏览器访问: http://IP:23500/api/swagger-ui.html
 */
@Configuration
public class SwaggerConfig {

    @Bean
    public OpenAPI agriSalesOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Agri Sales System API")
                        .description("农资销售管理系统 - 接口文档")
                        .version("1.0.0")
                        .contact(new Contact().name("Admin").email("admin@agri.com"))
                        .license(new License().name("Apache 2.0").url("https://www.apache.org/licenses/LICENSE-2.0")));
    }
}
