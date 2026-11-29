package com.example.blog.enums;

public enum Roles {
    ROLE_VISITOR,//只有访问权限
    ROLE_TEMPORARY,//临时权限-验证码重定向
    ROLE_PILOT,//只有修改和发布
    ROLE_MECHANIC,//维护和审核
    ROLE_CAPTAIN,//全部权限
}
