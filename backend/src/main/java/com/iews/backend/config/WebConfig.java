package com.iews.backend.config;

import com.iews.backend.interceptor.AuthInterceptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.io.File;

@Configuration
public class WebConfig implements WebMvcConfigurer {
    
    @Value("${cors.allowed.origins:*}")
    private String allowedOrigins;
    
    @Value("${file.upload.path:uploads}")
    private String uploadPath;
    
    @Autowired
    private Environment environment;
    
    @Autowired
    private AuthInterceptor authInterceptor;
    
    @Autowired
    private com.iews.backend.interceptor.RequestIdInterceptor requestIdInterceptor;
    
    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        // 获取当前环境
        String[] activeProfiles = environment.getActiveProfiles();
        boolean isProduction = activeProfiles.length > 0 && "prod".equals(activeProfiles[0]);
        
        // 根据环境配置不同的资源路径
        String resourceLocation;
        if (isProduction) {
            // 生产环境使用绝对路径
            String absolutePath = new File(uploadPath).getAbsolutePath();
            resourceLocation = "file:" + absolutePath + File.separator;
        } else {
            // 开发环境使用相对路径
            resourceLocation = "file:" + uploadPath + File.separator;
        }
        
        // 配置静态资源映射，使上传的图片可以通过HTTP访问
        registry.addResourceHandler("/uploads/**")
                .addResourceLocations(resourceLocation)
                .setCachePeriod(3600); // 设置缓存时间
    }
    
    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        // 请求ID追踪拦截器（最先执行，为所有请求生成ID）
        registry.addInterceptor(requestIdInterceptor)
                .addPathPatterns("/**")
                .order(0);
        
        // 认证拦截器
        registry.addInterceptor(authInterceptor)
                .addPathPatterns("/api/**")
                .excludePathPatterns(
                    "/api/auth/wechat/login",  // 微信登录不需要认证
                    "/api/admin/captcha",      // 验证码接口
                    "/api/admin/register",     // 注册接口
                    "/api/admin/login",        // 登录接口
                    "/api/admin/send-sms-code", // 发送短信验证码
                    "/api/health",            // 健康检查接口
                    "/api/uploads/**"         // 静态资源
                )
                .order(1);
    }
    
    @Override
    public void addCorsMappings(CorsRegistry registry) {
        // 获取当前环境
        String[] activeProfiles = environment.getActiveProfiles();
        boolean isProduction = activeProfiles.length > 0 && "prod".equals(activeProfiles[0]);
        
        // 支持通过配置文件设置允许的跨域来源
        String[] origins = allowedOrigins.split(",");
        
        // 检查是否允许所有来源（不安全）
        boolean allowAllOrigins = allowedOrigins.equals("*") || 
                                  (origins.length == 1 && origins[0].equals("*"));
        
        if (isProduction) {
            // 生产环境：更严格的CORS配置
            if (allowAllOrigins) {
                // 生产环境未指定受信来源时拒绝跨域请求
                String[] safeOrigins = new String[0];
                registry.addMapping("/**")
                        .allowedOrigins(safeOrigins)
                        .allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS")
                        .allowedHeaders("Content-Type", "Authorization", "X-Requested-With", "X-Request-ID")
                        .allowCredentials(true)
                        .maxAge(3600);
            } else {
                registry.addMapping("/**")
                        .allowedOrigins(origins)
                        .allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS")
                        .allowedHeaders("Content-Type", "Authorization", "X-Requested-With", "X-Request-ID")
                        .allowCredentials(true)
                        .maxAge(3600);
            }
        } else {
            // 开发环境：相对宽松但仍安全的CORS配置
            registry.addMapping("/**")
                    .allowedOrigins(allowAllOrigins ? new String[]{"*"} : origins)
                    .allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS")
                    .allowedHeaders("Content-Type", "Authorization", "X-Requested-With", "X-Request-ID", "Admin-Id")
                    .allowCredentials(!allowAllOrigins)
                    .maxAge(3600);
        }
    }
}
