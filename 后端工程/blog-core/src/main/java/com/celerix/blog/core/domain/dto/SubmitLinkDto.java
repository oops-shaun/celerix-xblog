package com.celerix.blog.core.domain.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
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
@Data
@AllArgsConstructor
@NoArgsConstructor
public class SubmitLinkDto {
    /**
     * 网站名称
     */
    @NotBlank(message = "网站名称不能为空")
    @Size(min = 2, max = 30, message = "网站名称长度必须在2-30个字符之间")
    private String name;

    /**
     * 网站 Logo
     */
    @NotBlank(message = "网站Logo不能为空")
    @Pattern(
            regexp = "^(https?://).+",
            message = "网站Logo必须为合法URL"
    )
    private String logo;

    /**
     * 网站描述
     */
    @NotBlank(message = "网站描述不能为空")
    @Size(min = 5, max = 200, message = "网站描述长度必须在5-200个字符之间")
    private String description;

    /**
     * 网站地址
     */
    @NotBlank(message = "网站地址不能为空")
    @Pattern(
            regexp = "^(https?://).+",
            message = "网站地址必须为合法URL"
    )
    private String address;

}
