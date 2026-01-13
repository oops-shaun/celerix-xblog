package com.celerix.blog.core.domain.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
//@ApiModel(description = "标签Dto")
public class TagListDto {

    //标签名
    private String name;

    //备注
    private String remark;
}
