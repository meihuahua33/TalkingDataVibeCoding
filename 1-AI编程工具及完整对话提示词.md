# AI 编程工具及完整对话提示词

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
