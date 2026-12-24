package com.example.javaproject.dto;

import com.example.javaproject.entity.Evidence;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
public class ApplicationDetail {
    private Long id;
    private Long applicantId;
    private Long recordId;
    private String recordTitle;
    private String challengeValue;
    private String description;
    private String status;
    private LocalDateTime submitTime;
    private LocalDateTime reviewTime;
    private String rejectReason;
    private List<Evidence> evidences;
}
