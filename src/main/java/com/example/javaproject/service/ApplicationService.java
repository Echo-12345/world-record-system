package com.example.javaproject.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.javaproject.dto.ApplicationDetail;
import com.example.javaproject.dto.ApplicationSubmitRequest;
import com.example.javaproject.dto.EvidenceItem;
import com.example.javaproject.entity.ChallengeApplication;
import com.example.javaproject.entity.Evidence;
import com.example.javaproject.entity.Record;
import com.example.javaproject.exception.BusinessException;
import com.example.javaproject.mapper.ChallengeApplicationMapper;
import com.example.javaproject.mapper.EvidenceMapper;
import com.example.javaproject.mapper.RecordMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class ApplicationService {

    @Autowired
    private ChallengeApplicationMapper applicationMapper;
    @Autowired
    private EvidenceMapper evidenceMapper;
    @Autowired
    private RecordMapper recordMapper;

    @Transactional
    public ChallengeApplication submit(Long applicantId, ApplicationSubmitRequest req) {
        if (applicantId == null) {
            throw new BusinessException("未登录或登录已失效");
        }
        if (req.getRecordId() == null) {
            throw new BusinessException("纪录ID不能为空");
        }
        if (req.getChallengeValue() == null || req.getChallengeValue().isBlank()) {
            throw new BusinessException("挑战成绩不能为空");
        }
        Record record = recordMapper.selectById(req.getRecordId());
        if (record == null || !"PUBLISHED".equals(record.getStatus())) {
            throw new BusinessException("该纪录当前不可挑战");
        }
        Long count = applicationMapper.selectCount(new LambdaQueryWrapper<ChallengeApplication>()
                .eq(ChallengeApplication::getApplicantId, applicantId)
                .eq(ChallengeApplication::getRecordId, req.getRecordId())
                .in(ChallengeApplication::getStatus, Arrays.asList("SUBMITTED", "UNDER_REVIEW")));
        if (count != null && count > 0) {
            throw new BusinessException("您已存在针对该纪录的审核中申请");
        }

        ChallengeApplication app = new ChallengeApplication();
        app.setApplicantId(applicantId);
        app.setRecordId(req.getRecordId());
        app.setChallengeValue(req.getChallengeValue());
        app.setDescription(req.getDescription());
        app.setStatus("SUBMITTED");
        app.setSubmitTime(LocalDateTime.now());
        applicationMapper.insert(app);

        if (req.getEvidences() != null) {
            for (EvidenceItem item : req.getEvidences()) {
                Evidence e = new Evidence();
                e.setApplicationId(app.getId());
                e.setFileName(item.getFileName());
                e.setFilePath(item.getFilePath());
                e.setFileType(item.getFileType());
                e.setFileSize(item.getFileSize());
                e.setSha256(item.getSha256());
                e.setUploadTime(LocalDateTime.now());
                evidenceMapper.insert(e);
            }
        }
        return app;
    }

    @Transactional
    public void withdraw(Long applicantId, Long id) {
        ChallengeApplication app = applicationMapper.selectById(id);
        if (app == null) {
            throw new BusinessException("申请不存在");
        }
        if (!app.getApplicantId().equals(applicantId)) {
            throw new BusinessException("无权操作该申请");
        }
        if (!"SUBMITTED".equals(app.getStatus()) && !"UNDER_REVIEW".equals(app.getStatus())) {
            throw new BusinessException("当前状态不可撤销");
        }
        app.setStatus("WITHDRAWN");
        applicationMapper.updateById(app);
    }

    @Transactional
    public ChallengeApplication acceptReview(Long id) {
        ChallengeApplication app = applicationMapper.selectById(id);
        if (app == null) {
            throw new BusinessException("申请不存在");
        }
        if (!"SUBMITTED".equals(app.getStatus())) {
            throw new BusinessException("当前状态不可受理");
        }
        app.setStatus("UNDER_REVIEW");
        app.setReviewTime(LocalDateTime.now());
        applicationMapper.updateById(app);
        return app;
    }

    public List<ApplicationDetail> myApplications(Long userId) {
        List<ChallengeApplication> list = applicationMapper.selectList(new LambdaQueryWrapper<ChallengeApplication>()
                .eq(ChallengeApplication::getApplicantId, userId)
                .orderByDesc(ChallengeApplication::getId));
        return list.stream().map(this::toDetail).collect(Collectors.toList());
    }

    public List<ApplicationDetail> pendingApplications() {
        List<ChallengeApplication> list = applicationMapper.selectList(new LambdaQueryWrapper<ChallengeApplication>()
                .in(ChallengeApplication::getStatus, "SUBMITTED", "UNDER_REVIEW")
                .orderByAsc(ChallengeApplication::getId));
        return list.stream().map(this::toDetail).collect(Collectors.toList());
    }

    public ApplicationDetail detail(Long userId, String role, Long id) {
        ChallengeApplication app = applicationMapper.selectById(id);
        if (app == null) {
            throw new BusinessException("申请不存在");
        }
        if ("CHALLENGER".equals(role) && !app.getApplicantId().equals(userId)) {
            throw new BusinessException("无权查看该申请");
        }
        return toDetail(app);
    }

    private ApplicationDetail toDetail(ChallengeApplication app) {
        ApplicationDetail d = new ApplicationDetail();
        d.setId(app.getId());
        d.setApplicantId(app.getApplicantId());
        d.setRecordId(app.getRecordId());
        d.setChallengeValue(app.getChallengeValue());
        d.setDescription(app.getDescription());
        d.setStatus(app.getStatus());
        d.setSubmitTime(app.getSubmitTime());
        d.setReviewTime(app.getReviewTime());
        d.setRejectReason(app.getRejectReason());
        Record record = recordMapper.selectById(app.getRecordId());
        d.setRecordTitle(record != null ? record.getTitle() : null);
        List<Evidence> evs = evidenceMapper.selectList(new LambdaQueryWrapper<Evidence>()
                .eq(Evidence::getApplicationId, app.getId()));
        d.setEvidences(evs);
        return d;
    }
}
