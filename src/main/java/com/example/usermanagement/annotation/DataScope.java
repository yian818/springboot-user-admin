package com.example.usermanagement.annotation;

import java.lang.annotation.*;

@Target({ElementType.METHOD, ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface DataScope {

    DataScopeType type() default DataScopeType.DEPT_AND_SELF;

    String deptField() default "deptId";

    String createByField() default "createBy";

    enum DataScopeType {
        ALL,
        DEPT_ONLY,
        DEPT_AND_CHILD,
        SELF_ONLY,
        DEPT_AND_SELF
    }
}