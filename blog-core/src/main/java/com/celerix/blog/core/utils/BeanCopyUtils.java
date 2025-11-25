package com.celerix.blog.core.utils;

import org.springframework.beans.BeanUtils;
import org.springframework.util.CollectionUtils;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Bean拷贝工具类
 * 封装 Spring BeanUtils，增加泛型支持和空值处理
 */
public class BeanCopyUtils {

    // 私有构造方法，防止外部实例化
    private BeanCopyUtils() {
    }

    /**
     * 单个对象拷贝
     *
     * @param source      源对象
     * @param targetClass 目标类 Class 对象
     * @param <V>         目标泛型
     * @return 目标对象
     */
    public static <V> V copyBean(Object source, Class<V> targetClass) {
        // 1. 健壮性判断：源对象为空，直接返回 null
        if (source == null) {
            return null;
        }

        // 2. 健壮性判断：目标类为空，抛出异常或返回 null
        if (targetClass == null) {
            throw new IllegalArgumentException("Target class must not be null");
        }

        V result = null;
        try {
            // 3. 使用反射创建目标对象
            // 相比 class.newInstance()，使用 getDeclaredConstructor().newInstance() 更推荐
            // 它可以处理私有构造器（配合 setAccessible），且异常处理更完善
            result = targetClass.getDeclaredConstructor().newInstance();

            // 4. 执行属性拷贝
            BeanUtils.copyProperties(source, result);
        } catch (Exception e) {
            // 5. 异常处理：捕获反射异常，包装为运行时异常抛出，避免污染业务代码
            throw new RuntimeException("Bean copy failed: " + e.getMessage(), e);
        }
        return result;
    }

    /**
     * 列表对象拷贝
     *
     * @param sourceList  源列表
     * @param targetClass 目标类 Class 对象
     * @param <S>         源泛型
     * @param <V>         目标泛型
     * @return 目标列表
     */
    public static <S, V> List<V> copyBeanList(List<S> sourceList, Class<V> targetClass) {
        // 1. 健壮性判断：集合为空，返回空集合，防止 Stream 报空指针
        if (CollectionUtils.isEmpty(sourceList)) {
            return Collections.emptyList();
        }

        // 2. 流式处理
        return sourceList.stream()
                .map(source -> copyBean(source, targetClass))
                .collect(Collectors.toList());
    }
}