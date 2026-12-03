package com.xiyue.article.config;


import com.xiyue.article.interceptor.AppTokenInterceptor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebMvcConfig implements WebMvcConfigurer {
    /**
     * 将AppTokenInterceptor拦截器注册成article微服务的全局拦截器
     * */
    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        /**
         * 注册拦截器 并对所有接口生效
         * */
        registry.addInterceptor(new AppTokenInterceptor()).addPathPatterns("/**");
    }
}
