package ember.server.config;

import ember.server.client.security.ClientAuthInterceptor;
import ember.server.security.AuthInterceptor;
import ember.server.audit.web.AuditLogInterceptor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebConfig implements WebMvcConfigurer {

    private final String[] allowedOriginPatterns;
    private final AuthInterceptor authInterceptor;
    private final AuditLogInterceptor auditLogInterceptor;
    private final ClientAuthInterceptor clientAuthInterceptor;

    public WebConfig(@Value("${app.cors.allowed-origin-patterns:*}") String[] allowedOriginPatterns,
                     AuthInterceptor authInterceptor,
                     AuditLogInterceptor auditLogInterceptor,
                     ClientAuthInterceptor clientAuthInterceptor) {
        this.allowedOriginPatterns = allowedOriginPatterns;
        this.authInterceptor = authInterceptor;
        this.auditLogInterceptor = auditLogInterceptor;
        this.clientAuthInterceptor = clientAuthInterceptor;
    }

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/api/**")
                .allowedOriginPatterns(allowedOriginPatterns)
                .allowedMethods("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS")
                .allowedHeaders("*")
                .allowCredentials(true)
                .maxAge(3600);
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        // 后台接口：管理端 token；客户端路由由 ClientAuthInterceptor 处理
        registry.addInterceptor(authInterceptor)
                .addPathPatterns("/api/**")
                .excludePathPatterns("/api/client/**");
        registry.addInterceptor(auditLogInterceptor)
                .addPathPatterns("/api/**")
                .excludePathPatterns("/api/client/**");
        registry.addInterceptor(clientAuthInterceptor)
                .addPathPatterns("/api/client/**");
    }
}
