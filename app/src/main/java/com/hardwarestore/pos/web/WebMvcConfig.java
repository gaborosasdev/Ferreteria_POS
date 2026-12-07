package com.hardwarestore.pos.web;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebMvcConfig implements WebMvcConfigurer {

    private final UiModelInterceptor uiModel;

    public WebMvcConfig(UiModelInterceptor uiModel) {
        this.uiModel = uiModel;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(uiModel).excludePathPatterns("/error", "/css/**", "/js/**", "/ws/**", "/api/**");
    }
}
