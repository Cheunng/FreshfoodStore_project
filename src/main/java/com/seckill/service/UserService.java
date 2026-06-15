package com.seckill.service;

import com.seckill.exception.BizException;
import com.seckill.entity.User;
import com.seckill.mapper.UserMapper;
import com.seckill.util.MD5Util;
import org.springframework.stereotype.Service;
import javax.annotation.Resource;

@Service
public class UserService {
    @Resource
    private UserMapper userMapper;
    public User register(String nickname, String phone,String rawPassword){
        User exist=userMapper.selectByPhone(phone);
        if(exist!=null){
            throw new BizException("该手机号已注册");
        }
        String salt= MD5Util.generateSalt();
        String encryptedPassword=MD5Util.md5(rawPassword,salt);
        User user = new User();
        user.setNickname(nickname);
        user.setPhone(phone);
        user.setPassword(encryptedPassword);
        user.setSalt(salt);

        userMapper.insert(user);
        return user;
    }
    public User login(String phone,String rawPassword){
        User user=userMapper.selectByPhone(phone);
        if(user==null){
            throw new BizException("用户不存在");
        }
        String salt= user.getSalt();
        String dbPassword=user.getPassword();

        if(!MD5Util.verify(rawPassword,salt,dbPassword)){
            throw new BizException("密码错误");
        }
        return user;
    }
}
