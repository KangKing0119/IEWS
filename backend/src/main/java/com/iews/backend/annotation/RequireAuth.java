package com.iews.backend.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 需要认证的接口注解
 * 标记需要JWT认证的接口
 */
@Target({ElementType.METHOD, ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
public @interface RequireAuth {
    /**
     * 是否需要管理员权限
     * @return true表示需要管理员权限，false表示只需要用户认证
     */
    boolean requireAdmin() default false;
}
