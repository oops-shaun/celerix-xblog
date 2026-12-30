package com.celerix.blog.admin.config;

import com.celerix.blog.admin.filter.AdminJwtAuthTokenFilter;
import com.celerix.blog.core.domain.entity.LoginUser;
import com.celerix.blog.core.domain.entity.User;
import com.celerix.blog.core.handler.security.AccessDeniedHandlerImpl;
import com.celerix.blog.core.handler.security.AuthenticationEntryPointImpl;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockServletContext;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.intercept.AuthorizationFilter;
import org.springframework.web.context.support.AnnotationConfigWebApplicationContext;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class SecurityConfigTest {
    @Configuration
    @EnableWebMvc
    @EnableWebSecurity
    static class Config {
        @Bean
        SecurityFilterChain chain(HttpSecurity http) throws Exception {
            return new SecurityConfig(new AdminJwtAuthTokenFilter(null), new AuthenticationEntryPointImpl(),
                    new AccessDeniedHandlerImpl()).configure(http);
        }
    }

    private static final AnnotationConfigWebApplicationContext context = new AnnotationConfigWebApplicationContext();
    private static AuthorizationFilter filter;

    @BeforeAll
    static void setup() {
        context.setServletContext(new MockServletContext());
        context.register(Config.class);
        context.refresh();
        filter = context.getBean(SecurityFilterChain.class).getFilters().stream()
                .filter(AuthorizationFilter.class::isInstance).map(AuthorizationFilter.class::cast)
                .findFirst().orElseThrow();
    }

    @AfterAll
    static void close() { context.close(); }

    private boolean allowed(long id, String method, String path, String... permissions) {
        User user = new User();
        user.setId(id);
        LoginUser principal = new LoginUser(user, Set.of(permissions));
        var auth = UsernamePasswordAuthenticationToken.authenticated(principal, null, principal.getAuthorities());
        var request = new MockHttpServletRequest(context.getServletContext(), method, path);
        request.setServletPath(path);
        return filter.getAuthorizationManager().authorize(() -> auth, request).isGranted();
    }

    @Test
    void anonymousCanOnlyLogin() {
        var anonymous = new AnonymousAuthenticationToken("key", "anonymousUser",
                AuthorityUtils.createAuthorityList("ROLE_ANONYMOUS"));
        var request = new MockHttpServletRequest(context.getServletContext(), "POST", "/admin/login");
        request.setServletPath("/admin/login");
        assertTrue(filter.getAuthorizationManager().authorize(() -> anonymous, request).isGranted());
        var admin = new MockHttpServletRequest(context.getServletContext(), "GET", "/admin/userPerms");
        admin.setServletPath("/admin/userPerms");
        assertFalse(filter.getAuthorizationManager().authorize(() -> anonymous, admin).isGranted());
    }

    @Test
    void onlyBackendUsersHavePersonalAccess() {
        assertFalse(allowed(2, "GET", "/admin/userPerms"));
        assertFalse(allowed(2, "GET", "/site/info"));
        assertTrue(allowed(3, "PUT", "/system/user/profile", "content:article:list"));
        assertFalse(allowed(3, "GET", "/system/user/list", "content:article:list"));
        assertFalse(allowed(3, "PUT", "/system/role", "content:article:edit"));
        assertFalse(allowed(3, "POST", "/system/menu", "system:settings:edit"));
        assertFalse(allowed(1, "GET", "/unmapped"));
    }

    @Test
    void readWriteAndDeleteAreSeparate() {
        assertTrue(allowed(3, "GET", "/content/article/list", "content:article:list"));
        assertFalse(allowed(3, "GET", "/content/article/sync-es", "content:article:list"));
        assertFalse(allowed(3, "PUT", "/content/article", "content:article:list"));
        assertTrue(allowed(3, "PUT", "/content/article", "content:article:edit"));
        assertTrue(allowed(3, "GET", "/content/category/all", "content:article:add"));
        assertTrue(allowed(3, "POST", "/admin/upload/article/image", "content:article:add"));
        assertFalse(allowed(3, "DELETE", "/content/article/7,8", "content:article:edit"));
        assertTrue(allowed(3, "DELETE", "/content/article/7,8", "content:article:remove"));
        assertFalse(allowed(3, "PUT", "/content/link/changeLinkStatus", "content:link:list"));
    }

    @Test
    void systemActionsUseTheirOwnPermissions() {
        assertTrue(allowed(4, "GET", "/system/menu/treeSelect", "system:role:edit"));
        assertFalse(allowed(4, "PUT", "/system/menu", "system:role:edit"));
        assertFalse(allowed(4, "POST", "/system/user", "system:user:list"));
        assertTrue(allowed(4, "PUT", "/system/user/changeStatus", "system:user:edit"));
        assertFalse(allowed(4, "DELETE", "/system/user/6", "system:user:edit"));
        assertFalse(allowed(4, "GET", "/system/role/list", "system:settings:edit"));
    }

    @Test
    void siteEditingDoesNotGrantBulkReplacement() {
        assertTrue(allowed(3, "PUT", "/site/config", "system:settings:edit"));
        assertTrue(allowed(3, "POST", "/admin/upload/site-logo", "system:settings:edit"));
        assertFalse(allowed(3, "POST", "/admin/upload/site-logo", "system:settings:list"));
        assertFalse(allowed(3, "PUT", "/site/image-domain", "system:settings:edit", "*:*:*"));
        assertTrue(allowed(1, "PUT", "/site/image-domain"));
        assertTrue(allowed(1, "POST", "/system/menu"));
    }
}
