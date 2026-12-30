package com.celerix.blog.core.handler.mybatisplus;

import com.baomidou.mybatisplus.core.handlers.MetaObjectHandler;
import com.celerix.blog.core.utils.SecurityUtils;
import org.apache.ibatis.reflection.MetaObject;
import org.springframework.stereotype.Component;
import java.util.Date;

@Component
public class MyMetaObjectHandler implements MetaObjectHandler {
    @Override
    public void insertFill(MetaObject metaObject) {
        Long userId = null;
        try {
            userId = SecurityUtils.getUserId();
        } catch (Exception e) {
            // 匿名操作或未登录时，userId 为 -1 或 null
            userId = -1L;
        }
        // 默认头像设置
        if (getFieldValByName("avatar", metaObject) == null) {
            setFieldValByName("avatar", "http://www.example.org/avatar/default-avatar.jpg", metaObject);
        }
        this.setFieldValByName("createTime", new Date(), metaObject);
        this.setFieldValByName("createBy", userId, metaObject);
        this.setFieldValByName("updateTime", new Date(), metaObject);
        this.setFieldValByName("updateBy", userId, metaObject);
    }

    @Override
    public void updateFill(MetaObject metaObject) {
        this.setFieldValByName("updateTime", new Date(), metaObject);
        try {
            this.setFieldValByName("updateBy", SecurityUtils.getUserId(), metaObject);
        } catch (Exception e) {}
    }
}