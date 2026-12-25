package com.expensetracker.common;

import com.expensetracker.auth.AuthenticatedUser;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.util.Set;

/**
 * Any successful write (POST/PUT/PATCH/DELETE) drops the writer's {@link ReadCache} entries, so
 * cached dashboard/net-worth/analytics reads can never show money from before the user's own
 * change. One interceptor instead of eviction calls scattered through every service.
 */
@Configuration
public class CacheEvictionInterceptor implements WebMvcConfigurer, HandlerInterceptor {

    private static final Set<String> SAFE_METHODS = Set.of("GET", "HEAD", "OPTIONS");

    private final ReadCache cache;

    public CacheEvictionInterceptor(ReadCache cache) {
        this.cache = cache;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(this).addPathPatterns("/api/**");
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        if (SAFE_METHODS.contains(request.getMethod()) || response.getStatus() >= 400) {
            return;
        }
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof AuthenticatedUser user) {
            cache.evictUser(user.id());
        } else if (request.getRequestURI().startsWith("/api/ingest")) {
            // Token-authenticated ingest writes transactions for a user who is not in context.
            cache.evictAll();
        }
    }
}
