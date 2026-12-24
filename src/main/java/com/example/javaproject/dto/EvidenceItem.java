package com.example.javaproject.dto;

import lombok.Data;

@Data
public class EvidenceItem {
    private String fileName;
    private String filePath;
    private String fileType;
    private Long fileSize;
    private String sha256;
}
