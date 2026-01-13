package com.celerix.blog.admin.controller;

import com.celerix.blog.core.domain.ResponseResult;
import com.celerix.blog.core.domain.dto.AddTagDto;
import com.celerix.blog.core.domain.dto.TagListDto;
import com.celerix.blog.core.domain.dto.UpdateTagDto;
import com.celerix.blog.core.enums.AppHttpCodeEnum;
import com.celerix.blog.core.service.TagService;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Set;

@RestController
@RequiredArgsConstructor
@RequestMapping("/content/tag")
//@Api(tags = "标签管理")
public class TagController {
    private final TagService tagService;

    @GetMapping("/list")
//    @ApiOperation(value = "分页查询标签列表")
    public ResponseResult<?> list(Integer pageNum, Integer pageSize, TagListDto tagListDto) {
        return ResponseResult.okResult(tagService.pageTagList(pageNum, pageSize, tagListDto));
    }
    @GetMapping("/all")
//    @ApiOperation(value = "查询标签列表")
    public ResponseResult<?> listAllTag() {
        return ResponseResult.okResult(tagService.getAllTags());
    }
    @PostMapping
//    @ApiOperation(value = "新增标签")
    public ResponseResult<?> addTag(@RequestBody @Validated AddTagDto addTagDto){
        return tagService.addTag(addTagDto)?ResponseResult.okResult():ResponseResult.errorResult(AppHttpCodeEnum.SYSTEM_ERROR);
    }
    @DeleteMapping("/{tagIds}")
//    @ApiOperation(value = "删除标签")
    public ResponseResult<?> deleteTagByIds(@PathVariable Set<Integer> tagIds){
        return tagService.deleteTagByIds(tagIds)?ResponseResult.okResult():ResponseResult.errorResult(AppHttpCodeEnum.SYSTEM_ERROR);
    }
    @GetMapping("/{tagId}")
//    @ApiOperation(value = "通过id查询标签信息")
    public ResponseResult<?> getTagById(@PathVariable Long tagId) {
        return ResponseResult.okResult(tagService.getTagById(tagId));
    }
    @PutMapping
    public ResponseResult<?> updateTag(@RequestBody @Validated UpdateTagDto updateTagDto){
        return tagService.updateTag(updateTagDto)?ResponseResult.okResult():ResponseResult.errorResult(AppHttpCodeEnum.SYSTEM_ERROR);
    }


}
