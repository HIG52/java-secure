package com.example.user.mapper;

import java.util.List;

import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

public interface UserMapper {

    @Select("SELECT * FROM USERS ORDER BY ${sort}")
    List<String> list(@Param("sort") String sort);
}
