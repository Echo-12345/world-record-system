package com.example.javaproject.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.javaproject.dto.Result;
import com.example.javaproject.entity.SysUser;
import com.example.javaproject.exception.BusinessException;
import com.example.javaproject.mapper.SysUserMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/users")
public class UserController {

    @Autowired
    private SysUserMapper sysUserMapper;

    @GetMapping
    public Result<List<SysUser>> list(@RequestParam(required = false) String role,
                                      @RequestParam(required = false) String keyword) {
        LambdaQueryWrapper<SysUser> qw = new LambdaQueryWrapper<SysUser>().orderByDesc(SysUser::getId);
        if (StringUtils.hasText(role)) {
            qw.eq(SysUser::getRole, role);
        }
        if (StringUtils.hasText(keyword)) {
            qw.and(w -> w.like(SysUser::getUsername, keyword).or().like(SysUser::getRealName, keyword));
        }
        List<SysUser> users = sysUserMapper.selectList(qw);
        users.forEach(u -> u.setPassword(null));
        return Result.ok(users);
    }

    @PutMapping("/{id}/role")
    public Result<Void> changeRole(@PathVariable Long id, @RequestBody SysUser req) {
        SysUser user = sysUserMapper.selectById(id);
        if (user == null) {
            throw new BusinessException("用户不存在");
        }
        user.setRole(req.getRole());
        sysUserMapper.updateById(user);
        return Result.ok("已修改角色");
    }

    @PutMapping("/{id}/status")
    public Result<Void> changeStatus(@PathVariable Long id, @RequestBody SysUser req) {
        SysUser user = sysUserMapper.selectById(id);
        if (user == null) {
            throw new BusinessException("用户不存在");
        }
        user.setStatus(req.getStatus());
        sysUserMapper.updateById(user);
        return Result.ok("已更新状态");
    }
}
