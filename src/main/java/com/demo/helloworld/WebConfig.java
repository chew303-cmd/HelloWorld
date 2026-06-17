package com.demo.helloworld;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebConfig implements WebMvcConfigurer {

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        // 暂时注释掉，先测试接口
        // registry.addInterceptor(new JwtInterceptor())
        //         .addPathPatterns("/**")
        //         .excludePathPatterns("/login", "/swagger-ui/**", "/api-docs/**", "/swagger.html");
    }
}