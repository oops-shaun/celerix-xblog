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
public class UserDetailVo {

    // 主键ID@TableId
    private Long id;
    // 用户名
    private String userName;
    // 昵称
    private String nickName;
    // 状态(0正常, 1停用)
    private String status;
    // 邮箱
    private String email;
    // 手机号
    private String phonenumber;
    // 性别(0男, 1女, 2未知)
    private String sex;
    // 默认头像
    private String avatar;
    // 备注
    private String remark;

    /** 拥有的角色 ID 列表（checkedKeys） */
    private List<RoleSimpleVo> roles;

}
