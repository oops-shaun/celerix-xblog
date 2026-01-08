package com.celerix.blog.core.domain.dto;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

/**
 * 友链表(Link)表实体类
 *
 * @author celerix
 * @since 2025-12-22 22:53:39
 */
@SuppressWarnings("serial")
@Data
@AllArgsConstructor
@NoArgsConstructor
public class SubmitLinkDto {

// 网站名称
    private String name;
// 网站Logo
    private String logo;
// 描述
    private String description;
// 网站地址
    private String address;


}
