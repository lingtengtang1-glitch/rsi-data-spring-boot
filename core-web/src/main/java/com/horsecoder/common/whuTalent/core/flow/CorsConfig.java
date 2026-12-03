package com.horsecoder.common.whuTalent.core.flow;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * 开发期 CORS：允许前端（localhost:3000）直接访问后端 33477。
 * <p>
 * 为什么不走 Next 的代理：生成流程要调用大模型，单次 1~3 分钟，
 * Next dev 的代理会在长连接上 "socket hang up"，所以长耗时接口改为前端直连后端。
 */
@Configuration
public class CorsConfig implements WebMvcConfigurer {

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/api/**")
                .allowedOrigins("*")
                .allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS")
                .allowedHeaders("*")
                .allowCredentials(false)
                .maxAge(3600);
    }
}
