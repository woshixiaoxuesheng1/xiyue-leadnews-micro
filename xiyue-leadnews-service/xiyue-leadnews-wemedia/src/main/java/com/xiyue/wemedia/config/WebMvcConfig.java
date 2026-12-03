package com.xiyue.wemedia.config;

import com.xiyue.wemedia.interceptor.WmTokenInterceptor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebMvcConfig implements WebMvcConfigurer {

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        // 频道列表是公开的只读基础数据，服务间 Feign 调用（如 article 计算热文章时拉取频道）
        // 不会携带 userId，这里放行，避免内部调用被 401 拦截
        registry.addInterceptor(new WmTokenInterceptor())
                .addPathPatterns("/**")
                .excludePathPatterns("/api/v1/channel/channels");
    }
}