package com.celerix.blog.admin.config;

import com.celerix.blog.admin.filter.AdminJwtAuthTokenFilter;
import com.celerix.blog.core.domain.entity.LoginUser;
import com.celerix.blog.core.utils.SecurityUtils;
import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.security.authorization.AuthorizationManager;
import org.springframework.security.web.access.intercept.RequestAuthorizationContext;
import com.celerix.blog.core.handler.security.AccessDeniedHandlerImpl;
import com.celerix.blog.core.handler.security.AuthenticationEntryPointImpl;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configuration.WebSecurityCustomizer;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

import java.util.Arrays;

import static org.springframework.http.HttpMethod.*;

@Configuration
@EnableWebSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private final AdminJwtAuthTokenFilter adminJwtAuthTokenFilter;
    private final AuthenticationEntryPointImpl authenticationEntryPoint;
    private final AccessDeniedHandlerImpl accessDeniedHandler;

    /**
     * 性能优化：配置忽略拦截的静态资源
     * 这些路径将彻底跳过 Spring Security 的 Filter 链，提高静态资源与文档的访问速度
     */
    @Bean
    public WebSecurityCustomizer webSecurityCustomizer() {
        return (web) -> web.ignoring().requestMatchers(
                "/favicon.ico",
                "/swagger-ui.html",
                "/swagger-ui/**",
                "/v3/api-docs/**",
                "/v3/api-docs.yaml",
                "/webjars/**",
                "/css/**",
                "/js/**",
                "/images/**",
                "/doc.html"
        );
    }

    @Bean
    public SecurityFilterChain configure(HttpSecurity http) throws Exception {
        http
                .cors(Customizer.withDefaults())
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(request -> request
                        .requestMatchers(POST, "/admin/login").permitAll()
                        .requestMatchers(POST, "/admin/logout").authenticated()
                        .requestMatchers(GET, "/admin/userPerms", "/admin/userRouters", "/site/info",
                                "/system/user/profile").access(backend())
                        .requestMatchers(PUT, "/system/user/profile", "/system/user/profile/password").access(backend())
                        .requestMatchers(POST, "/admin/upload/avatar").access(backend())

                        .requestMatchers(GET, "/site/config").access(backend("system:settings:query", "system:settings:edit"))
                        .requestMatchers(PUT, "/site/config").access(backend("system:settings:edit"))
                        .requestMatchers(POST, "/admin/upload/site-logo", "/admin/upload/site-favicon").access(backend("system:settings:edit"))
                        .requestMatchers(PUT, "/site/image-domain", "/site/name").access((auth, ctx) ->
                                new AuthorizationDecision(auth.get().isAuthenticated() && auth.get().getPrincipal() instanceof LoginUser user
                                        && SecurityUtils.isAdmin(user.getUser().getId())))

                        .requestMatchers(GET, "/content/article/list").access(backend("content:article:list"))
                        .requestMatchers(GET, "/content/article/sync-es").access(backend("content:article:edit"))
                        .requestMatchers(GET, "/content/article/{id:[0-9]+}").access(backend("content:article:query", "content:article:edit"))
                        .requestMatchers(POST, "/content/article").access(backend("content:article:add"))
                        .requestMatchers(PUT, "/content/article").access(backend("content:article:edit"))
                        .requestMatchers(DELETE, "/content/article/{ids:[0-9,]+}").access(backend("content:article:remove"))
                        .requestMatchers(POST, "/admin/upload/article/image").access(backend("content:article:add", "content:article:edit"))
                        .requestMatchers(GET, "/content/category/all").access(backend("content:category:list", "content:article:add", "content:article:edit"))
                        .requestMatchers(GET, "/content/tag/all").access(backend("content:tag:list", "content:article:add", "content:article:edit"))

                        // 现有菜单中分类、标签、友链各只有一项写入权限。
                        .requestMatchers(GET, "/content/category/list", "/content/category/{id:[0-9]+}").access(backend("content:category:list"))
                        .requestMatchers(POST, "/content/category").access(backend("content:category:add"))
                        .requestMatchers(PUT, "/content/category").access(backend("content:category:add"))
                        .requestMatchers(DELETE, "/content/category/{ids:[0-9,]+}").access(backend("content:category:remove"))
                        .requestMatchers(GET, "/content/tag/list", "/content/tag/{id:[0-9]+}").access(backend("content:tag:list"))
                        .requestMatchers(POST, "/content/tag").access(backend("content:tag:add"))
                        .requestMatchers(PUT, "/content/tag").access(backend("content:tag:add"))
                        .requestMatchers(DELETE, "/content/tag/{ids:[0-9,]+}").access(backend("content:tag:remove"))
                        .requestMatchers(GET, "/content/link/list", "/content/link/{id:[0-9]+}").access(backend("content:link:list"))
                        .requestMatchers(POST, "/content/link").access(backend("content:link:add"))
                        .requestMatchers(PUT, "/content/link", "/content/link/changeLinkStatus").access(backend("content:link:add"))
                        .requestMatchers(DELETE, "/content/link/{ids:[0-9,]+}").access(backend("content:link:remove"))

                        .requestMatchers(GET, "/system/user/list").access(backend("system:user:list"))
                        .requestMatchers(GET, "/system/user/{id:[0-9]+}").access(backend("system:user:query", "system:user:edit"))
                        .requestMatchers(POST, "/system/user").access(backend("system:user:add"))
                        .requestMatchers(PUT, "/system/user", "/system/user/changeStatus").access(backend("system:user:edit"))
                        .requestMatchers(DELETE, "/system/user/{ids:[0-9,]+}").access(backend("system:user:remove"))
                        .requestMatchers(GET, "/system/role/list").access(backend("system:role:list"))
                        .requestMatchers(GET, "/system/role/{id:[0-9]+}", "/system/role/roleMenuTreeSelect/{id:[0-9]+}")
                                .access(backend("system:role:query", "system:role:edit"))
                        .requestMatchers(POST, "/system/role").access(backend("system:role:add"))
                        .requestMatchers(PUT, "/system/role", "/system/role/changeStatus").access(backend("system:role:edit"))
                        .requestMatchers(DELETE, "/system/role/{ids:[0-9,]+}").access(backend("system:role:remove"))
                        .requestMatchers(GET, "/system/menu/list").access(backend("system:menu:list"))
                        .requestMatchers(GET, "/system/menu/treeSelect").access(backend("system:menu:add", "system:menu:edit",
                                "system:role:add", "system:role:edit"))
                        .requestMatchers(GET, "/system/menu/{id:[0-9]+}").access(backend("system:menu:query", "system:menu:edit"))
                        .requestMatchers(POST, "/system/menu").access(backend("system:menu:add"))
                        .requestMatchers(PUT, "/system/menu").access(backend("system:menu:edit"))
                        .requestMatchers(DELETE, "/system/menu/{id:[0-9]+}").access(backend("system:menu:remove"))
                        .anyRequest().denyAll()
                )
                // 配置异常处理器
                .exceptionHandling(exception -> exception
                        .authenticationEntryPoint(authenticationEntryPoint)
                        .accessDeniedHandler(accessDeniedHandler)
                )
                .formLogin(AbstractHttpConfigurer::disable)
                .logout(AbstractHttpConfigurer::disable);

        http.addFilterBefore(adminJwtAuthTokenFilter, UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }

    // 无参数时只要求后台准入；指定多项时命中任意一项即可。
    private static AuthorizationManager<RequestAuthorizationContext> backend(String... permissions) {
        return (auth, context) -> {
            if (!auth.get().isAuthenticated() || !(auth.get().getPrincipal() instanceof LoginUser user) || !user.canAccessAdmin()) {
                return new AuthorizationDecision(false);
            }
            return new AuthorizationDecision(SecurityUtils.isAdmin(user.getUser().getId())
                    || permissions.length == 0 || Arrays.stream(permissions).anyMatch(user.getPermissions()::contains));
        };
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration authenticationConfiguration) throws Exception {
        return authenticationConfiguration.getAuthenticationManager();
    }
}