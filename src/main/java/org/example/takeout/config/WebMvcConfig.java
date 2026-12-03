package org.example.takeout.config;

import org.example.takeout.interceptor.AdminTokenInterceptor;
import org.example.takeout.interceptor.UserTokenInterceptor;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.http.CacheControl;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Web 层配置：注册拦截器、注册密码加密器、允许跨域
 */
@Configuration
@RequiredArgsConstructor
public class WebMvcConfig implements WebMvcConfigurer {

    private final AdminTokenInterceptor adminTokenInterceptor;
    private final UserTokenInterceptor userTokenInterceptor;

    /**
     * BCrypt 密码加密器
     *
     * 为什么用 Bean 而不是每次 new？
     *   BCrypt 内部有个「强度」参数（默认 10），Bean 化之后全项目统一，也方便以后调参。
     *
     * 注意：这里只引入了 spring-security-crypto 这个加密工具包，
     * 没有引入完整的 Spring Security 过滤链 —— 我们自己做登录，不需要那套框架。
     */
    @Bean
    public BCryptPasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    /**
     * 注册两个拦截器
     *
     * 关键在 excludePathPatterns：只有「还没登录就必须能访问」的接口才排除，
     * 其余一律要令牌。宁可多拦，不可漏拦。
     */
    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        // 管理端：除了登录接口，全部需要令牌
        registry.addInterceptor(adminTokenInterceptor)
                .addPathPatterns("/admin/**")
                .excludePathPatterns("/admin/login");

        // 用户端：登录、发验证码是公开接口
        registry.addInterceptor(userTokenInterceptor)
                .addPathPatterns("/user/**")
                .excludePathPatterns(
                        "/user/login",
                        "/user/sendCode"
                );
    }

    /** 允许前端跨域访问（开发阶段用，生产环境应改成具体域名） */
    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/**")
                .allowedOriginPatterns("*")
                .allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS")
                .allowedHeaders("*")
                .allowCredentials(true)
                .maxAge(3600);
    }

    /**
     * 静态资源映射：页面一律不允许浏览器缓存。
     * 否则登录页改版后，浏览器可能一直用本地旧副本，出现「改了代码却还是旧页面、登录不跳转」的现象。
     */
    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        registry.addResourceHandler("/**")
                .addResourceLocations("classpath:/static/")
                .setCacheControl(CacheControl.noStore().mustRevalidate());
    }
}
