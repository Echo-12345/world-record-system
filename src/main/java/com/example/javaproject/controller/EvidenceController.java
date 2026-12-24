package com.example.javaproject.controller;

import com.example.javaproject.dto.EvidenceItem;
import com.example.javaproject.dto.Result;
import com.example.javaproject.service.EvidenceService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/evidence")
public class EvidenceController {

    @Autowired
    private EvidenceService evidenceService;

    @PostMapping("/upload")
    public Result<EvidenceItem> upload(@RequestParam("file") MultipartFile file) {
        return Result.ok("上传成功", evidenceService.store(file));
    }
}
