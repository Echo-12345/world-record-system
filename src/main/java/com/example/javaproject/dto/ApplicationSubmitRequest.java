package com.example.javaproject.dto;

import lombok.Data;

import java.util.List;

@Data
public class ApplicationSubmitRequest {
    private Long recordId;
    private String challengeValue;
    private String description;
    private List<EvidenceItem> evidences;
}
