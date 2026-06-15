package com.seckill.entity;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class User {
    private Long id;
    private String phone;
    private String nickname;
    private String password;
    private String salt;
    private LocalDateTime createTime;
}
