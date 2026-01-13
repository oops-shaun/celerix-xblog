package com.celerix.blog.core.domain.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.util.List;

/**
 * 用户表(User)表实体类
 *
 * @author celerix
 * @since 2025-11-21 22:34:12
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class UserVo {

    private Long id;

    private String userName;

    private String nickName;

    private String status;

    private String email;

    private String phonenumber;

    private String sex;

    private String avatar;

    /** 拥有的角色 ID 列表（checkedKeys） */
    private List<Long> roleIds;

    /** 所有角色列表（用于前端下拉展示） */
    private List<RoleSimpleVo> roles;

}
