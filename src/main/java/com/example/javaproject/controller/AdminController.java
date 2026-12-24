package com.example.javaproject.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.javaproject.dto.Result;
import com.example.javaproject.entity.ChallengeApplication;
import com.example.javaproject.mapper.ChallengeApplicationMapper;
import com.example.javaproject.mapper.RecordMapper;
import com.example.javaproject.mapper.SysUserMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/admin")
public class AdminController {

    @Autowired
    private SysUserMapper sysUserMapper;
    @Autowired
    private RecordMapper recordMapper;
    @Autowired
    private ChallengeApplicationMapper applicationMapper;

    @GetMapping("/stats")
    public Result<Map<String, Object>> stats() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("userCount", sysUserMapper.selectCount(null));
        m.put("recordCount", recordMapper.selectCount(null));
        m.put("applicationCount", applicationMapper.selectCount(null));
        m.put("pendingCount", applicationMapper.selectCount(new LambdaQueryWrapper<ChallengeApplication>()
                .in(ChallengeApplication::getStatus, "SUBMITTED", "UNDER_REVIEW")));
        return Result.ok(m);
    }
}
