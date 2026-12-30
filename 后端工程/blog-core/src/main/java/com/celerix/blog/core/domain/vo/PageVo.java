package com.celerix.blog.core.domain.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.util.List;

// MP分页vo (升级为泛型版本)
@Data
@NoArgsConstructor
@AllArgsConstructor
public class PageVo<T> {

    // 使用泛型 T 替代 ?
    private List<T> rows; // 数据列表

    private Long total;   // 总记录数
}
