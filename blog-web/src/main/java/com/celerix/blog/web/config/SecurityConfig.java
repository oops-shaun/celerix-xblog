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
    // 注入自定义的异常处理器
    private final AuthenticationEntryPointImpl authenticationEntryPoint;
    private final AccessDeniedHandlerImpl accessDeniedHandler;

    @Bean
    public SecurityFilterChain configure(HttpSecurity http) throws Exception {
        http
                // 开启 CORS 配置，让 Spring Security 使用 WebConfig 中的跨域设置
                .cors(Customizer.withDefaults())
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(request -> request
                        // 1. 登录接口允许匿名访问
                        .requestMatchers("/login").permitAll()
                        // 【修复点】：企业级做法是将公共只读接口放行
                        // 允许匿名访问文章列表、文章详情等
                        .requestMatchers("/article/articleList", "/article/detail/**", "/article/hotArticleList", "/article/tagId", "/article/categoryId", "/article/search").permitAll()
                        .requestMatchers("/comment/rootArticleCommentList","/comment/rootLinkCommentList","/comment/childrenCommentList").permitAll()
                        .requestMatchers("/link/linkList").permitAll()
                        .requestMatchers("/tag/allTagNames").permitAll()
                        .requestMatchers("/category/allCategoryNames","/category/categoryList").permitAll()
                        .requestMatchers("/site/info").permitAll()
                        // 如果有 Swagger 文档，通常也在这里放行
                        // .requestMatchers("/doc.html", "/webjars/**", "/swagger-resources/**", "/v3/api-docs/**").permitAll()
                        // 2. 退出接口需要认证
                        .requestMatchers("/logout").authenticated()
                        // 3. 其余所有请求都需要认证
                        .anyRequest().authenticated()
                )
                // --- 新增：配置异常处理器 ---
                .exceptionHandling(exception -> exception
                        .authenticationEntryPoint(authenticationEntryPoint)
                        .accessDeniedHandler(accessDeniedHandler)
                )
                // -------------------------
                .formLogin(AbstractHttpConfigurer::disable)
                .logout(AbstractHttpConfigurer::disable);

        http.addFilterBefore(jwtAuthTokenFilter, UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }

    // 显示使用bcrypt加密算法
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
    // 暴露AuthenticationManager以在controller层使用
    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration authenticationConfiguration) throws Exception {
        return authenticationConfiguration.getAuthenticationManager();
    }
}
