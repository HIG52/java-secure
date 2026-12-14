package com.example.user.mapper;

import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

public interface UserMapper {

    @Select("SELECT USER_NM FROM USERS WHERE USER_ID = #{id}")
    String name(@Param("id") String id);
}
