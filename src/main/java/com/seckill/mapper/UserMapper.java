package com.seckill.mapper;

import com.seckill.entity.User;
import org.apache.ibatis.annotations.Param;

public interface UserMapper {
    User selectByPhone(@Param("phone") String phone);
    int insert(User user);
    User selectById(@Param("id") Long id);
}
