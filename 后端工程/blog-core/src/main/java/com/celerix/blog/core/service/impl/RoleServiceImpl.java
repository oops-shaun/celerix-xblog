package com.celerix.blog.core.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.celerix.blog.core.constants.SystemConstants;
import com.celerix.blog.core.convert.RoleConverter;
import com.celerix.blog.core.domain.dto.ChangeRoleStatusDto;
import com.celerix.blog.core.domain.dto.RoleDto;
import com.celerix.blog.core.domain.entity.Role;
import com.celerix.blog.core.domain.entity.RoleMenu;
import com.celerix.blog.core.domain.entity.User;
import com.celerix.blog.core.domain.vo.PageVo;
import com.celerix.blog.core.domain.vo.RoleVo;
import com.celerix.blog.core.enums.AppHttpCodeEnum;
import com.celerix.blog.core.exception.SystemException;
import com.celerix.blog.core.mapper.RoleMapper;
import com.celerix.blog.core.mapper.RoleMenuMapper;
import com.celerix.blog.core.mapper.UserRoleMapper;
import com.celerix.blog.core.service.RoleMenuService;
import com.celerix.blog.core.service.RoleService;
import com.celerix.blog.core.service.UserService;
import com.celerix.blog.core.service.UserSessionService;
import com.celerix.blog.core.utils.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.util.*;

/**
 * 角色表(Role)表服务实现类
 *
 * @author celerix
 * @since 2026-01-11 21:48:19
 */
@Service("roleService")
@RequiredArgsConstructor
public class RoleServiceImpl extends ServiceImpl<RoleMapper, Role> implements RoleService {

    private final RoleConverter roleConverter;
    private final UserRoleMapper userRoleMapper;
    private final RoleMapper roleMapper;
    private final RoleMenuMapper roleMenuMapper;
    private final RoleMenuService roleMenuService;
    private final UserSessionService userSessionService;

    @Override
    public Set<String> selectRoleKeyByUserId(Long id) {
        // 判断是否是管理员 如果是返回集合中只需要有admin
        if(SecurityUtils.isAdmin()){
            Set<String> roleKeys = new HashSet<>();
            roleKeys.add("admin");
            return roleKeys;
        }
        // 否则查询用户所具有的角色信息
        return getBaseMapper().selectRoleKeyByUserId(id);
    }

    @Override
    public PageVo list(Integer pageNum, Integer pageSize, String name, String status) {
        LambdaQueryWrapper<Role> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper
                .like(StringUtils.hasText(name),Role::getRoleName,name)
                .eq(StringUtils.hasText(status), Role::getStatus, status);

        Page<Role> page = new Page<>(pageNum, pageSize);
        page(page, queryWrapper);

        PageVo pageVo = new PageVo(page.getRecords(), page.getTotal());
        return pageVo;
    }

    @Override
    public RoleVo roleDetail(Integer roleId) {
        Role role = getById(roleId);
        RoleVo roleVo = roleConverter.toRoleVo(role);

        // 【新增逻辑】查询当前角色关联的菜单ID列表
        // 注意：roleId 入参是 Integer，Mapper 需要 Long，做一下类型转换
        List<Long> menuIds = roleMenuMapper.selectMenuIdsByRoleId(Long.valueOf(roleId));
        roleVo.setMenuIds(menuIds);

        return roleVo;
    }

    @Override
    @Transactional
    public boolean addRole(RoleDto roleDto) {

        // 唯一性校验
        boolean exists = lambdaQuery()
                .eq(Role::getRoleKey, roleDto.getRoleKey())
                .eq(Role::getDelFlag, 0)
                .exists();
        if (exists) throw new SystemException(AppHttpCodeEnum.SYSTEM_ERROR, "权限字符已存在");

        // 保存角色
        Role role = roleConverter.toRole(roleDto);
        save(role);

        // 保存角色-菜单关联
        saveRoleMenus(role.getId(), roleDto.getMenuIds());

        return true;

    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean updateRole(RoleDto roleDto) {

        // 唯一性校验（排除自身）
        boolean exists = lambdaQuery()
                .eq(Role::getRoleKey, roleDto.getRoleKey())
                .eq(Role::getDelFlag, 0)
                .ne(Role::getId, roleDto.getId())
                .exists();
        if (exists) throw new SystemException(AppHttpCodeEnum.SYSTEM_ERROR, "权限字符已存在");

        // 更新角色基本信息
        Role role = roleConverter.toRole(roleDto);
        updateById(role);

        // 删除旧菜单绑定
        roleMenuService.lambdaUpdate()
                .eq(RoleMenu::getRoleId, role.getId())
                .remove();

        // 保存新菜单绑定
        saveRoleMenus(role.getId(), roleDto.getMenuIds());

        // 🌟 【核心修复】：角色权限发生变更，必须强制踢出拥有该角色的所有在线用户，防止越权
        List<Long> userIds = userRoleMapper.selectUserIdsByRoleId(role.getId());
        if (!CollectionUtils.isEmpty(userIds)) {
            userIds.forEach(userSessionService::clearUserSessions);
        }

        return true;
    }

    /**
     * 批量保存角色-菜单关联关系
     * 不使用 SQL，使用 MP 的 saveBatch
     */
    private void saveRoleMenus(Long roleId, List<Long> menuIds) {
        if (menuIds == null || menuIds.isEmpty()) {
            return;
        }

        List<RoleMenu> list = menuIds.stream()
                .distinct() // 去重
                .map(menuId -> new RoleMenu(roleId, menuId))
                .toList();

        roleMenuService.saveBatch(list);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deleteRole(Set<Long> roleIds) {
        if (roleIds == null || roleIds.isEmpty()) {
            throw new SystemException(AppHttpCodeEnum.SYSTEM_ERROR, "角色ID不能为空");
        }

        // 1. 查询角色信息（一次 IO）
        List<Role> roles = roleMapper.selectList(
                new LambdaQueryWrapper<Role>()
                        .in(Role::getId, roleIds)
                        .eq(Role::getDelFlag, 0)
        );

        if (roles.size() != roleIds.size()) {
            throw new SystemException(AppHttpCodeEnum.SYSTEM_ERROR, "部分角色不存在或已删除");
        }

        // 2. 禁删内置角色 admin（一次过滤，无 SQL）
        List<String> systemRoleNames = roles.stream()
                .filter(r -> SystemConstants.ROLE_ADMIN.equals(r.getRoleKey()))
                .map(Role::getRoleName)
                .toList();

        if (!systemRoleNames.isEmpty()) {
            throw new SystemException(AppHttpCodeEnum.SYSTEM_ERROR, "系统内置角色不能删除：" + systemRoleNames);
        }

        // 3. 批量检查这些角色是否绑定用户（一次 SQL 查询）
        List<Long> usedRoleIds = userRoleMapper.selectUsedRoleIds(roleIds);

        if (!usedRoleIds.isEmpty()) {
            List<String> usedRoleNames = roles.stream()
                    .filter(r -> usedRoleIds.contains(r.getId()))
                    .map(Role::getRoleName)
                    .toList();
            throw new SystemException(AppHttpCodeEnum.SYSTEM_ERROR, "以下角色已绑定用户，无法删除：" + usedRoleNames);
        }

        // 4. 清理中间表角色-菜单关系（一次 SQL）
        roleMenuMapper.deleteByRoleIds(roleIds);

        // 5. 批量逻辑删除角色（一次 SQL）
        int updated = roleMapper.batchLogicalDelete(roleIds);
        if (updated != roleIds.size()) {
            throw new SystemException(AppHttpCodeEnum.SYSTEM_ERROR, "部分角色删除失败，请重试");
        }

        return true;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean changeRoleStatus(ChangeRoleStatusDto changeRoleStatusDto) {
        Long roleId = changeRoleStatusDto.getId();

        // 1. 安全校验：不允许操作超级管理员角色
        if (SystemConstants.ADMIN_ID.equals(roleId)) {
            throw new SystemException(AppHttpCodeEnum.SYSTEM_ERROR, "不允许禁用超级管理员角色");
        }

        // 2. 更新角色状态 (先落库)
        Role role = new Role();
        role.setId(roleId);
        role.setStatus(changeRoleStatusDto.getStatus());
        // 使用 updateById 只更新不为 null 的字段
        boolean updateSuccess = updateById(role);

        // 3. 关联影响处理：如果是"禁用"操作，必须踢出所有拥有该角色的用户
        if (updateSuccess && SystemConstants.STATUS_DISABLE.equals(changeRoleStatusDto.getStatus())) {
            // 3.1 查询该角色关联的所有用户ID
            // 需要在 UserRoleMapper 中实现 selectUserIdsByRoleId
            List<Long> userIds = userRoleMapper.selectUserIdsByRoleId(roleId);

            // 3.2 批量踢人下线
            if (userIds != null && !userIds.isEmpty()) {
                // 使用 forEach 遍历调用 userService 的单人清理方法
                // 这样做的好处是复用了 clearUserSessions 里的事务同步逻辑
                userIds.forEach(userSessionService::clearUserSessions);
            }
        }

        return updateSuccess;
    }
}
