package com.celerix.blog.core.convert;

import com.celerix.blog.core.domain.dto.AddCategoryDto;
import com.celerix.blog.core.domain.dto.UpdateCategoryDto;
import com.celerix.blog.core.domain.entity.Category;
import com.celerix.blog.core.domain.vo.CategoryDetailVo;
import com.celerix.blog.core.domain.vo.CategoryVo;
import org.mapstruct.Mapper;

import java.util.List;

@Mapper(componentModel = "spring")
public interface CategoryConverter {

    CategoryVo toCategoryVo(Category category);

    CategoryDetailVo toCategoryDetailVo(Category category);

    List<CategoryDetailVo> toCategoryDetailVoList(List<Category> categories);

    List<CategoryVo> toCategoryVoList(List<Category> categories);

    Category toCategory(CategoryVo categoryVo);

    Category toCategory(UpdateCategoryDto updateCategoryDto);

    Category toCategory(AddCategoryDto addCategoryDto);


}
