package com.celerix.blog.core.convert;
import com.celerix.blog.core.domain.dto.AddMenuDto;
import com.celerix.blog.core.domain.dto.UpdateMenuDto;
import com.celerix.blog.core.domain.entity.Menu;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface MenuConverter {

    Menu toMenu(AddMenuDto addMenuDto);
    Menu toMenu(UpdateMenuDto updateMenuDto);
}
