package com.example.enrollment.service;

import com.example.enrollment.entity.CourseTypeEnum;
import com.example.enrollment.entity.EnrollRecord;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class EnrollService {

    private final CsvParserService csvParserService;

    @Value("${enrollment.dedup.enabled:true}")
    private boolean dedupEnabled;

    /** 全量记录缓存（去重排序后），供搜索使用 */
    private volatile List<EnrollRecord> allRecords = Collections.emptyList();

    /** 索引缓存 */
    private volatile Map<String, List<EnrollRecord>> studentIdIndex = Collections.emptyMap();
    private volatile Map<String, List<EnrollRecord>> courseIdIndex = Collections.emptyMap();
    private volatile Map<String, List<EnrollRecord>> courseTypeIndex = Collections.emptyMap();

    // [优化修改] 自动识别课程类型的关键词映射，用于CSV第4列为空或无法识别时的兜底判断
    private static final Map<String, CourseTypeEnum> AUTO_DETECT_KEYWORDS = new LinkedHashMap<>();
    static {
        AUTO_DETECT_KEYWORDS.put("程序设计", CourseTypeEnum.专业课);
        AUTO_DETECT_KEYWORDS.put("数据结构", CourseTypeEnum.专业课);
        AUTO_DETECT_KEYWORDS.put("算法", CourseTypeEnum.专业课);
        AUTO_DETECT_KEYWORDS.put("操作系统", CourseTypeEnum.专业课);
        AUTO_DETECT_KEYWORDS.put("数据库", CourseTypeEnum.专业课);
        AUTO_DETECT_KEYWORDS.put("网络", CourseTypeEnum.专业课);
        AUTO_DETECT_KEYWORDS.put("Java", CourseTypeEnum.专业课);
        AUTO_DETECT_KEYWORDS.put("Python", CourseTypeEnum.专业课);
        AUTO_DETECT_KEYWORDS.put("编译", CourseTypeEnum.专业课);
        AUTO_DETECT_KEYWORDS.put("软件工程", CourseTypeEnum.专业课);
        AUTO_DETECT_KEYWORDS.put("英语", CourseTypeEnum.公共课);
        AUTO_DETECT_KEYWORDS.put("数学", CourseTypeEnum.公共课);
        AUTO_DETECT_KEYWORDS.put("物理", CourseTypeEnum.公共课);
        AUTO_DETECT_KEYWORDS.put("体育", CourseTypeEnum.公共课);
        AUTO_DETECT_KEYWORDS.put("政治", CourseTypeEnum.公共课);
        AUTO_DETECT_KEYWORDS.put("思政", CourseTypeEnum.公共课);
        AUTO_DETECT_KEYWORDS.put("羽毛球", CourseTypeEnum.选修课);
        AUTO_DETECT_KEYWORDS.put("篮球", CourseTypeEnum.选修课);
        AUTO_DETECT_KEYWORDS.put("摄影", CourseTypeEnum.选修课);
        AUTO_DETECT_KEYWORDS.put("音乐", CourseTypeEnum.选修课);
        AUTO_DETECT_KEYWORDS.put("书法", CourseTypeEnum.选修课);
    }

    /**
     * 解析CSV文本，去重 → 排序 → 按courseType分类存储。
     * [优化修改] 返回 Map<String, List> 代替 Map<CourseTypeEnum, List>，增加"全部"key，
     * 前端无需合并三个分类再重新排序，排序职责统一在后端完成。
     * [优化修改] 当 courseType 字段为空或无法识别时，根据课程名称关键词自动推断类型。
     */
    public Map<String, List<EnrollRecord>> processEnrollData(String csvText) {
        List<EnrollRecord> parsed = csvParserService.parse(csvText);

        // 自动识别课程类型（兜底）
        for (EnrollRecord record : parsed) {
            record.setCourseType(autoDetectCourseType(record));
        }

        // 去重（可配置）
        List<EnrollRecord> deduplicated;
        if (dedupEnabled) {
            deduplicated = deduplicate(parsed);
        } else {
            deduplicated = new ArrayList<>(parsed);
        }

        // 排序：先 studentId 升序，再 courseId 升序
        deduplicated.sort(Comparator.comparing(EnrollRecord::getStudentId)
                .thenComparing(EnrollRecord::getCourseId));

        // 缓存全量数据
        this.allRecords = Collections.unmodifiableList(new ArrayList<>(deduplicated));

        // 重建搜索索引
        rebuildIndex();

        // 按 courseType 分类存储
        Map<String, List<EnrollRecord>> result = new LinkedHashMap<>();
        for (CourseTypeEnum type : CourseTypeEnum.values()) {
            result.put(type.name(), new ArrayList<>());
        }
        for (EnrollRecord record : deduplicated) {
            String typeName = record.getCourseType();
            result.computeIfAbsent(typeName, k -> new ArrayList<>()).add(record);
        }

        // [优化修改] 额外注入"全部"key，值为已排序的去重全量列表，前端直接取用无需二次排序
        result.put("全部", new ArrayList<>(deduplicated));

        return result;
    }

    /**
     * [优化修改] 自动识别课程类型：优先使用CSV标注值，无法匹配时根据课程名称关键词推断。
     * 若仍无法匹配，默认归为"选修课"并记录 warn 日志。
     */
    private String autoDetectCourseType(EnrollRecord record) {
        String rawType = record.getCourseType();
        if (rawType != null && !rawType.isBlank()) {
            String trimmed = rawType.trim();
            try {
                CourseTypeEnum.valueOf(trimmed);
                return trimmed; // 已是有效枚举值，直接返回
            } catch (IllegalArgumentException ignored) {
                // 不在枚举中，尝试关键词推断
            }
        }

        // 根据课程名称关键词推断
        String courseName = record.getCourseName();
        if (courseName != null) {
            for (Map.Entry<String, CourseTypeEnum> entry : AUTO_DETECT_KEYWORDS.entrySet()) {
                if (courseName.contains(entry.getKey())) {
                    return entry.getValue().name();
                }
            }
        }

        // 兜底：默认选修课
        log.warn("课程'{}'无法识别类型(原值: {})，默认归为选修课", record.getCourseName(), rawType);
        return CourseTypeEnum.选修课.name();
    }

    /**
     * 去重：studentId + courseId 组合重复时保留首次出现，O(n)
     */
    private List<EnrollRecord> deduplicate(List<EnrollRecord> rawList) {
        List<EnrollRecord> result = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        for (EnrollRecord record : rawList) {
            String key = record.getStudentId() + "|" + record.getCourseId();
            if (seen.add(key)) {
                result.add(record);
            }
        }
        return result;
    }

    /**
     * 搜索：按 studentId → courseId → courseType → courseName 优先级匹配。
     * [优化修改] studentId/courseId/courseType 改为模糊匹配（contains），不再仅精确匹配，
     * 用户输入 "000001" 可匹配 "S000001"，输入 "公" 可匹配 "公共课" 类型。
     * 设计决策：studentId 和 courseId 也支持模糊匹配（索引遍历 contains），
     * 符合教务系统中用户常输入部分ID进行检索的实际使用习惯。
     */
    public List<EnrollRecord> searchRecords(String keyword) {
        if (keyword == null || keyword.isBlank() || allRecords.isEmpty()) {
            return Collections.emptyList();
        }
        String kw = keyword.trim();

        // 模糊匹配 studentId（遍历索引 key 做 contains）
        List<EnrollRecord> result = fuzzyMatchIndex(studentIdIndex, kw);
        if (!result.isEmpty()) return result;

        // 模糊匹配 courseId
        result = fuzzyMatchIndex(courseIdIndex, kw);
        if (!result.isEmpty()) return result;

        // 模糊匹配 courseType
        result = fuzzyMatchIndex(courseTypeIndex, kw);
        if (!result.isEmpty()) return result;

        // courseName 无索引，遍历全量做模糊匹配（与之前一致）
        List<EnrollRecord> matched = new ArrayList<>();
        for (EnrollRecord record : allRecords) {
            if (record.getCourseName() != null && record.getCourseName().contains(kw)) {
                matched.add(record);
            }
        }
        return matched;
    }

    /**
     * [优化修改] 在索引的 keySet 中做 contains 模糊匹配，返回匹配到的所有记录。
     * 理论上最坏 O(m×n)（m=索引key数，n=每个key下的记录数），
     * 但学生数量级下索引key远少于全量记录，实际性能可接受。
     */
    private List<EnrollRecord> fuzzyMatchIndex(Map<String, List<EnrollRecord>> index, String keyword) {
        List<EnrollRecord> result = new ArrayList<>();
        for (Map.Entry<String, List<EnrollRecord>> entry : index.entrySet()) {
            if (entry.getKey().contains(keyword)) {
                result.addAll(entry.getValue());
            }
        }
        return result;
    }

    /**
     * 重建搜索索引（每次导入数据后自动调用）
     */
    private void rebuildIndex() {
        Map<String, List<EnrollRecord>> sidIdx = new HashMap<>();
        Map<String, List<EnrollRecord>> cidIdx = new HashMap<>();
        Map<String, List<EnrollRecord>> ctIdx = new HashMap<>();

        for (EnrollRecord record : allRecords) {
            sidIdx.computeIfAbsent(record.getStudentId(), k -> new ArrayList<>()).add(record);
            cidIdx.computeIfAbsent(record.getCourseId(), k -> new ArrayList<>()).add(record);
            ctIdx.computeIfAbsent(record.getCourseType(), k -> new ArrayList<>()).add(record);
        }

        this.studentIdIndex = Collections.unmodifiableMap(sidIdx);
        this.courseIdIndex = Collections.unmodifiableMap(cidIdx);
        this.courseTypeIndex = Collections.unmodifiableMap(ctIdx);
    }

    /**
     * 返回样例数据（通过 processEnrollData 处理，模拟真实流程）
     */
    public Map<String, List<EnrollRecord>> getSampleData() {
        String csvText = """
                S000001,C000001,Java程序设计,专业课
                S000001,C000002,高等数学,公共课
                S000002,C000001,Java程序设计,专业课
                S000003,C000003,大学英语,公共课
                S000004,C000004,羽毛球,选修课
                S000002,C000005,数据结构,专业课
                S000005,C000004,羽毛球,选修课
                S000003,C000001,Java程序设计,专业课
                """;
        return processEnrollData(csvText);
    }
}
