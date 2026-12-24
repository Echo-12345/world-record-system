package com.example.javaproject.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.javaproject.dto.CertificationRequest;
import com.example.javaproject.entity.AuditLog;
import com.example.javaproject.entity.CertificationRecord;
import com.example.javaproject.entity.ChallengeApplication;
import com.example.javaproject.entity.Evidence;
import com.example.javaproject.entity.Notification;
import com.example.javaproject.entity.Record;
import com.example.javaproject.entity.SysUser;
import com.example.javaproject.exception.BusinessException;
import com.example.javaproject.mapper.AuditLogMapper;
import com.example.javaproject.mapper.CertificationRecordMapper;
import com.example.javaproject.mapper.ChallengeApplicationMapper;
import com.example.javaproject.mapper.EvidenceMapper;
import com.example.javaproject.mapper.NotificationMapper;
import com.example.javaproject.mapper.RecordMapper;
import com.example.javaproject.mapper.SysUserMapper;
import com.example.javaproject.util.HashUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.File;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class CertificationService {

    @Autowired
    private ChallengeApplicationMapper applicationMapper;
    @Autowired
    private EvidenceMapper evidenceMapper;
    @Autowired
    private RecordMapper recordMapper;
    @Autowired
    private CertificationRecordMapper certificationMapper;
    @Autowired
    private NotificationMapper notificationMapper;
    @Autowired
    private AuditLogMapper auditLogMapper;
    @Autowired
    private SysUserMapper sysUserMapper;

    @Transactional
    public Record certify(Long adjudicatorId, Long applicationId, CertificationRequest req) {
        ChallengeApplication app = applicationMapper.selectById(applicationId);
        if (app == null) {
            throw new BusinessException("申请不存在");
        }
        if (!"UNDER_REVIEW".equals(app.getStatus())) {
            throw new BusinessException("当前申请不可裁决");
        }
        if (req.getDecision() == null || req.getDecision().isBlank()) {
            throw new BusinessException("裁决结果不能为空");
        }

        Record old = recordMapper.selectById(app.getRecordId());
        LocalDateTime now = LocalDateTime.now();

        if ("APPROVED".equalsIgnoreCase(req.getDecision())) {
            // 只有认证通过才强制校验证据文件 SHA-256；驳回不受证据篡改影响
            verifyEvidence(app);

            Record record = new Record();
            record.setCategoryId(old != null ? old.getCategoryId() : null);
            record.setTitle(old != null ? old.getTitle() : "新纪录");
            record.setUnit(old != null ? old.getUnit() : null);
            record.setRecordValue(req.getCertifiedValue() != null ? req.getCertifiedValue() : app.getChallengeValue());
            SysUser applicant = app.getApplicantId() != null ? sysUserMapper.selectById(app.getApplicantId()) : null;
            if (applicant != null && applicant.getRealName() != null && !applicant.getRealName().isBlank()) {
                record.setHolderName(applicant.getRealName());
            } else if (applicant != null && applicant.getUsername() != null && !applicant.getUsername().isBlank()) {
                record.setHolderName(applicant.getUsername());
            } else {
                record.setHolderName(app.getApplicantId() != null ? String.valueOf(app.getApplicantId()) : null);
            }
            record.setAchievedDate(now.toLocalDate());
            record.setStatus("PENDING");
            recordMapper.insert(record);

            record.setStatus("PUBLISHED");
            record.setPublishTime(now);
            recordMapper.updateById(record);

            if (old != null && !old.getId().equals(record.getId())) {
                old.setStatus("BROKEN");
                old.setReplacedById(record.getId());
                recordMapper.updateById(old);
            }

            app.setStatus("APPROVED");
            app.setReviewTime(now);
            applicationMapper.updateById(app);

            CertificationRecord cert = new CertificationRecord();
            cert.setApplicationId(applicationId);
            cert.setAdjudicatorId(adjudicatorId);
            cert.setDecision("APPROVED");
            cert.setCertifiedValue(record.getRecordValue());
            cert.setComment(req.getComment());
            cert.setCertifyTime(now);
            certificationMapper.insert(cert);

            Notification n = new Notification();
            n.setUserId(app.getApplicantId());
            n.setTitle("认证通过");
            n.setContent("您的挑战申请已认证通过，新纪录已发布");
            n.setIsRead(0);
            n.setCreateTime(now);
            notificationMapper.insert(n);

            saveLog(adjudicatorId, "CERTIFY", applicationId, "APPROVED");
            return record;
        } else if ("REJECTED".equalsIgnoreCase(req.getDecision())) {
            app.setStatus("REJECTED");
            app.setReviewTime(now);
            app.setRejectReason(req.getComment());
            applicationMapper.updateById(app);

            CertificationRecord cert = new CertificationRecord();
            cert.setApplicationId(applicationId);
            cert.setAdjudicatorId(adjudicatorId);
            cert.setDecision("REJECTED");
            cert.setComment(req.getComment());
            cert.setCertifyTime(now);
            certificationMapper.insert(cert);

            Notification n = new Notification();
            n.setUserId(app.getApplicantId());
            n.setTitle("认证未通过");
            n.setContent("很遗憾，您的挑战申请未通过认证" + (req.getComment() != null ? "：" + req.getComment() : ""));
            n.setIsRead(0);
            n.setCreateTime(now);
            notificationMapper.insert(n);

            saveLog(adjudicatorId, "CERTIFY", applicationId, "REJECTED");
            return null;
        } else {
            throw new BusinessException("裁决结果必须为 APPROVED 或 REJECTED");
        }
    }

    private void verifyEvidence(ChallengeApplication app) {
        List<Evidence> list = evidenceMapper.selectList(new LambdaQueryWrapper<Evidence>()
                .eq(Evidence::getApplicationId, app.getId()));
        for (Evidence ev : list) {
            File f = new File(ev.getFilePath());
            if (!f.exists()) {
                continue;
            }
            String current = HashUtil.sha256(f);
            if (ev.getSha256() != null && !ev.getSha256().isBlank() && !ev.getSha256().equalsIgnoreCase(current)) {
                throw new BusinessException("证据文件被篡改，SHA-256 校验失败");
            }
        }
    }

    private void saveLog(Long userId, String operation, Long targetId, String detail) {
        AuditLog log = new AuditLog();
        log.setUserId(userId);
        log.setOperation(operation);
        log.setTargetType("ChallengeApplication");
        log.setTargetId(targetId);
        log.setDetail(detail);
        log.setIp("127.0.0.1");
        log.setCreateTime(LocalDateTime.now());
        auditLogMapper.insert(log);
    }
}
