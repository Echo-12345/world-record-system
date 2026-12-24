package com.example.javaproject.controller;

import com.example.javaproject.dto.CertificationRequest;
import com.example.javaproject.dto.Result;
import com.example.javaproject.entity.Record;
import com.example.javaproject.security.SecurityUtil;
import com.example.javaproject.service.CertificationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/applications")
public class CertificationController {

    @Autowired
    private CertificationService certificationService;

    @PostMapping("/{id}/certification")
    public Result<Record> certify(@PathVariable Long id, @RequestBody CertificationRequest req) {
        return Result.ok("认证完成", certificationService.certify(SecurityUtil.currentUserId(), id, req));
    }
}
