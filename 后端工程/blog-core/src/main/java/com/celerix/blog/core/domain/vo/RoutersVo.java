package com.celerix.blog.core.domain.vo;

import com.celerix.blog.core.domain.entity.Menu;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Set;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class RoutersVo {
    private Set<Menu> menus;
}
