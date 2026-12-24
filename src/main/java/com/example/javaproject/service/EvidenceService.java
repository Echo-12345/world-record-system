package com.example.javaproject.service;

import com.example.javaproject.dto.EvidenceItem;
import com.example.javaproject.exception.BusinessException;
import com.example.javaproject.util.HashUtil;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.util.UUID;

@Service
public class EvidenceService {

    @Value("${file.upload-dir:upload}")
    private String uploadDir;

    public EvidenceItem store(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException("请选择要上传的文件");
        }
        long max = 50L * 1024 * 1024;
        if (file.getSize() > max) {
            throw new BusinessException("单个证据文件不能超过 50MB");
        }
        try {
            File dir = new File(uploadDir);
            if (!dir.exists() && !dir.mkdirs()) {
                throw new BusinessException("创建上传目录失败");
            }
            String original = file.getOriginalFilename();
            String ext = "";
            if (original != null && original.contains(".")) {
                ext = original.substring(original.lastIndexOf('.'));
            }
            String savedName = UUID.randomUUID().toString().replace("-", "") + ext;
            File dest = new File(dir, savedName);
            file.transferTo(dest.toPath());

            EvidenceItem item = new EvidenceItem();
            item.setFileName(original);
            item.setFilePath(dest.getAbsolutePath());
            item.setFileType(file.getContentType());
            item.setFileSize(file.getSize());
            item.setSha256(HashUtil.sha256(dest));
            return item;
        } catch (IOException e) {
            throw new BusinessException("文件保存失败: " + e.getMessage());
        }
    }
}
