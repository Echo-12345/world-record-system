package com.example.javaproject.controller;

import com.example.javaproject.dto.ApplicationDetail;
import com.example.javaproject.dto.ApplicationSubmitRequest;
import com.example.javaproject.dto.Result;
import com.example.javaproject.entity.ChallengeApplication;
import com.example.javaproject.security.SecurityUtil;
import com.example.javaproject.service.ApplicationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/applications")
public class ApplicationController {

    @Autowired
    private ApplicationService applicationService;

    // 提交挑战申请
    @PostMapping
    public Result<ChallengeApplication> submit(@RequestBody ApplicationSubmitRequest req) {
        return Result.ok("提交成功", applicationService.submit(SecurityUtil.currentUserId(), req));
    }

    // 撤销申请
    @PutMapping("/{id}/withdraw")
    public Result<Void> withdraw(@PathVariable Long id) {
        applicationService.withdraw(SecurityUtil.currentUserId(), id);
        return Result.ok("撤销成功");
    }

    // 审核员受理（已提交 -> 审核中）
    @PutMapping("/{id}/review")
    public Result<ChallengeApplication> review(@PathVariable Long id) {
        return Result.ok("已受理", applicationService.acceptReview(id));
    }

    // 我的申请
    @GetMapping("/my")
    public Result<List<ApplicationDetail>> my() {
        return Result.ok(applicationService.myApplications(SecurityUtil.currentUserId()));
    }

    // 待审核申请
    @GetMapping("/pending")
    public Result<List<ApplicationDetail>> pending() {
        return Result.ok(applicationService.pendingApplications());
    }

    // 申请详情（含证据）
    @GetMapping("/{id}")
    public Result<ApplicationDetail> detail(@PathVariable Long id) {
        return Result.ok(applicationService.detail(SecurityUtil.currentUserId(), SecurityUtil.currentRole(), id));
    }
}
