package com.hmdp.config;

import com.hmdp.utils.LoginInterceptor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * MVC配置类
 * 用于配置Spring MVC的相关设置，主要配置登录拦截器
 */
@Configuration
public class MvcConfig implements WebMvcConfigurer {

    /**
     * 添加拦截器配置
     * 注册登录拦截器，并配置需要拦截和排除的路径模式
     * @param registry 拦截器注册器，用于注册和配置拦截器
     */
    @Override
    public void addInterceptors(org.springframework.web.servlet.config.annotation.InterceptorRegistry registry) {
        // 注册登录拦截器，拦截所有路径，但排除特定的无需登录验证的接口
        registry.addInterceptor(new LoginInterceptor())
                .addPathPatterns("/**")
                .excludePathPatterns(
                        "/user/code",           // 短信验证码获取接口
                        "/user/login",          // 用户登录接口
                        "/blog/hot",            // 热门博客列表接口
                        "/blog/search",         // 博客搜索接口
                        "/blog/:id",            // 博客详情接口
                        "/voucher/**",          // 优惠券相关接口
                        "/shop/**",             // 商店相关接口
                        "/shop-type/**",        // 商店类型相关接口
                        "/upload/**",           // 文件上传相关接口
                        "/blog/:id/pageView"    // 博客浏览量接口
                );
    }
}
