package com.example.javaproject.service;

import com.example.javaproject.dto.EvidenceItem;
import com.example.javaproject.entity.ChallengeApplication;
import com.example.javaproject.entity.Evidence;
import com.example.javaproject.exception.BusinessException;
import com.example.javaproject.mapper.ChallengeApplicationMapper;
import com.example.javaproject.mapper.EvidenceMapper;
import com.example.javaproject.util.HashUtil;
import org.springframework.beans.factory.annotation.Autowired;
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

    @Autowired
    private EvidenceMapper evidenceMapper;
    @Autowired
    private ChallengeApplicationMapper applicationMapper;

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

    /**
     * 根据当前用户角色校验是否允许查看证据：
     * - 挑战者只能查看自己申请的证据
     * - 审核员和管理员可以查看所有申请的证据
     */
    public Evidence getAccessibleEvidence(Long id, Long userId, String role) {
        Evidence evidence = evidenceMapper.selectById(id);
        if (evidence == null) {
            throw new BusinessException("证据不存在");
        }
        ChallengeApplication application = applicationMapper.selectById(evidence.getApplicationId());
        if (application == null) {
            throw new BusinessException("证据关联的申请不存在");
        }
        if ("CHALLENGER".equals(role) && !application.getApplicantId().equals(userId)) {
            throw new BusinessException("无权查看该证据");
        }
        return evidence;
    }
}