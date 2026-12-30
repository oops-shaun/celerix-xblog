package com.celerix.blog.core.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.celerix.blog.core.constants.SystemConstants;
import com.celerix.blog.core.convert.RoleConverter;
import com.celerix.blog.core.convert.UserConverter;
import com.celerix.blog.core.domain.dto.*;
import com.celerix.blog.core.domain.entity.LoginUser;
import com.celerix.blog.core.domain.entity.Role;
import com.celerix.blog.core.domain.entity.User;
import com.celerix.blog.core.domain.entity.UserRole;
import com.celerix.blog.core.domain.vo.*;
import com.celerix.blog.core.enums.AppHttpCodeEnum;
import com.celerix.blog.core.exception.SystemException;
import com.celerix.blog.core.mapper.RoleMapper;
import com.celerix.blog.core.mapper.UserMapper;
import com.celerix.blog.core.mapper.UserRoleMapper;
import com.celerix.blog.core.service.RoleService;
import com.celerix.blog.core.service.UserRoleService;
import com.celerix.blog.core.service.UserService;
import com.celerix.blog.core.service.UserSessionService;
import com.celerix.blog.core.utils.RedisCache;
import com.celerix.blog.core.utils.SecurityUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.util.StringUtils;

import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

/**
 * 用户表(User)表服务实现类
 *
 * @author celerix
 * @since 2025-11-21 22:37:03
 */
@Service("userService")
@RequiredArgsConstructor
@Slf4j
public class UserServiceImpl extends ServiceImpl<UserMapper, User> implements UserService {

    private final UserConverter userConverter;
    private final RedisCache redisCache;
    private final RoleMapper roleMapper;
    private final UserRoleMapper userRoleMapper;
    private final PasswordEncoder passwordEncoder;
    private final UserRoleService userRoleService;
    private final RoleConverter roleConverter;
    private final RoleService roleService;
    private final UserSessionService userSessionService;

    /**
     * 登录-获取用户信息
     * @return UserInfoVo
     */
    @Override
    public UserInfoVo userInfo() {
        // 1. 从 SecurityContext 获取当前 userId
        Long userId = SecurityUtils.getUserId();

        // 2. 根据 ID 查询最新用户信息 (为了获取最新的昵称/头像)
        User user = getById(userId);

        // 3. 封装成 VO
        UserInfoVo userInfoVo = userConverter.usertoUserInfoVo(user);

        return userInfoVo;
    }

    /**
     * 前台：修改用户信息
     * @param updateUserInfoDto
     * @return boolean
     */
    @Override
    @Transactional
    public boolean updateUserInfo(UpdateUserInfoDto updateUserInfoDto) {
        Long userId = SecurityUtils.getUserId();
        // 1. 直接更新数据库 (只更新变动字段，新增了 phonenumber)
        boolean updateSuccess = lambdaUpdate()
                .eq(User::getId, userId)
                .set(User::getNickName, updateUserInfoDto.getNickName())
                .set(User::getAvatar, updateUserInfoDto.getAvatar())
                .set(User::getSex, updateUserInfoDto.getSex())
                .set(User::getEmail, updateUserInfoDto.getEmail())
                .set(User::getPhonenumber, updateUserInfoDto.getPhonenumber()) // 新增手机号映射
                .update();

        if (updateSuccess) {
            // 2. 同步更新双端 Redis 会话中的用户信息
            User fullUser = getById(userId);
            for (String prefix : new String[]{SystemConstants.REDIS_BLOG_LOGIN_KEY, SystemConstants.REDIS_ADMIN_LOGIN_KEY}) {
                String redisKey = prefix + userId;
                LoginUser loginUser = redisCache.getCacheObject(redisKey);
                if (loginUser != null) {
                    loginUser.setUser(fullUser);
                    long expire = redisCache.getExpire(redisKey);
                    if (expire > 0) {
                        redisCache.setCacheObject(redisKey, loginUser, (int) expire, TimeUnit.SECONDS);
                    } else {
                        redisCache.setCacheObject(redisKey, loginUser, 24, TimeUnit.HOURS);
                    }
                }
            }
            return true;
        }
        return false;
    }



    /**
     * 后台：分页查询用户列表（模糊查询）
     * @param pageNum
     * @param pageSize
     * @return PageVo
     */
    @Override
    public PageVo list(Integer pageNum, Integer pageSize, String userName, String status) {
        // 1. 设置默认值 (如果前端传了 null)
        int current = (pageNum == null || pageNum <= 0) ? 1 : pageNum;
        int size = (pageSize == null || pageSize <= 0) ? 10 : pageSize;

        // 2. 构建分页对象
        Page<User> userPage = new Page<>(current, size);

        // 3. 执行分页查询 (MyBatis-Plus 会自动执行 COUNT 和 SELECT)
        LambdaQueryWrapper<User> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper
                .like(StringUtils.hasText(userName),User::getUserName, userName)
                .eq(StringUtils.hasText(status),User::getStatus, status);
        page(userPage, queryWrapper);

        // 4. 获取结果
        List<User> records = userPage.getRecords();
        long total = userPage.getTotal();

        // 5. 转换 VO
        List<UserListVo> userVos = Collections.emptyList();
        if (records != null && !records.isEmpty()) {
            userVos = userConverter.toUserListVos(records);
        }

        // 6. 封装返回
        return new PageVo(userVos, total);
    }

    /**
     * 后台：获取用户详情
     * @param userId
     * @return UserDetailVo
     */
    @Override
    public UserDetailVo userDetail(Long userId) {
        // 查询用户基本信息（lambda 自带逻辑删除处理）
        User user = lambdaQuery()
                .eq(User::getId, userId)
                .eq(User::getDelFlag, 0)
                .one();

        if (user == null) {
            throw new SystemException(AppHttpCodeEnum.SYSTEM_ERROR, "用户不存在");
        }

        UserDetailVo vo = userConverter.toUserVo(user);

        // 查询关联角色ID
        List<Long> roleIds = userRoleMapper.selectRoleIdsByUserId(userId);

        // 判空处理
        if (roleIds != null && !roleIds.isEmpty()) {
            List<Role> roles = roleMapper.selectByIds(roleIds);
            vo.setRoles(roleConverter.toRoleSimpleVos(roles));
        } else {
            // 如果没有角色，给一个空列表，防止前端拿到 null 报错
            vo.setRoles(Collections.emptyList());
        }
        return vo;
    }

    /**
     * 后台：新增用户
     * @param addUserDto
     * @return boolean
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean addUser(AddUserDto addUserDto) {
        // 1. 准备数据：转换对象 & 密码加密
        User user = userConverter.toUser(addUserDto);
        user.setPassword(passwordEncoder.encode(addUserDto.getPassword()));

        try {
            // 2. 直接写入数据库
            // 如果数据库中 user_name 已存在，数据库会抛出异常，MyBatis/Spring 会将其包装为 DuplicateKeyException
            save(user);
        } catch (DuplicateKeyException e) {
            // 3. 捕获冲突并转换为业务异常
            throw new SystemException(AppHttpCodeEnum.SYSTEM_ERROR, "该用户名已存在");
        }

        // 4. 保存用户角色关联
        assignUserRoles(user.getId(), addUserDto.getRoleIds());

        return true;
    }

    /**
     * 通用分配角色方法
     * 逻辑：校验 -> 清理旧数据 -> 插入新数据
     * 适用场景：
     * 1. 新增用户 (roleIds 有值 -> 校验通过 -> 删除0条旧数据 -> 插入新数据)
     * 2. 修改用户-更新角色 (roleIds 有值 -> 校验通过 -> 删除旧数据 -> 插入新数据)
     * 3. 修改用户-清空角色 (roleIds 为空 -> 跳过校验 -> 删除旧数据 -> 插入0条 -> 完成)
     */
    private void assignUserRoles(Long userId, List<Long> roleIds) {
        // 1. 准备有效角色ID列表
        List<Long> validRoleIds = new ArrayList<>();

        // 2. 如果前端传了角色ID，必须进行合法性校验 (防御式编程)
        if (roleIds != null && !roleIds.isEmpty()) {
            // 拿着前端传来的 ID 去角色表查一遍，只保留数据库里真实存在的 ID
            List<Role> validRoles = roleService.lambdaQuery()
                    .in(Role::getId, roleIds)
                    .select(Role::getId) // 性能优化：只查主键
                    .list();

            // 严格校验：如果前端传了 ID，但数据库查不到（比如传了非法ID），建议抛出异常
            if (validRoles.isEmpty()) {
                throw new SystemException(AppHttpCodeEnum.SYSTEM_ERROR, "所选角色不存在");
            }

            validRoleIds = validRoles.stream()
                    .map(Role::getId)
                    .collect(Collectors.toList());
        }

        // 3. 先清理旧数据
        // 无论 roleIds 是否为空，都执行一次删除。
        // - 如果是新增用户：删除了 0 条数据，无副作用。
        // - 如果是清空角色：删除了旧数据，后续不执行插入，达到了清空效果。
        userRoleService.lambdaUpdate()
                .eq(UserRole::getUserId, userId)
                .remove();

        // 4. 批量保存新数据 (仅当有有效角色时执行)
        if (!validRoleIds.isEmpty()) {
            List<UserRole> list = validRoleIds.stream()
                    .map(roleId -> new UserRole(userId, roleId))
                    .collect(Collectors.toList());

            // 5. 执行批量插入
            // 务必检查 JDBC URL 是否包含 &rewriteBatchedStatements=true
            userRoleService.saveBatch(list);
        }
    }

    /**
     * 后台：修改用户信息
     * @param updateUserDto
     * @return boolean
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean updateUser(UpdateUserDto updateUserDto) {
        Long currentUserId = SecurityUtils.getUserId();
        Long targetUserId = updateUserDto.getId();

        // 🌟 1. 完美调用你封装的 SecurityUtils 工具类，彻底告别硬编码！
        boolean isSuperAdmin = SecurityUtils.isAdmin(); // 当前操作者是否为超管
        boolean isTargetSuperAdmin = SecurityUtils.isAdmin(targetUserId); // 被操作目标是否为超管
        boolean isSelf = currentUserId.equals(targetUserId); // 是否在修改自己

        // 2. 权限拦截：如果既不是超管，又不是在修改自己，直接拦截
        if (!isSuperAdmin && !isSelf) {
            throw new SystemException(AppHttpCodeEnum.NO_OPERATOR_AUTH, "越权操作：您只能修改自己的信息");
        }

        User user = userConverter.toUser(updateUserDto);
        boolean needKickout = false;

        // 3. 超级管理员自我保护机制
        if (isTargetSuperAdmin) {
            // 绝对禁止停用超级管理员账号 (调用 SystemConstants 常量)
            if (SystemConstants.STATUS_DISABLE.equals(updateUserDto.getStatus())) {
                throw new SystemException(AppHttpCodeEnum.SYSTEM_ERROR, "危险操作：超级管理员不能被停用！");
            }
            // 忽略针对超管的角色修改（防止手滑取消自己角色）
            updateUserDto.setRoleIds(null);
        } else {
            // 普通用户的停用逻辑
            if (SystemConstants.STATUS_DISABLE.equals(updateUserDto.getStatus())) {
                needKickout = true;
            }
        }

        // 4. 密码修改逻辑
        if (StringUtils.hasText(updateUserDto.getPassword())) {
            user.setPassword(passwordEncoder.encode(updateUserDto.getPassword()));
            needKickout = true; // 修改了密码，必须强制踢下线
        } else {
            user.setPassword(null); // MyBatis-Plus 特性：设为null的字段不会去更新数据库
        }

        // 5. 更新基础信息
        if (!updateById(user)) {
            throw new SystemException(AppHttpCodeEnum.SYSTEM_ERROR, "用户不存在或更新失败");
        }

        // 6. 角色分配逻辑 (只有超管能改别人的角色，超管不能改超管的角色)
        List<Long> roleIds = updateUserDto.getRoleIds();
        if (roleIds != null && isSuperAdmin && !isTargetSuperAdmin) {
            if (!roleIds.isEmpty()) {
                long count = roleService.lambdaQuery().in(Role::getId, roleIds).count();
                if (count != roleIds.size()) {
                    throw new SystemException(AppHttpCodeEnum.SYSTEM_ERROR, "检测到非法角色ID，请刷新页面");
                }
            }

            userRoleService.lambdaUpdate().eq(UserRole::getUserId, user.getId()).remove();

            if (!roleIds.isEmpty()) {
                List<UserRole> userRoles = roleIds.stream()
                        .map(roleId -> new UserRole(user.getId(), roleId))
                        .collect(Collectors.toList());
                userRoleService.saveBatch(userRoles);
            }
            needKickout = true; // 角色发生变动，踢出下线以刷新权限
        }

        // 7. 🌟 【无感续期与强制下线闭环】
        if (needKickout) {
            // 权限变动、账号停用或密码被改，统统踢出下线
            userSessionService.clearUserSessions(user.getId());
        } else {
            // 仅仅是修改了基本信息，同步更新 Redis Session
            String redisKey = SystemConstants.REDIS_BLOG_LOGIN_KEY + user.getId();
            LoginUser loginUser = redisCache.getCacheObject(redisKey);
            if (loginUser != null) {
                User fullUser = getById(user.getId());
                loginUser.setUser(fullUser);
                long expire = redisCache.getExpire(redisKey);
                redisCache.setCacheObject(redisKey, loginUser, expire > 0 ? (int) expire : 86400, TimeUnit.SECONDS);
            }
        }

        return true;
    }

    /**
     * 后台：批量删除用户
     * @param userIds
     * @return boolean
     */
    @Override
    @Transactional(rollbackFor = Exception.class) // 🌟 确保事务生效
    public boolean deleteUser(Set<Long> userIds) {
        if (userIds == null || userIds.isEmpty()) {
            return true;
        }

        // 1. 安全校验
        if (userIds.contains(SecurityUtils.getUserId())) {
            throw new SystemException(AppHttpCodeEnum.SYSTEM_ERROR, "不能删除当前你正在登录的用户");
        }
        if (userIds.contains(SystemConstants.ADMIN_ID)) {
            throw new SystemException(AppHttpCodeEnum.SYSTEM_ERROR, "不允许删除超级管理员");
        }

        // 🌟 核心修复：清理 sys_user_role 中间表，防止产生无主孤儿关联
        userRoleService.lambdaUpdate()
                .in(UserRole::getUserId, userIds)
                .remove();

        // 2. 数据库删除
        boolean success = removeByIds(userIds);

        // 3. 循环调用单人清理逻辑
        if (success) {
            for (Long uid : userIds) {
                userSessionService.clearUserSessions(uid);
            }
        }
        return success;
    }

    /**
     * 后台：修改用户状态
     * @param changeUserStatusDto
     * @return boolean
     */
    @Override
    public boolean changeUserStatus(ChangeUserStatusDto changeUserStatusDto) {
        // 1. 禁止禁用超级管理员和自己
        if (SystemConstants.ADMIN_ID.equals(changeUserStatusDto.getUserId())) {
            throw new SystemException(AppHttpCodeEnum.SYSTEM_ERROR, "不能停用超级管理员");
        }
        if (Objects.equals(SecurityUtils.getUserId(), changeUserStatusDto.getUserId())) {
            throw new SystemException(AppHttpCodeEnum.SYSTEM_ERROR, "不能停用当前登录账户");
        }

        // 2. 数据库更新
        User user = new User();
        user.setId(changeUserStatusDto.getUserId());
        user.setStatus(changeUserStatusDto.getStatus());

        // updateById 会触发自动填充，更新 update_time 和 update_by
        // MyBatis Plus 默认策略是忽略 null 字段，所以这里只会更新 status 和审计字段
        boolean success = updateById(user);

        // 3. 如果操作是"禁用"，必须立即踢人下线
        if (success && SystemConstants.STATUS_DISABLE.equals(changeUserStatusDto.getStatus())) {
            // 清除双端登录 Token
            userSessionService.clearUserSessions(changeUserStatusDto.getUserId());
        }
        return success;
    }

    /**
     * 前台：修改用户密码
     * @param updatePwdDto
     * @return boolean
     */
    @Override
    public boolean updatePassword(UpdatePwdDto updatePwdDto) {
        Long userId = SecurityUtils.getUserId();
        User user = getById(userId);

        // 1. 校验旧密码是否正确
        if (!passwordEncoder.matches(updatePwdDto.getOldPassword(), user.getPassword())) {
            throw new SystemException(AppHttpCodeEnum.SYSTEM_ERROR, "旧密码不正确");
        }

        // 2. 校验新密码不能与旧密码相同
        if (passwordEncoder.matches(updatePwdDto.getNewPassword(), user.getPassword())) {
            throw new SystemException(AppHttpCodeEnum.SYSTEM_ERROR, "新密码不能与旧密码相同");
        }

        // 3. 更新密码
        String encodedPassword = passwordEncoder.encode(updatePwdDto.getNewPassword());
        boolean updateSuccess = lambdaUpdate()
                .eq(User::getId, userId)
                .set(User::getPassword, encodedPassword)
                .update();

        // 4. 密码修改成功，强制清空当前用户的 Redis 会话，踢出下线
        if (updateSuccess) {
            userSessionService.clearUserSessions(userId);
        }

        return updateSuccess;
    }
}
