package com.celerix.blog.web.config;

import com.celerix.blog.core.handler.security.AccessDeniedHandlerImpl;
import com.celerix.blog.core.handler.security.AuthenticationEntryPointImpl;
import com.celerix.blog.web.filter.BlogJwtAuthTokenFilter;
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

@Configuration
@EnableWebSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private final BlogJwtAuthTokenFilter jwtAuthTokenFilter;
    private final AuthenticationEntryPointImpl authenticationEntryPoint;
    private final AccessDeniedHandlerImpl accessDeniedHandler;

    /**
     * 性能优化：配置忽略拦截的静态资源与文档
     * 这些路径将彻底跳过 Spring Security 的 Filter 链，避免执行不必要的 JWT 解析和 Redis 查询
     */
    @Bean
    public WebSecurityCustomizer webSecurityCustomizer() {
        return (web) -> web.ignoring().requestMatchers(
                "/favicon.ico",
                "/sitemap.xml",
                "/doc.html",
                "/webjars/**",
                "/swagger-resources/**",
                "/v3/api-docs/**",
                "/swagger-ui/**"
        );
    }

    @Bean
    public SecurityFilterChain configure(HttpSecurity http) throws Exception {
        http
                // 开启 CORS 配置，让 Spring Security 使用 WebConfig 中的跨域设置
                .cors(Customizer.withDefaults())
                // 禁用 CSRF，因为我们使用了无状态的 JWT
                .csrf(AbstractHttpConfigurer::disable)
                // 设置 Session 管理策略为无状态
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(request -> request
                        // 1. 登录接口允许匿名访问
                        .requestMatchers("/login", "/register").permitAll()
                        // 2. 企业级做法：公共只读业务接口放行
                        .requestMatchers(
                                "/sitemap.xml",
                                "/article/articleList",
                                "/article/detail/**",
                                "/article/hotArticleList",
                                "/article/tagId",
                                "/article/categoryId",
                                "/article/search",
                                "/comment/rootArticleCommentList",
                                "/comment/rootLinkCommentList",
                                "/comment/childrenCommentList",
                                "/link/linkList",
                                "/tag/allTagNames",
                                "/category/allCategoryNames",
                                "/category/categoryList",
                                "/site/info"
                        ).permitAll()
                        // 3. 退出接口需要认证
                        .requestMatchers("/logout").authenticated()
                        // 4. 其余所有请求都需要认证
                        .anyRequest().authenticated()
                )
                // 配置自定义异常处理器
                .exceptionHandling(exception -> exception
                        .authenticationEntryPoint(authenticationEntryPoint)
                        .accessDeniedHandler(accessDeniedHandler)
                )
                // 禁用表单登录与默认的注销行为，交由自定义接口控制
                .formLogin(AbstractHttpConfigurer::disable)
                .logout(AbstractHttpConfigurer::disable);

        // 将自定义的 JWT 认证过滤器添加在 UsernamePasswordAuthenticationFilter 之前
        http.addFilterBefore(jwtAuthTokenFilter, UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }

    /**
     * 显示使用 BCrypt 加密算法
     */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    /**
     * 暴露 AuthenticationManager 以在 Controller 层使用
     */
    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration authenticationConfiguration) throws Exception {
        return authenticationConfiguration.getAuthenticationManager();
    }
}