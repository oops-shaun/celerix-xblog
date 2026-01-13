package com.celerix.blog.core.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.celerix.blog.core.constants.SystemConstants;
import com.celerix.blog.core.convert.UserConverter;
import com.celerix.blog.core.domain.dto.AddUserDto;
import com.celerix.blog.core.domain.dto.ChangeUserStatusDto;
import com.celerix.blog.core.domain.dto.UpdateUserDto;
import com.celerix.blog.core.domain.dto.UpdateUserInfoDto;
import com.celerix.blog.core.domain.entity.LoginUser;
import com.celerix.blog.core.domain.entity.User;
import com.celerix.blog.core.domain.entity.UserRole;
import com.celerix.blog.core.domain.vo.PageVo;
import com.celerix.blog.core.domain.vo.RoleSimpleVo;
import com.celerix.blog.core.domain.vo.UserInfoVo;
import com.celerix.blog.core.domain.vo.UserVo;
import com.celerix.blog.core.enums.AppHttpCodeEnum;
import com.celerix.blog.core.exception.SystemException;
import com.celerix.blog.core.mapper.RoleMapper;
import com.celerix.blog.core.mapper.UserMapper;
import com.celerix.blog.core.mapper.UserRoleMapper;
import com.celerix.blog.core.service.UserRoleService;
import com.celerix.blog.core.service.UserService;
import com.celerix.blog.core.utils.RedisCache;
import com.celerix.blog.core.utils.SecurityUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;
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

    @Override
    public UserInfoVo userInfo() {
        // 1. 从 SecurityContext 获取当前 userId
        // 注意：因为有 JwtAuthTokenFilter，只要 Token 有效，这里就能取到值
        // 如果 Token 无效，SecurityConfig 会拦截，根本走不到这里
        Authentication authentication = SecurityUtils.getAuthentication();
        // 这里的 getPrincipal() 取决于你在 LoginService 存入 Redis 的对象，以及 Filter 解析出的对象
        // 假设 Filter 解析出的 Principal 是 LoginUser
        Long userId = SecurityUtils.getUserId();

        // 2. 根据 ID 查询最新用户信息 (为了获取最新的昵称/头像)
        User user = getById(userId);

        // 3. 封装成 VO
        UserInfoVo userInfoVo = userConverter.usertoUserInfoVo(user);

        return userInfoVo;
    }

    @Override
    @Transactional
    public boolean updateUserInfoDto(UpdateUserInfoDto updateUserInfoDto) {
        // 修改数据库
        Long userId = SecurityUtils.getUserId();
        LambdaUpdateWrapper<User> updateWrapper = new LambdaUpdateWrapper<>();
        updateWrapper.eq(User::getId, userId)
                        .set(User::getNickName,updateUserInfoDto.getNickName())
                        .set(User::getAvatar,updateUserInfoDto.getAvatar())
                        .set(User::getSex,updateUserInfoDto.getSex())
                        .set(User::getEmail,updateUserInfoDto.getEmail());
        boolean update_opr = update(updateWrapper);
        if (update_opr){
            // 更新Redis
            String redisKey = SystemConstants.REDIS_BLOG_LOGIN_KEY + userId;
            LoginUser loginUser = redisCache.getCacheObject(redisKey);
            if (loginUser != null) {
                // 更新 LoginUser 中的 User 信息
                // 注意：这里不能直接用 userDto 覆盖，因为 userDto 字段不全
                // 我们可以只更新变动的字段，或者重新查一遍 DB (为了稳妥，查 DB 最准)
                User updatedUser = getById(userId);
                loginUser.setUser(updatedUser);

                // 4.3 写回 Redis (保持原有的过期时间)
                // 获取剩余过期时间
                long expire = redisCache.getExpire(redisKey);
                if (expire > 0) {
                    redisCache.setCacheObject(redisKey, loginUser, (int) expire, TimeUnit.SECONDS);
                } else {
                    // 如果恰好过期了或者没取到，给个默认值，比如 24 小时
                    redisCache.setCacheObject(redisKey, loginUser, 24, TimeUnit.HOURS);
                }
                log.info("用户ID：{} 更新用户信息成功！", userId);
                return true;
            }
        }else {
            log.error("用户ID：{} 更新用户信息失败！", userId);
        }
        return false;
    }

    @Override
    public PageVo list(Integer pageNum, Integer pageSize) {
        List<User> users = list();
        Page<User> usersPage = new Page<>(pageNum, pageSize);
        usersPage.setRecords(users);
        page(usersPage);
        PageVo pageVo = new PageVo(usersPage.getRecords(), usersPage.getTotal());
        return pageVo;
    }

    @Override
    public UserVo userDetail(Long userId) {
        // 查询用户基本信息（lambda 自带逻辑删除处理）
        User user = lambdaQuery()
                .eq(User::getId, userId)
                .eq(User::getDelFlag, 0)
                .one();

        if (user == null) {
            throw new SystemException(AppHttpCodeEnum.SYSTEM_ERROR, "用户不存在");
        }

        UserVo vo = userConverter.toUserVo(user);

        // 查询全部角色（必要时用 Mapper SQL）
        List<RoleSimpleVo> allRoles = roleMapper.selectAllRoles();

        // 查询该用户已拥有的角色 ID（必要 SQL）
        List<Long> roleIds = userRoleMapper.selectRoleIdsByUserId(userId);

        vo.setRoles(allRoles);
        vo.setRoleIds(roleIds);

        return vo;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean addUser(AddUserDto addUserDto) {
        // 1. 校验用户名是否重复
        boolean exists = lambdaQuery()
                .eq(User::getUserName, addUserDto.getUserName())
                .eq(User::getDelFlag, 0)
                .exists();

        if (exists) {
            throw new SystemException(AppHttpCodeEnum.SYSTEM_ERROR, "用户名已存在");
        }

        // 2. 创建 User 实体
        User user = userConverter.toUser(addUserDto);


        // 3. 密码加密
        user.setPassword(passwordEncoder.encode(addUserDto.getPassword()));

        // 4. 保存用户
        save(user);

        // 5. 保存用户角色关联
        saveUserRoles(user.getId(), addUserDto.getRoleIds());

        return true;
    }

    private void saveUserRoles(Long userId, List<Long> roleIds) {
        if (roleIds == null || roleIds.isEmpty()) {
            return;
        }

        List<UserRole> list = roleIds.stream()
                .map(roleId -> new UserRole(userId, roleId))
                .collect(Collectors.toList());

        userRoleService.saveBatch(list);
    }

    @Override
    @Transactional(rollbackFor = Exception.class) // 【关键】开启事务，由Spring管理回滚
    public boolean updateUser(UpdateUserDto updateUserDto) {
        User user = userConverter.toUser(updateUserDto);

        // 2. 更新主表 (MyBatis Plus 自动忽略 null 字段)
        updateById(user);

        // 3. 更新角色关联
        List<Long> roleIds = updateUserDto.getRoleIds();

        // 如果 roleIds 不为 null，说明前端提交了角色修改请求（空 list 代表清空角色）
        if (roleIds != null) {
            // 3.1 先清理旧角色
            LambdaQueryWrapper<UserRole> deleteWrapper = new LambdaQueryWrapper<>();
            deleteWrapper.eq(UserRole::getUserId, user.getId());
            userRoleService.remove(deleteWrapper);

            // 3.2 如果列表不为空，再插入新角色
            if (!roleIds.isEmpty()) {
                List<UserRole> userRoles = roleIds.stream()
                        .map(roleId -> new UserRole(user.getId(), roleId))
                        .collect(Collectors.toList());
                userRoleService.saveBatch(userRoles);
            }
        }
        return true;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deleteUser(Set<Long> userIds) {
        // 1. 安全校验：不能删除当前登录用户
        if (userIds.contains(SecurityUtils.getUserId())) {
            throw new SystemException(AppHttpCodeEnum.SYSTEM_ERROR, "不能删除当前你正在登录的用户");
        }

        // 2. 安全校验：不能删除超级管理员
        if (userIds.contains(SystemConstants.ADMIN_ID)) {
            throw new SystemException(AppHttpCodeEnum.SYSTEM_ERROR, "不允许删除超级管理员");
        }

        // 3. 执行逻辑删除
        // 核心变化：我们不再删除 sys_user_role 中的数据
        // MyBatis Plus 会自动执行: UPDATE sys_user SET del_flag = 1 WHERE id IN (...)
        // 这样如果未来恢复用户，其角色关系依然存在
        return removeByIds(userIds);
    }

    @Override
    public boolean changeUserStatus(ChangeUserStatusDto changeUserStatusDto) {
        User user = userConverter.toUser(changeUserStatusDto);
        return updateById(user);
    }

}
