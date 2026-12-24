package com.example.javaproject.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.javaproject.dto.Result;
import com.example.javaproject.entity.Record;
import com.example.javaproject.exception.BusinessException;
import com.example.javaproject.mapper.RecordMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/records")
public class RecordController {

    @Autowired
    private RecordMapper recordMapper;

    // 浏览/检索已发布纪录
    @GetMapping
    public Result<List<Record>> list(@RequestParam(required = false) String keyword,
                                     @RequestParam(required = false) Long categoryId) {
        LambdaQueryWrapper<Record> qw = new LambdaQueryWrapper<Record>()
                .eq(Record::getStatus, "PUBLISHED")
                .orderByDesc(Record::getPublishTime);
        if (categoryId != null) {
            qw.eq(Record::getCategoryId, categoryId);
        }
        if (StringUtils.hasText(keyword)) {
            qw.and(w -> w.like(Record::getTitle, keyword).or().like(Record::getHolderName, keyword));
        }
        return Result.ok(recordMapper.selectList(qw));
    }

    // 排行榜（最新纪录）
    @GetMapping("/ranking")
    public Result<List<Record>> ranking() {
        return Result.ok(recordMapper.selectList(new LambdaQueryWrapper<Record>()
                .eq(Record::getStatus, "PUBLISHED")
                .orderByDesc(Record::getPublishTime)
                .last("limit 20")));
    }

    // 纪录详情
    @GetMapping("/{id}")
    public Result<Record> detail(@PathVariable Long id) {
        Record record = recordMapper.selectById(id);
        if (record == null) {
            throw new BusinessException("纪录不存在");
        }
        return Result.ok(record);
    }

    // 管理员直接录入并发布纪录
    @PostMapping
    public Result<Record> create(@RequestBody Record record) {
        record.setId(null);
        if (record.getStatus() == null) {
            record.setStatus("PUBLISHED");
        }
        if (record.getAchievedDate() == null) {
            record.setAchievedDate(LocalDate.now());
        }
        if (record.getPublishTime() == null) {
            record.setPublishTime(LocalDateTime.now());
        }
        recordMapper.insert(record);
        return Result.ok("新增成功", record);
    }

    // 管理员修改纪录
    @PutMapping("/{id}")
    public Result<Record> update(@PathVariable Long id, @RequestBody Record record) {
        record.setId(id);
        recordMapper.updateById(record);
        return Result.ok("修改成功", recordMapper.selectById(id));
    }
}
