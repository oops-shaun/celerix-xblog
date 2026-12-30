package com.celerix.blog.admin.runner;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.celerix.blog.core.domain.entity.Menu;
import com.celerix.blog.core.domain.entity.Role;
import com.celerix.blog.core.domain.entity.RoleMenu;
import com.celerix.blog.core.domain.entity.User;
import com.celerix.blog.core.domain.entity.UserRole;
import com.celerix.blog.core.service.SiteConfigService;
import com.celerix.blog.core.service.MenuService;
import com.celerix.blog.core.service.RoleMenuService;
import com.celerix.blog.core.service.RoleService;
import com.celerix.blog.core.service.UserRoleService;
import com.celerix.blog.core.service.UserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

import java.io.Console;
import java.util.List;
import java.util.Scanner;
import java.util.stream.Collectors;

/**
 * 系统启动时自动初始化超级管理员，并动态绑定现有的所有菜单及按钮测试数据
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class SystemInitRunner implements CommandLineRunner {

    private final UserService userService;
    private final SiteConfigService siteConfigService;
    private final RoleService roleService;
    private final MenuService menuService;
    private final UserRoleService userRoleService;
    private final RoleMenuService roleMenuService;
    private final PasswordEncoder passwordEncoder;

    // 引入编程式事务，避免等待用户输入时长时间占用数据库连接
    private final TransactionTemplate transactionTemplate;

    @Override
    public void run(String... args) throws Exception {
        // 1. 检查超级管理员 admin 是否已存在（无事务，极快）
        long count = userService.count(Wrappers.<User>lambdaQuery().eq(User::getUserName, "admin"));
        if (count > 0) {
            log.info("✅ 检测到超级管理员账号(admin)已存在，跳过初始化...");
            return;
        }

        log.warn("⚠️ 检测到系统未初始化超级管理员！准备进行安全初始化...");

        // 2. 交互式读取用户密码 (阻塞线程等待输入)
        String initPassword = readPasswordInteractive();

        // 3. 在用户输入完毕后，开启事务进行数据库写入，保证原子性
        transactionTemplate.executeWithoutResult(status -> {
            try {
                executeInit(initPassword);
            } catch (Exception e) {
                status.setRollbackOnly();
                log.error("❌ 系统初始化失败，数据已回滚！", e);
            }
        });
    }

    /**
     * 核心初始化逻辑
     */
    private void executeInit(String rawPassword) {
        log.info("🚀 开始执行核心数据初始化...");

        // 第一步：处理超级管理员角色
        Role adminRole = roleService.getOne(Wrappers.<Role>lambdaQuery().eq(Role::getRoleKey, "admin"));
        if (adminRole == null) {
            adminRole = new Role();
            adminRole.setRoleName("超级管理员");
            adminRole.setRoleKey("admin");
            adminRole.setRoleSort(1);
            adminRole.setStatus("0");
            adminRole.setRemark("系统初始超级管理员角色");
            roleService.save(adminRole);
        }

        // 第二步：初始化 admin 管理员账号（使用刚才交互输入的密码）
        User adminUser = new User();
        adminUser.setId(1L);
        adminUser.setUserName("admin");
        adminUser.setNickName("超级管理员");
        adminUser.setPassword(passwordEncoder.encode(rawPassword)); // 动态加密
        adminUser.setType("0"); // 0-后台管理员
        adminUser.setStatus("0"); // 0-正常
        adminUser.setEmail("admin@admin.com");
        adminUser.setPhonenumber("13800138000");
        adminUser.setSex("0");
        adminUser.setAvatar(siteConfigService.imageUrl("note/2026/04/2743b11b712e0ac08722ceb6be684be3.jpg"));
        adminUser.setRemark("交互式自动创建的初始超级管理员");
        userService.save(adminUser);

        userService.update(Wrappers.<User>lambdaUpdate()
                .set(User::getId, 1L)
                .eq(User::getUserName, "admin"));

        // 确保后续绑定使用的是 ID=1
        adminUser.setId(1L);

        // 第三步：绑定用户与角色
        UserRole userRole = new UserRole();
        userRole.setUserId(adminUser.getId());
        userRole.setRoleId(adminRole.getId());
        userRoleService.save(userRole);

        // 第四步：获取测试数据中所有的菜单和按钮，全部分配给该角色
        List<Menu> allExistingMenus = menuService.list();
        if (!allExistingMenus.isEmpty()) {
            roleMenuService.remove(Wrappers.<RoleMenu>lambdaQuery().eq(RoleMenu::getRoleId, adminRole.getId()));

            Role finalAdminRole = adminRole;
            List<RoleMenu> roleMenus = allExistingMenus.stream().map(menu -> {
                RoleMenu rm = new RoleMenu();
                rm.setRoleId(finalAdminRole.getId());
                rm.setMenuId(menu.getId());
                return rm;
            }).collect(Collectors.toList());

            roleMenuService.saveBatch(roleMenus);
            log.info("   -> 已成功将数据库现存的 {} 个菜单和按钮权限赋予超级管理员！", allExistingMenus.size());
        }

        log.info("🎉 超级管理员 admin 初始化大功告成！你可以使用刚才设置的密码登录后台了。");
    }

    /**
     * 安全地从控制台交互式读取密码
     */
    private String readPasswordInteractive() {
        System.out.println("\n=======================================================");
        Console console = System.console();
        if (console != null) {
            // 生产环境(Linux/CMD等) 推荐使用 Console，输入时不回显密码，非常安全
            char[] passwordArray = console.readPassword("🔒 请输入即将为【admin】设置的超级管理员密码: ");
            System.out.println("=======================================================\n");
            return new String(passwordArray);
        } else {
            // IDE环境 (如 IDEA) 中 Console 可能为 null，降级使用 Scanner 回显输入
            System.out.print("🔒 请输入即将为【admin】设置的超级管理员密码: ");
            Scanner scanner = new Scanner(System.in);
            String pwd = scanner.nextLine();
            System.out.println("=======================================================\n");
            return pwd;
        }
    }
}