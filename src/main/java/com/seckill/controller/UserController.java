package com.seckill.controller;

import com.seckill.dto.LoginDTO;
import com.seckill.dto.LoginVO;
import com.seckill.dto.Result;
import com.seckill.entity.User;
import com.seckill.service.UserService;
import com.seckill.util.JwtUtil;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;

@RestController
@RequestMapping("/user")
public class UserController {
    @Resource
    private UserService userService;

    @Resource
    private JwtUtil jwtUtil;

    @PostMapping("/register")
    public Result<User> register(@RequestBody LoginDTO dto){
        User user= userService.register(dto.getNickname(),dto.getPhone(),dto.getPassword());
        return Result.ok(user);
    }
    @PostMapping("/login")
    public Result<LoginVO> login(@RequestBody LoginDTO dto){
        User user = userService.login(dto.getPhone(), dto.getPassword());
        String token = jwtUtil.generateToken(user.getId());
        LoginVO vo = LoginVO.builder()
                .id(user.getId())
                .nickname(user.getNickname())
                .phone(user.getPhone())
                .token(token)
                .build();
        return Result.ok(vo);
    }
}
