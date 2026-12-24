package com.example.javaproject.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("challenge_application")
public class ChallengeApplication {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long applicantId;
    private Long recordId;
    private String challengeValue;
    private String description;
    private String status;
    private LocalDateTime submitTime;
    private LocalDateTime reviewTime;
    private String rejectReason;
}
