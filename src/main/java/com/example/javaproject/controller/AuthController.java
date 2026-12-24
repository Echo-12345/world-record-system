package com.example.javaproject.controller;

import com.example.javaproject.dto.LoginRequest;
import com.example.javaproject.dto.LoginResponse;
import com.example.javaproject.dto.RegisterRequest;
import com.example.javaproject.dto.Result;
import com.example.javaproject.entity.SysUser;
import com.example.javaproject.service.AuthService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    @Autowired
    private AuthService authService;

    @PostMapping("/login")
    public Result<LoginResponse> login(@RequestBody LoginRequest req) {
        return Result.ok("登录成功", authService.login(req));
    }

    @PostMapping("/register")
    public Result<SysUser> register(@RequestBody RegisterRequest req) {
        return Result.ok("注册成功", authService.register(req));
    }
}
