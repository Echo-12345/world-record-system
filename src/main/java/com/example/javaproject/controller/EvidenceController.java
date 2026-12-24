package com.example.javaproject.controller;

import com.example.javaproject.dto.EvidenceItem;
import com.example.javaproject.dto.Result;
import com.example.javaproject.entity.Evidence;
import com.example.javaproject.exception.BusinessException;
import com.example.javaproject.security.SecurityUtil;
import com.example.javaproject.service.EvidenceService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.FileSystemResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

@RestController
@RequestMapping("/api/evidence")
public class EvidenceController {

    @Autowired
    private EvidenceService evidenceService;

    @PostMapping("/upload")
    public Result<EvidenceItem> upload(@RequestParam("file") MultipartFile file) {
        return Result.ok("上传成功", evidenceService.store(file));
    }

    @GetMapping("/{id}/download")
    public ResponseEntity<FileSystemResource> download(@PathVariable Long id) {
        Evidence evidence = evidenceService.getAccessibleEvidence(
                id, SecurityUtil.currentUserId(), SecurityUtil.currentRole());

        File file = new File(evidence.getFilePath());
        if (!file.exists() || !file.isFile()) {
            throw new BusinessException("证据文件不存在或已被删除");
        }

        String fileName = evidence.getFileName() == null || evidence.getFileName().isBlank()
                ? "evidence"
                : evidence.getFileName();
        String encoded = URLEncoder.encode(fileName, StandardCharsets.UTF_8).replace("+", "%20");

        String disposition = "attachment";
        MediaType mediaType = MediaType.APPLICATION_OCTET_STREAM;
        if (evidence.getFileType() != null && !evidence.getFileType().isBlank()) {
            try {
                mediaType = MediaType.parseMediaType(evidence.getFileType());
                if (!MediaType.APPLICATION_OCTET_STREAM.includes(mediaType)) {
                    disposition = "inline";
                }
            } catch (Exception ignored) {
                disposition = "attachment";
            }
        }

        HttpHeaders headers = new HttpHeaders();
        headers.set(HttpHeaders.CONTENT_DISPOSITION, disposition + "; filename*=UTF-8''" + encoded);

        return ResponseEntity.ok()
                .headers(headers)
                .contentType(mediaType)
                .body(new FileSystemResource(file));
    }
}