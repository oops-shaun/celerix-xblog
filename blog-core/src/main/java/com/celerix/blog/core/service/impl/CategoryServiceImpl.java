package com.celerix.blog.core.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.celerix.blog.core.domain.entity.Category;
import com.celerix.blog.core.domain.vo.CategoryVo;
import com.celerix.blog.core.mapper.CategoryMapper;
import com.celerix.blog.core.service.CategoryService;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 文章分类表(Category)表服务实现类
 *
 * @author celerix
 * @since 2025-11-30 16:24:51
 */
@Service("categoryService")
public class CategoryServiceImpl extends ServiceImpl<CategoryMapper, Category> implements CategoryService {

    @Override
    public List<CategoryVo> getCategoryList() {
        // 查询正式发布文章的分类ID

        return List.of();
    }
}
