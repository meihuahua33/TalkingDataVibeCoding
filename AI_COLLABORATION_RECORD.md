# 项目开发过程记录：AI 协作与人工优化

---

## 一、AI 编程工具信息

| 项目 | 内容 |
|------|------|
| 工具名称 | **Claude Code**（Anthropic 官方 CLI） |
| 运行模型 | deepseek-v4-pro |
| 交互环境 | VSCode Extension（Windows 11） |
| 会话日期 | 2026-05-22 |

---

## 二、对话完整提示词（共 5 轮）

### 第 1 轮：Java 基础 —— 学生选课处理工具

**用户提示词：**

```
你是一名Java开发工程师。请完成一个**学生选课基础处理工具**，要求如下：

  ---

  ### 一、给定的实体类（不可修改）

  以下 `EnrollRecord` 类已提供，**请勿修改此类的任何代码**，后续所有处理逻辑依赖此类的定义：

  ```java
  class EnrollRecord {
      private String studentId;   // 学生ID，格式：S+6位数字，如 S000001
      private String courseId;    // 课程ID，格式：C+6位数字，如 C000001
      private String courseName;  // 课程名称

      public EnrollRecord(String studentId, String courseId, String courseName) {
          this.studentId = studentId;
          this.courseId = courseId;
          this.courseName = courseName;
      }

      public String getStudentId() { return studentId; }
      public void setStudentId(String studentId) { this.studentId = studentId; }
      public String getCourseId() { return courseId; }
      public void setCourseId(String courseId) { this.courseId = courseId; }
      public String getCourseName() { return courseName; }
      public void setCourseName(String courseName) { this.courseName = courseName; }

      @Override
      public String toString() {
          return String.format("学生ID：%s，课程ID：%s，课程名称：%s", studentId, courseId, courseName);
      }
  }
  ```

  ---

  ### 二、新建处理工具类 `EnrollProcessor`

  请新建一个 `EnrollProcessor` 类，包含以下方法：

  #### 方法1：`process(List<EnrollRecord> rawList)`
  - **功能**：接收原始选课记录列表，依次执行去重 → 排序 → 输出
  - **去重规则**：
    - 去重依据：`studentId + courseId` 组合完全一致即为重复
    - 与 `courseName` 无关，即使课程名称不同也视为重复
    - 遇到重复时，保留**首次出现**的记录，移除后续重复项
    - **时间复杂度要求 O(n)**，提示：使用 `HashSet<String>` 记录已出现的 `studentId + courseId` 组合
  - **排序规则**：
    - 第一排序键：`studentId` 升序（字符串自然顺序即可，因为ID格式固定为S+6位数字）
    - 第二排序键：`courseId` 升序
    - 提示：使用 `Comparator.comparing().thenComparing()` 或 `List.sort()`
  - **返回值**：去重并排序后的 `List<EnrollRecord>`

  #### 方法2：`print(List<EnrollRecord> list)`
  - **功能**：逐行打印处理后的列表
  - 调用每个 `EnrollRecord` 的 `toString()` 方法即可满足输出格式
  - 列表为空时打印 `"无选课记录"`

  ---

  ### 三、新建测试类 `EnrollProcessorTest`

  请新建一个带 `main` 方法的测试类，要求如下：

  #### 测试数据构造
  - 至少包含 **10条** 原始记录，覆盖以下场景：

  | 场景 | 说明 |
  |------|------|
  | 正常记录 | 无重复的正常选课记录 |
  | 完全重复 | studentId + courseId + courseName 完全一样 |
  | ID重复但名称不同 | studentId + courseId 一样，但 courseName 不同（应去重） |
  | 同一学生选多门课 | 同一 studentId，不同 courseId（应保留） |
  | 同一课程被多学生选 | 不同 studentId，同一 courseId（应保留） |

  #### 验证逻辑
  - 调用 `EnrollProcessor.process()` 处理原始数据
  - 调用 `EnrollProcessor.print()` 输出结果
  - 在代码中用注释标注每条测试数据的预期行为（保留 or 去重）

  ---

  ### 四、输出要求

  1. **只输出两个文件的完整代码**：`EnrollProcessor.java` 和 `EnrollProcessorTest.java`
  2. 代码风格：不使用 Lombok，使用标准 Java 17 语法
  3. 适当添加注释说明关键逻辑（如去重策略的选择原因）
  4. 不要输出任何解释性文字，只输出代码
```

---

### 第 2 轮：SQL 查询

**用户提示词：**

```
你是一名数据库开发工程师。基于以下表结构，请编写2道SQL查询语句。

  ---

  ### 表结构

  ```sql
  -- 选课记录表
  CREATE TABLE enrollments (
      student_id  VARCHAR(20)  NOT NULL COMMENT '学生ID',
      course_id   VARCHAR(20)  NOT NULL COMMENT '课程ID',
      enroll_time DATETIME     NOT NULL COMMENT '选课时间',
      PRIMARY KEY (student_id, course_id)
  ) COMMENT '选课记录表';

  -- 课程表
  CREATE TABLE courses (
      course_id   VARCHAR(20)  NOT NULL COMMENT '课程ID',
      course_name VARCHAR(50)  NOT NULL COMMENT '课程名称',
      course_type VARCHAR(20)  NOT NULL COMMENT '课程类型：公共课/专业课',
      capacity    INT          NOT NULL COMMENT '课程容量',
      PRIMARY KEY (course_id)
  ) COMMENT '课程表';
  ```

  **关键说明：**
  - `enrollments` 表的联合主键是 `(student_id, course_id)`
  - `course_type` 仅包含两个值：`'公共课'` 和 `'专业课'`
  - 两表通过 `course_id` 关联

  ---

  ### 题目1: 统计每门课程的选课人数

  **要求：**
  - 返回列：`course_id`（课程ID）、`course_name`（课程名称）、`enroll_count`（选课人数）
  - 按 `enroll_count` **降序**排列
  - **所有课程**都要统计，包括无人选的课程（此时 enroll_count = 0）
  - 提示：使用 `LEFT JOIN` + `COUNT()` + `GROUP BY`，注意 `COUNT(column)` 和 `COUNT(*)` 在 LEFT JOIN 场景下的区别

  **预期输出示例：**
  ```
  course_id | course_name | enroll_count
  ----------|-------------|-------------
  C000001   | Java程序设计 | 85
  C000003   | 计算机网络   | 60
  C000005   | 大学英语     | 0
  ```

  ---

  ### 题目2: 统计选课人数超过50人的专业课

  **要求：**
  - 返回列：`course_id`、`course_name`、`enroll_count`（选课人数）
  - 筛选条件：`course_type = '专业课'` **且** 选课人数 > 50
  - 按 `enroll_count` **升序**排列
  - 提示：使用 `INNER JOIN`（只统计有人选的课）+ `HAVING` 对聚合结果过滤，注意 `WHERE` 和 `HAVING` 的执行顺序差异

  **预期输出示例：**
  ```
  course_id | course_name | enroll_count
  ----------|-------------|-------------
  C000008   | 操作系统     | 52
  C000002   | 数据结构     | 67
  C000001   | Java程序设计 | 85
  ```

  ---

  ### 输出要求

  1. 每条SQL语句前写一行注释说明题目编号和功能
  2. 关键语法点（LEFT JOIN vs INNER JOIN、WHERE vs HAVING、COUNT差异）用单行注释标注在SQL旁
  3. 使用标准SQL语法（兼容MySQL 8.0+）
  4. 只输出SQL代码，不要解释
```

---

### 第 3 轮：SpringBoot 后端 + 前端 + 优化（三轮合一）

**用户提示词（第一轮：后端核心）：**

```
你是一名Java后端开发工程师。请使用 **SpringBoot 3.x + Java 17** 生成选课管理系统的后端代码。

  ---

  ### 技术栈约束

  - SpringBoot 3.x（3.0.0 以上）
  - Java 17
  - Maven 构建
  - **不使用JPA/MyBatis等持久层框架**，所有数据在内存中存储（使用 `ConcurrentHashMap` 等并发集合）
  - 使用 Lombok 简化代码

  ---

  ### 一、实体类

  #### 1.1 EnrollRecord（选课记录实体，已有，不可修改）
  #### 1.2 新增 CourseTypeEnum（课程类型枚举）

  ```java
  public enum CourseTypeEnum {
      公共课, 专业课, 选修课;
  }
  ```

  ---

  ### 二、Service 层（核心业务，禁止写在Controller中）

  #### 2.1 `EnrollService`

  **方法1：`processEnrollData(String csvText)`**
  - **入参**：CSV格式的纯文本字符串
  - **处理流程**：
    1. 按换行符拆分，逐行解析CSV（格式：`studentId,courseId,courseName,courseType`）
    2. 自动跳过空行和格式不正确的行（记录 warn 日志）
    3. **去重**：studentId + courseId 组合重复时保留首次出现，使用 `Set<String>` 记录已出现的组合，**时间复杂度 O(n)**
    4. **排序**：先 studentId 升序，再 courseId 升序
    5. **分类存储**：按 courseType 分组，返回 `Map<CourseTypeEnum, List<EnrollRecord>>`
    6. **性能要求**：500条CSV数据解析+去重+排序+分类 ≤ 1秒

  - **返回值**：`Map<CourseTypeEnum, List<EnrollRecord>>`

  **方法2：`searchRecords(String keyword)`**
  - **入参**：搜索关键词（单字段匹配，非多字段联合）
  - **检索逻辑**：按以下优先级匹配（命中任一即返回，支持模糊匹配 `contains`）
  - **性能要求**：1000条以上记录检索 ≤ 1秒
  - **返回值**：`List<EnrollRecord>`（空列表表示无匹配）

  **方法3：`getSampleData()`**
  - 返回后台写死的 **6-8条** 样例选课记录
  - 必须包含三种课程类型，且使用 `processEnrollData()` 处理后返回，模拟真实流程

  #### 2.2 `CsvParserService`

  - 逐行解析CSV文本，返回 `List<EnrollRecord>`
  - 空行跳过，格式错误行记录日志后跳过
  - **单次支持 ≥ 500条**批量解析

  ---

  ### 三、Controller 层

  #### 3.1 `EnrollController`

  **接口1：POST `/api/enroll/import`**
  **接口2：GET `/api/enroll/search?keyword=xxx`**
  **接口3：GET `/api/enroll/sample`**

  ---

  ### 四、通用要求

  1. **统一响应格式**：创建 `Result<T>` 通用响应类
  2. **跨域配置**：添加 `CorsConfig` 允许所有来源
  3. **application.yml**：端口 8080，context-path 为空
  4. **包结构**：
     ```
     com.example.enrollment
     ├── config        (CorsConfig)
     ├── controller    (EnrollController)
     ├── dto           (Result)
     ├── entity        (EnrollRecord, CourseTypeEnum)
     ├── service       (EnrollService, CsvParserService)
     └── EnrollmentApplication (启动类)
     ```
```

**用户提示词（第二轮：前端页面）：**

```
你是一名前端开发工程师。请生成一个**单文件HTML页面**，实现选课数据导入与展示功能。

  ---

  ### 技术要求

  - **单文件**：HTML + CSS + JavaScript 全部写在一个 `.html` 文件中
  - **零框架**：不使用 Vue/React/Bootstrap 等任何框架
  - **原生 Fetch API** 与后端交互
  - **适配后端接口**：假设后端运行在 `http://localhost:8080`

  ---

  ### 页面布局（上下结构）
  [Textarea输入区] [导入/样例按钮]
  [搜索框 + Tab: 全部|公共课|专业课|选修课]
  [表格展示区：学生ID | 课程ID | 课程名称 | 课程类型]
  [统计：共 XX 条记录]

  ---

  ### 功能1：CSV批量导入
  ### 功能2：数据展示（搜索+分类Tab+表格）
  ### 功能3：页面加载自动获取样例数据

  ---

  ### 样式要求
  配色：primary=#1890ff, bg=#f5f5f5, danger=#ff4d4f, success=#52c41a
  最大宽度1000px，圆角卡片，按钮蓝色，Tab选中态蓝色下划线，表格斑马纹
```

**用户提示词（第三轮：优化与边界处理）：**

```
  在前面生成的SpringBoot后端代码基础上，做以下4项优化。

  #### 优化1：CSV解析增强
  - 处理中文逗号兼容
  - 处理字段含引号
  - 处理字段首尾空格：自动 trim
  - 记录跳过的行号到日志

  #### 优化2：去重逻辑可配置
  - 在 `application.yml` 中增加配置项 `enrollment.dedup.enabled=true`

  #### 优化3：增加全局异常处理
  - 添加 `@RestControllerAdvice` 全局异常处理类

  #### 优化4：搜索性能优化
  - 维护3个索引Map（studentIdIndex / courseIdIndex / courseTypeIndex）
  - 每次导入数据后自动重建索引
```

---

### 第 4 轮：系统架构设计

**用户提示词：**

```
你是一名系统架构师。请针对高校选课管理系统，完成以下3项设计任务。

  ---

  ### 背景：已有4张基础表（students, courses, enrollments, teachers）

  ---

  ### 任务1：完善核心数据模型
  **1.1 完善 teachers 表**（至少3个新字段）
  **1.2 新增 `course_assignments` 表**（课程分配表，教师-课程 M:N）
  **1.3 画出 ER 图**（Mermaid 语法，5张表，标注PK/FK/关系类型）

  ---

  ### 任务2：并发风险分析
  **2.1 问题场景描述**：热门课程 capacity=60, enrolled_cnt=59, 1000人同时选课
  **2.2 解决方案**：方案名称、实现方式、选型理由、失败处理

  ---

  ### 任务3：索引设计
  针对3个查询场景设计索引，输出综合对比表

  ---

  ### 输出要求
  1. 文字简洁，面向技术面试官
  2. 每个设计决策都给出理由
```

---

### 第 5 轮：问题修复与优化

**用户提示词（问题清单）：**

```
### 问题1：前端"全部"Tab每次切换都重复排序（业务逻辑泄漏）
### 问题2：搜索是精确匹配而非模糊检索（设计决策需在报告中说明）
### 问题3：CSV解析不支持双引号转义
### 问题4：前端硬编码API地址
### 问题5：`EnrollRecord` 缺少 `public` 修饰符（严重）
### 问题6：测试用 `main` 方法而非测试框架
### 问题7：测试用例中的重复计数标注不准确
### 问题8：分类存储"要求未充分实现（缺自动识别）
### 问题9：性能要求未经验证
### 问题10：核心功能边界处理不一致（搜索无结果200 vs 导入无数据400）
```

---

## 三、AI 生成 vs 人工修改 对照表

### 3.1 完全由 AI 生成（未修改）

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

### 3.2 AI 生成后经人工修改优化（逐文件详述）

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

### 3.3 完全由人工新增（非 AI 生成）

| 文件 | 内容 | 新增原因 |
|------|------|----------|
| `EnrollProcessorUnitTest.java` | 6 个断言式单元测试方法，每个方法独立验证一个场景（去重/排序/边界），失败时抛出 `AssertionError` 并汇总报告 | **测试意识**：替代 println 手工验证，程序化断言通过/失败，可集成到 CI 流程 |
| `CHANGES.md` | 修改总结文档，逐条列出修改文件、原因、影响范围 | **可追溯性**：项目交接时一目了然，面试场景体现工程素养 |
| `AI_COLLABORATION_RECORD.md` | 本文件：完整提示词 + AI/人工分工记录 | **过程透明**：记录完整开发过程，便于复盘和后续优化 |

---

## 四、统计数据

| 维度 | 数量 |
|------|------|
| 对话轮次 | 5 轮 |
| AI 生成文件总数 | 15 个 |
| 完全由 AI 生成未修改 | 12 个文件 / 区域 |
| AI 生成后人工修改 | 6 个文件，涉及 7 处具体修改 |
| 完全由人工新增 | 3 个文件 |
| 人工删除（无用日志/文件） | 1 个文件 + 1 行日志 |
| 涉及修改的问题数 | 10 个（全部处理） |
