package com.example.javaproject.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("certification_record")
public class CertificationRecord {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long applicationId;
    private Long adjudicatorId;
    private String decision;
    private String certifiedValue;
    private String comment;
    private LocalDateTime certifyTime;
}
