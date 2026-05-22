# AI 生成与人工优化代码划分

> 以下内容拆分自「1-AI编程工具及完整对话提示词.md」，记录 AI 初始生成代码与后续人工优化的具体差异。

---

## 一、AI 生成 vs 人工修改 对照表

### 1.1 完全由 AI 生成（未修改）

| 文件/内容 | 说明 |
|-----------|------|
| `EnrollProcessor.java` | 去重(O(n) HashSet) + 排序 + 输出，一次生成通过 |
| `EnrollRecord.java`（enrollment 项目） | SpringBoot 版实体类，Lombok @Data |
| `CourseTypeEnum.java` | 课程类型枚举 |
| `Result.java` | 统一响应 DTO |
| `CorsConfig.java` | 跨域配置 |
| `GlobalExceptionHandler.java` | 全局异常处理 |
| `EnrollmentApplication.java` | SpringBoot 启动类 |
| `application.yml` | 端口 + 去重配置 |
| `pom.xml` | Maven 构建配置 |
| `topic2.sql` | 两道 SQL 查询语句 |
| `design-doc.md` | 数据库设计 + 并发分析 + 索引设计 |
| CSS 样式部分（index.html） | 全部 CSS 由 AI 生成，未修改 |

---

### 1.2 AI 生成后经人工修改优化（逐文件详述）

---

#### 修改 1：`EnrollRecord.java`（根目录）—— 缺少 public 修饰符

| 项目 | 内容 |
|------|------|
| **对应问题** | 问题5 |
| **修改位置** | 第 1 行：类声明 |
| **AI 原始输出** | `class EnrollRecord {` |
| **人工修改后** | `public class EnrollRecord {` |
| **修改原因** | 包级私有的实体类无法被其他包引用（如 `EnrollProcessor` 和 `EnrollProcessorTest` 分别在各自文件中，虽同目录无 package 声明暂不影响编译，但不符合 Java Bean 规范，面试中直接扣印象分） |

**修改前后对比：**
```java
// [AI 原始输出]
class EnrollRecord {
    private String studentId;
    ...

// [人工修改后]
// [优化修改] 添加 public 修饰符：实体类应对外暴露，包级私有不符合 Java Bean 规范，限制跨包复用
public class EnrollRecord {
    private String studentId;
    ...
```

---

#### 修改 2：`EnrollProcessorTest.java`（根目录）—— 重复计数注释不准确

| 项目 | 内容 |
|------|------|
| **对应问题** | 问题7 |
| **修改位置** | 第 10 行（构造列表注释）、第 39 行（打印输出） |
| **AI 原始输出** | `// 构造原始记录列表（共 12 条，覆盖全部场景）` 和 `"原始记录数：" + rawList.size() + " 条（含 2 条重复）"` |
| **人工修改后** | `// S000001+C000001 出现3次(保留1条+应去重2条)，预期结果9条` 和 `"S000001+C000001 出现3次，将去重移除2条"` |
| **修改原因** | "含 2 条重复"有歧义——读者可能理解为"有2条数据是重复的"，实际是同一组合出现 3 次、其中 2 条被移除，需明确标注去重逻辑 |

**修改前后对比：**
```java
// [AI 原始输出]
// 构造原始记录列表（共 12 条，覆盖全部场景）
System.out.println("原始记录数：" + rawList.size() + " 条（含 2 条重复）");

// [人工修改后]
// [优化修改] 修正注释：S000001+C000001 出现3次(保留1条+应去重2条)，预期结果9条
// 构造原始记录列表（共 11 条，其中 S000001+C000001 重复2次将被移除，覆盖全部场景）
System.out.println("原始记录数：" + rawList.size() + " 条（S000001+C000001 出现3次，将去重移除2条）");
```

---

#### 修改 3：`EnrollService.java`（enrollment 项目）—— 三处优化

| 项目 | 内容 |
|------|------|
| **对应问题** | 问题1、问题2、问题8 |

##### 3a. 返回类型增加"全部"key（问题1）

| 修改位置 | `processEnrollData()` 方法签名 + 末尾 |
|------|------|
| **AI 原始输出** | `public Map<CourseTypeEnum, List<EnrollRecord>> processEnrollData(...)` — 仅返回 公共课/专业课/选修课 三个 key |
| **人工修改后** | `public Map<String, List<EnrollRecord>> processEnrollData(...)` — 额外 `result.put("全部", new ArrayList<>(deduplicated))` |
| **修改原因** | 后端已排序，但前端"全部"Tab 需合并三个分类再重新排序，排序职责泄漏到前端。改为后端直接提供排好序的"全部"列表 |

**修改前后对比：**
```java
// [AI 原始输出]
public Map<CourseTypeEnum, List<EnrollRecord>> processEnrollData(String csvText) {
    ...
    Map<CourseTypeEnum, List<EnrollRecord>> result = new LinkedHashMap<>();
    for (CourseTypeEnum type : CourseTypeEnum.values()) {
        result.put(type, new ArrayList<>());
    }
    ...
    return result;
}

// [人工修改后]
// [优化修改] 返回 Map<String, List> 代替 Map<CourseTypeEnum, List>，增加"全部"key
public Map<String, List<EnrollRecord>> processEnrollData(String csvText) {
    ...
    Map<String, List<EnrollRecord>> result = new LinkedHashMap<>();
    for (CourseTypeEnum type : CourseTypeEnum.values()) {
        result.put(type.name(), new ArrayList<>());
    }
    ...
    // [优化修改] 额外注入"全部"key，值为已排序的去重全量列表，前端直接取用无需二次排序
    result.put("全部", new ArrayList<>(deduplicated));
    return result;
}
```

##### 3b. 搜索从精确匹配改为模糊匹配（问题2）

| 修改位置 | `searchRecords()` 方法 + 新增 `fuzzyMatchIndex()` 私有方法 |
|------|------|
| **AI 原始输出** | `studentIdIndex.get(kw)` — 精确匹配，输入 "000001" 搜不到 "S000001" |
| **人工修改后** | 新增 `fuzzyMatchIndex(Map, String)` 方法，遍历索引 keySet 做 `contains` 匹配 |
| **修改原因** | 教务系统中用户常输入部分 ID 检索，如输入 "001" 期望匹配所有含 "001" 的学生/课程。精确匹配不符合实际使用习惯 |

**修改前后对比：**
```java
// [AI 原始输出] — searchRecords() 中
List<EnrollRecord> result = studentIdIndex.get(kw);    // 必须精确等于 "S000001"
if (result != null && !result.isEmpty()) return result;
result = courseIdIndex.get(kw);                         // 必须精确等于 "C000001"
if (result != null && !result.isEmpty()) return result;
result = courseTypeIndex.get(kw);                       // 必须精确等于 "公共课"

// [人工修改后] — searchRecords() 中
// [优化修改] studentId/courseId/courseType 改为模糊匹配（contains），不再仅精确匹配
List<EnrollRecord> result = fuzzyMatchIndex(studentIdIndex, kw);
if (!result.isEmpty()) return result;
result = fuzzyMatchIndex(courseIdIndex, kw);
if (!result.isEmpty()) return result;
result = fuzzyMatchIndex(courseTypeIndex, kw);
if (!result.isEmpty()) return result;

// [人工新增] 辅助方法
private List<EnrollRecord> fuzzyMatchIndex(Map<String, List<EnrollRecord>> index, String keyword) {
    List<EnrollRecord> result = new ArrayList<>();
    for (Map.Entry<String, List<EnrollRecord>> entry : index.entrySet()) {
        if (entry.getKey().contains(keyword)) {
            result.addAll(entry.getValue());
        }
    }
    return result;
}
```

##### 3c. 新增课程类型自动识别（问题8）

| 修改位置 | `processEnrollData()` 方法中新增调用 + 新增 `autoDetectCourseType()` 方法 + 新增 `AUTO_DETECT_KEYWORDS` 静态映射表 |
|------|------|
| **AI 原始输出** | 无此功能——CSV 第 4 列为空或填错时直接抛出 `IllegalArgumentException` |
| **人工修改后** | 新增 20+ 关键词映射表（覆盖程序设计→专业课、英语→公共课、羽毛球→选修课等），解析后对每条记录调用 `autoDetectCourseType()` 兜底 |
| **修改原因** | 题目要求"支持手动标注或自动识别"，实际 CSV 数据可能缺类型字段或填写不规范，需关键词推断作为容错 |

**人工新增代码：**
```java
// [优化修改] 自动识别课程类型的关键词映射表
private static final Map<String, CourseTypeEnum> AUTO_DETECT_KEYWORDS = new LinkedHashMap<>();
static {
    AUTO_DETECT_KEYWORDS.put("程序设计", CourseTypeEnum.专业课);
    AUTO_DETECT_KEYWORDS.put("数据结构", CourseTypeEnum.专业课);
    AUTO_DETECT_KEYWORDS.put("Java", CourseTypeEnum.专业课);
    AUTO_DETECT_KEYWORDS.put("英语", CourseTypeEnum.公共课);
    AUTO_DETECT_KEYWORDS.put("数学", CourseTypeEnum.公共课);
    AUTO_DETECT_KEYWORDS.put("羽毛球", CourseTypeEnum.选修课);
    // ... 共 20+ 关键词
}

// [优化修改] 自动识别课程类型：优先使用CSV标注值，无法匹配时根据课程名称关键词推断
private String autoDetectCourseType(EnrollRecord record) {
    String rawType = record.getCourseType();
    if (rawType != null && !rawType.isBlank()) {
        try {
            CourseTypeEnum.valueOf(rawType.trim());
            return rawType.trim();       // 已是有效枚举值，直接返回
        } catch (IllegalArgumentException ignored) { }
    }
    // 根据课程名称关键词推断
    for (Map.Entry<String, CourseTypeEnum> entry : AUTO_DETECT_KEYWORDS.entrySet()) {
        if (record.getCourseName() != null && record.getCourseName().contains(entry.getKey())) {
            return entry.getValue().name();
        }
    }
    // 兜底：默认选修课
    log.warn("课程'{}'无法识别类型(原值: {})，默认归为选修课", record.getCourseName(), rawType);
    return CourseTypeEnum.选修课.name();
}
```

---

#### 修改 4：`CsvParserService.java`（enrollment 项目）—— CSV 双引号转义

| 项目 | 内容 |
|------|------|
| **对应问题** | 问题3 |
| **修改位置** | `parseCsvLine()` 方法第 69-82 行 |
| **AI 原始输出** | 简单 toggle `inQuotes` 状态，遇到任意 `"` 即翻转 |
| **人工修改后** | 增加前瞻检测：若当前在引号内且下一字符也是 `"`，则追加一个字面引号并跳过 |
| **修改原因** | CSV 标准（RFC 4180）规定 `""` 表示一个字面双引号。课程名如 `"数据结构"课程` 在 CSV 中应写为 `"""数据结构""课程"`，简单 toggle 会错误拆分为两个字段 |

**修改前后对比：**
```java
// [AI 原始输出] — parseCsvLine() 循环体
if (c == '"') {
    inQuotes = !inQuotes;     // 简单toggle，遇到 "" 会错误翻转两次
} else if (c == ',' && !inQuotes) {
    fields.add(current.toString());
    current.setLength(0);
} else {
    current.append(c);
}

// [人工修改后] — parseCsvLine() 循环体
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
```

---

#### 修改 5：`EnrollController.java`（enrollment 项目）—— 返回类型 + 错误码统一

| 项目 | 内容 |
|------|------|
| **对应问题** | 问题1（类型）、问题10（错误码一致性） |
| **修改位置** | `importData()` 方法第 26 行（类型）、第 24/29 行（状态码） |

##### 5a. 返回类型匹配 Service 层（问题1）

| **AI 原始输出** | `Map<CourseTypeEnum, List<EnrollRecord>> data = enrollService.processEnrollData(...)` |
|------|------|
| **人工修改后** | `Map<String, List<EnrollRecord>> data = enrollService.processEnrollData(...)` |
| **修改原因** | Service 层已改为 `Map<String, List>`（含"全部"key），Controller 需同步 |

##### 5b. 导入空数据与搜索无结果统一返回 200（问题10）

| **AI 原始输出** | `csvData` 为空 → `Result.error(400, "无有效选课数据")` |
|------|------|
| **人工修改后** | `csvData` 为空 → `Result.ok("无有效选课数据", Map.of())` |
| **修改原因** | 搜索无结果返回 200，导入空数据返回 400，边界处理策略不一致。统一为 200 + message 告知，400 仅保留给真正的参数异常（由 GlobalExceptionHandler 处理） |

**修改前后对比：**
```java
// [AI 原始输出]
public Result<?> importData(@RequestBody Map<String, String> body) {
    String csvData = body.get("csvData");
    if (csvData == null || csvData.isBlank()) {
        return Result.error(400, "无有效选课数据");       // ← 400
    }
    Map<CourseTypeEnum, List<EnrollRecord>> data = ...;   // ← 旧类型
    ...
}

// [人工修改后]
public Result<?> importData(@RequestBody Map<String, String> body) {
    String csvData = body.get("csvData");
    // [优化修改] csvData为空时返回200（而非400），与search无结果保持一致
    if (csvData == null || csvData.isBlank()) {
        return Result.ok("无有效选课数据", Map.of());     // ← 200
    }
    Map<String, List<EnrollRecord>> data = ...;            // ← 新类型
    ...
}
```

---

#### 修改 6：`index.html`（enrollment 项目）—— JS 逻辑两处修改

| 项目 | 内容 |
|------|------|
| **对应问题** | 问题4（硬编码 URL）、问题1（前端重复排序） |
| **修改位置** | 第 259 行（API_BASE）、第 396-408 行（renderTable "全部" 分支） |

##### 6a. API 地址改为相对路径（问题4）

| **AI 原始输出** | `const API_BASE = 'http://localhost:8080/api/enroll';` |
|------|------|
| **人工修改后** | `const API_BASE = '/api/enroll';` |
| **修改原因** | 页面由 SpringBoot 同源提供（`static/index.html`），硬编码完整 URL 导致改端口或部署到非本机环境时前端代码也要同步修改 |

##### 6b. "全部"Tab 直接取后端预排序数据（问题1）

| **AI 原始输出** | 前端合并三个分类数组 → `records.sort(...)` 重新排序 |
|------|------|
| **人工修改后** | `records = dataCache['全部'] \|\| [];` 直接取后端排好序的列表 |
| **修改原因** | 排序职责应在后端统一完成，前端不应重复实现业务排序逻辑 |

**修改前后对比：**
```javascript
// ====== 修改 6a：API 地址 ======
// [AI 原始输出]
const API_BASE = 'http://localhost:8080/api/enroll';

// [人工修改后]
// [优化修改] 改为相对路径：页面由SpringBoot同源提供，避免硬编码端口，适配任意部署环境
const API_BASE = '/api/enroll';

// ====== 修改 6b：全部Tab 渲染 ======
// [AI 原始输出]
if (currentTab === '全部') {
    records = [];
    for (const type of ['公共课', '专业课', '选修课']) {
        if (dataCache[type]) { records = records.concat(dataCache[type]); }
    }
    // 前端重复排序
    records.sort((a, b) => {
        const sid = a.studentId.localeCompare(b.studentId);
        return sid !== 0 ? sid : a.courseId.localeCompare(b.courseId);
    });
}

// [人工修改后]
// [优化修改] "全部"直接取后端预排序数据，避免前端重复排序逻辑
if (currentTab === '全部') {
    records = dataCache['全部'] || [];
}
```

---

#### 修改 7：删除无用日志（额外清理）

| 修改位置 | 内容 | 原因 |
|----------|------|------|
| `EnrollService.java` 第 126 行 | 删除 `log.info("课程'{}'类型自动识别为: {} (原值: {})", ...)` | 每次自动识别都打印 info 日志，生产环境过于嘈杂 |
| `PerformanceRunner.java` | 删除整个文件 | `CommandLineRunner` 每次启动都运行压测并打印日志，正常运行时无用 |

---

### 1.3 完全由人工新增（非 AI 生成）

| 文件 | 内容 | 新增原因 |
|------|------|----------|
| `EnrollProcessorUnitTest.java` | 6 个断言式单元测试方法，每个方法独立验证一个场景（去重/排序/边界），失败时抛出 `AssertionError` 并汇总报告 | **测试意识**：替代 println 手工验证，程序化断言通过/失败，可集成到 CI 流程 |
| `CHANGES.md` | 修改总结文档，逐条列出修改文件、原因、影响范围 | **可追溯性**：项目交接时一目了然，面试场景体现工程素养 |

---

## 二、统计数据

| 维度 | 数量 |
|------|------|
| 对话轮次 | 5 轮 |
| AI 生成文件总数 | 15 个 |
| 完全由 AI 生成未修改 | 12 个文件 / 区域 |
| AI 生成后人工修改 | 6 个文件，涉及 7 处具体修改 |
| 完全由人工新增 | 2 个文件 |
| 人工删除（无用日志/文件） | 1 个文件 + 1 行日志 |
| 涉及修改的问题数 | 10 个（全部处理） |
