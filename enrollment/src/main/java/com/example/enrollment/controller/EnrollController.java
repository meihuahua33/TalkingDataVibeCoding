package com.example.enrollment.controller;

import com.example.enrollment.dto.Result;
import com.example.enrollment.entity.EnrollRecord;
import com.example.enrollment.service.EnrollService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/enroll")
@RequiredArgsConstructor
public class EnrollController {

    private final EnrollService enrollService;

    @PostMapping("/import")
    public Result<?> importData(@RequestBody Map<String, String> body) {
        String csvData = body.get("csvData");
        // [优化修改] csvData为空时返回200（而非400），与search无结果保持一致，
        // 空数据属于合法请求但无可处理内容，400仅用于请求格式错误等真正异常场景
        if (csvData == null || csvData.isBlank()) {
            return Result.ok("无有效选课数据", Map.of());
        }
        Map<String, List<EnrollRecord>> data = enrollService.processEnrollData(csvData);
        int total = data.getOrDefault("全部", List.of()).size();
        if (total == 0) {
            return Result.ok("无有效选课数据", data);
        }
        return Result.ok("导入成功，共处理" + total + "条记录", data);
    }

    @GetMapping("/search")
    public Result<?> search(@RequestParam String keyword) {
        List<EnrollRecord> records = enrollService.searchRecords(keyword);
        if (records.isEmpty()) {
            return Result.ok("无匹配选课记录", List.of());
        }
        return Result.ok(records);
    }

    @GetMapping("/sample")
    public Result<?> sample() {
        Map<String, List<EnrollRecord>> data = enrollService.getSampleData();
        return Result.ok(data);
    }
}
