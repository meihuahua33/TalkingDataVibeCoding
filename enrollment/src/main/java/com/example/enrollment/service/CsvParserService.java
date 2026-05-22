package com.example.enrollment.service;

import com.example.enrollment.entity.EnrollRecord;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.io.BufferedReader;
import java.io.StringReader;
import java.util.ArrayList;
import java.util.List;

@Slf4j
@Service
public class CsvParserService {

    public List<EnrollRecord> parse(String csvText) {
        List<EnrollRecord> records = new ArrayList<>();
        if (csvText == null || csvText.isBlank()) {
            return records;
        }

        try (BufferedReader reader = new BufferedReader(new StringReader(csvText))) {
            String line;
            int lineNumber = 0;
            while ((line = reader.readLine()) != null) {
                lineNumber++;
                // 跳过空行
                if (line.isBlank()) {
                    continue;
                }

                // 中文逗号兼容：统一替换为英文逗号（仅在字段内容不含引号时安全）
                String normalized = line.replace("，", ",");

                // 按英文逗号拆分，处理引号包裹的字段
                String[] fields = parseCsvLine(normalized);
                if (fields.length < 4) {
                    log.warn("第{}行格式错误(字段数不足)，已跳过: {}", lineNumber, line);
                    continue;
                }

                // trim 每个字段
                String studentId = fields[0].trim();
                String courseId = fields[1].trim();
                String courseName = fields[2].trim();
                String courseType = fields[3].trim();

                if (studentId.isEmpty() || courseId.isEmpty()) {
                    log.warn("第{}行格式错误(studentId或courseId为空)，已跳过: {}", lineNumber, line);
                    continue;
                }

                records.add(new EnrollRecord(studentId, courseId, courseName, courseType));
            }
        } catch (Exception e) {
            log.error("CSV解析异常: {}", e.getMessage(), e);
        }
        return records;
    }

    /**
     * 解析CSV中的一行，处理引号包裹的字段及双引号转义。
     * [优化修改] 支持CSV标准双引号转义（"" → "），避免课程名含引号时解析错误。
     * 例如: "S000001","C000001","""数据结构""课程","专业课" → 课程名为 "数据结构"课程
     */
    private String[] parseCsvLine(String line) {
        List<String> fields = new ArrayList<>();
        boolean inQuotes = false;
        StringBuilder current = new StringBuilder();

        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (c == '"') {
                if (inQuotes && i + 1 < line.length() && line.charAt(i + 1) == '"') {
                    // 转义的双引号 "" → 一个字面双引号
                    current.append('"');
                    i++;
                } else {
                    inQuotes = !inQuotes;
                }
            } else if (c == ',' && !inQuotes) {
                fields.add(current.toString());
                current.setLength(0);
            } else {
                current.append(c);
            }
        }
        fields.add(current.toString());
        return fields.toArray(new String[0]);
    }
}
