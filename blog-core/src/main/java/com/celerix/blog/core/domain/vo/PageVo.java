package com.celerix.blog.core.domain.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.util.List;

// MP分页vo
@Data
@NoArgsConstructor
@AllArgsConstructor
public class PageVo {
    private List<?> rows; // 数据列表
    private Long total; // 总记录数
}
