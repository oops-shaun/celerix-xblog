package com.celerix.blog.core.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.celerix.blog.core.domain.entity.Category;
import com.celerix.blog.core.domain.vo.CategoryVo;

import java.util.List;


/**
 * 文章分类表(Category)表服务接口
 *
 * @author celerix
 * @since 2025-11-30 16:24:51
 */
public interface CategoryService extends IService<Category> {

    List<CategoryVo> getCategoryList();
}

