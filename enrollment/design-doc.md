## 任务1: 完善核心数据模型

### 1.1 完善 teachers 表

新增 4 个字段：

| 新字段 | 类型 | 业务含义 |
|--------|------|----------|
| `department` | VARCHAR(50) | 所属院系，用于按院系统计教师资源、分配教学任务 |
| `email` | VARCHAR(100) | 教师邮箱，教务通知、学生联系、系统账号绑定 |
| `phone` | VARCHAR(20) | 联系电话，紧急事务（调课/停课）快速联系 |
| `hire_date` | DATE | 入职日期，用于教龄计算、排课优先级参考 |

```sql
ALTER TABLE teachers ADD COLUMN department VARCHAR(50) COMMENT '所属院系';
ALTER TABLE teachers ADD COLUMN email      VARCHAR(100) COMMENT '教师邮箱';
ALTER TABLE teachers ADD COLUMN phone      VARCHAR(20) COMMENT '联系电话';
ALTER TABLE teachers ADD COLUMN hire_date  DATE COMMENT '入职日期';
```

### 1.2 新增 course_assignments 表

教师与课程是 **M:N** 关系（一个教师教多门课，一门公共课可能有多个教师合班教学），需要中间表。

```sql
CREATE TABLE course_assignments (
    id            BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '自增主键',
    teacher_id    VARCHAR(20) NOT NULL COMMENT '教师ID',
    course_id     VARCHAR(20) NOT NULL COMMENT '课程ID',
    semester      VARCHAR(11) NOT NULL COMMENT '学期，如 2024-2025-1',
    classroom     VARCHAR(50) COMMENT '上课地点，如 教学楼A301',
    schedule_time VARCHAR(50) COMMENT '上课时间，如 周一 1-2节,周三 3-4节',
    UNIQUE KEY uk_teacher_course_sem (teacher_id, course_id, semester),
    FOREIGN KEY (teacher_id) REFERENCES teachers(teacher_id),
    FOREIGN KEY (course_id) REFERENCES courses(course_id)
) COMMENT '课程分配表（教师-课程 M:N）';
```

**字段说明：**
- `semester` — 核心字段。同一教师在不同学期教同一门课，需要按学期区分
- `classroom` / `schedule_time` — 排课刚需。教务管理系统必须有上课地点和时间
- `UNIQUE KEY uk_teacher_course_sem` — 防止同一教师在同一学期被重复分配到同一门课

**关联关系：**
- `teachers` 1:N `course_assignments` N:1 `courses`

### 1.3 ER 图

```mermaid
erDiagram
    STUDENTS {
        VARCHAR student_id PK "学生ID S+6位"
        VARCHAR student_name "学生姓名"
        VARCHAR major "专业"
    }

    COURSES {
        VARCHAR course_id PK "课程ID C+6位"
        VARCHAR course_name "课程名称"
        INT capacity "课程容量"
        INT enrolled_cnt "当前已选人数"
    }

    TEACHERS {
        VARCHAR teacher_id PK "教师ID T+6位"
        VARCHAR teacher_name "教师姓名"
        VARCHAR department "所属院系"
    }

    ENROLLMENTS {
        VARCHAR student_id PK_FK "学生ID"
        VARCHAR course_id PK_FK "课程ID"
        DATETIME enroll_time "选课时间"
    }

    COURSE_ASSIGNMENTS {
        BIGINT id PK "自增主键"
        VARCHAR teacher_id FK "教师ID"
        VARCHAR course_id FK "课程ID"
        VARCHAR semester "学期"
    }

    STUDENTS ||--o{ ENROLLMENTS : "选课 M:N"
    COURSES ||--o{ ENROLLMENTS : "被选 M:N"
    TEACHERS ||--o{ COURSE_ASSIGNMENTS : "授课 1:N"
    COURSES ||--o{ COURSE_ASSIGNMENTS : "被分配 1:N"
```

**关系类型说明：**
- STUDENTS : ENROLLMENTS = 1:N（一个学生有多条选课记录）
- COURSES : ENROLLMENTS = 1:N（一门课程被多个学生选）
- ENROLLMENTS 本身就是 M:N 的中间表，联合主键 `(student_id, course_id)` 承载多对多关系
- TEACHERS : COURSE_ASSIGNMENTS = 1:N，COURSES : COURSE_ASSIGNMENTS = 1:N，两者共同实现教师-课程 M:N

---

## 任务2: 并发风险分析

### 2.1 问题场景描述

**场景：** 热门课程 capacity=60，enrolled_cnt=59，1000 名学生同一秒点击选课。

**具体并发问题 —— Lost Update + 超额选课：**

```
时间线（无锁情况下）：
T1: SELECT enrolled_cnt FROM courses WHERE course_id='C001'  → 读到 59
T2: SELECT enrolled_cnt FROM courses WHERE course_id='C001'  → 读到 59
T1: 判断 59 < 60 ✓ → INSERT enrollments → UPDATE enrolled_cnt=60
T2: 判断 59 < 60 ✓ → INSERT enrollments → UPDATE enrolled_cnt=60
```

根源是 **读-判-写** 三步不是原子操作。在默认的 REPEATABLE-READ 隔离级别下，T1 和 T2 各自读到 59，都认为自己可以选课，最终 enrolled_cnt 变成 60 但实际插入了 61 条选课记录（甚至更多），导致 **超容**（overbooking）。1000 并发下，这个窗口被放大了数百倍。

### 2.2 解决方案

| 项目 | 说明 |
|------|------|
| **方案名称** | 数据库原子更新（Atomic UPDATE with WHERE condition） |
| **实现方式** | ```sql\n-- 一步完成"检查容量 + 扣减库存"，利用 InnoDB 行锁保证原子性\nUPDATE courses\nSET enrolled_cnt = enrolled_cnt + 1\nWHERE course_id = ?\n  AND enrolled_cnt < capacity;\n\n-- affected rows = 1 → 扣减成功 → 执行 INSERT enrollments\n-- affected rows = 0 → 容量已满 → 返回失败，不插入\n\nINSERT INTO enrollments (student_id, course_id)\nVALUES (?, ?);\n``` |
| **选它而非其他方案的理由** | 1. **零额外依赖**：只用 MySQL InnoDB 的行锁机制，无需引入 Redis/ZK，架构最简单\n2. **锁粒度最优**：行锁只锁目标 course 那一行，不同课程之间完全并行，互不影响\n3. **匹配并发量**：InnoDB 行锁争抢在毫秒级完成，1000 并发打到同一行，60 个成功，其余 940 个立即得到"已满"结果\n> 对比乐观锁：乐观锁在超高并发下重试次数暴增（940 人每人都至少重试一次），体验差且浪费 DB 资源\n> 对比悲观锁 SELECT FOR UPDATE：多了一次 SELECT，不如原子 UPDATE 一步到位 |
| **失败处理** | HTTP 200 + `{ "code": 409, "message": "该课程已满，请选择其他课程" }`\n前端显示红色提示并推荐同类型未满课程（如调用"同类课程推荐"接口） |

---

## 任务3: 索引设计

### 场景1：学生查看自己的选课列表

```sql
SELECT e.course_id, c.course_name, c.course_type, c.credit, e.enroll_time
FROM enrollments e
JOIN courses c ON e.course_id = c.course_id
WHERE e.student_id = 'S000001'
ORDER BY e.enroll_time DESC;
```

**索引建议：**
- `enrollments`：联合索引 `idx_student_enroll(student_id, enroll_time, course_id)`
- `courses`：主键索引 `course_id`（已有）

**加索引前后的查询计划差异：**
- **加索引前**：全表扫描 enrollments（type=ALL），逐行过滤 student_id，再用 filesort 按 enroll_time 排序。100 万选课记录时扫描全表。
- **加索引后**：索引直接定位 student_id='S000001' 的区间（type=ref），索引中 enroll_time 已排序，无需 filesort。course_id 在索引中作为覆盖列，但 JOIN 仍需回表查 courses。一个学生的选课通常 ≤ 30 条，读取行数从百万级降至数十行。

### 场景2：统计每门课程的实时选课人数

```sql
SELECT course_id, COUNT(*) AS cnt
FROM enrollments
GROUP BY course_id;
```

**索引建议：**
- `enrollments`：可利用联合主键 `(student_id, course_id)` 的 `course_id` 部分做松散索引扫描（Loose Index Scan）。如果该查询频率极高，可额外创建 `idx_enroll_course(course_id)` 让优化器选择更直接的路径。

**追问：1000 万条记录的更优方案：**

直接用 `courses.enrolled_cnt` 替代 COUNT，无需查询 enrollments 表：

```sql
SELECT course_id, enrolled_cnt AS cnt FROM courses;
```

`enrolled_cnt` 是预聚合字段，每次选课/退课时通过原子 UPDATE 维护，**将 O(n) 的 GROUP BY 聚合降为 O(1) 的字段读取**。10M 行的 GROUP BY 需要创建临时表+filesort（秒级），而读 enrolled_cnt 是单行索引扫描（毫秒级），性能差距 1000 倍以上。

### 场景3：按课程类型+选课人数排序

```sql
SELECT c.course_id, c.course_name, c.enrolled_cnt
FROM courses c
WHERE c.course_type = '专业课'
ORDER BY c.enrolled_cnt DESC;
```

**索引建议：**
- `courses`：联合索引 `idx_type_cnt(course_type, enrolled_cnt)`

**索引类型选择理由：**
- 普通联合索引（非唯一）。`course_type` 等值查询在前，`enrolled_cnt` 排序在后，完全匹配索引最左前缀规则
- WHERE 走 `course_type` 索引过滤，ORDER BY 走同一索引的 `enrolled_cnt` 部分，**避免 filesort**
- 不需要覆盖索引，因为 `course_id`、`course_name` 仍需回表（SELECT 的列多于索引列），但过滤+排序在索引层完成已足够高效

### 综合对比表

| 场景 | 索引表 | 索引列 | 索引类型 | 理由 |
|------|--------|--------|----------|------|
| 场景1 | enrollments | `(student_id, enroll_time, course_id)` | 联合索引 | student_id 等值过滤 + enroll_time 排序，消除 filesort；course_id 用于覆盖 JOIN 列 |
| 场景1 | courses | `course_id` | 主键索引（已有） | JOIN 时按 course_id 回表取 course_name/credit |
| 场景2 | enrollments | `course_id` | 普通索引 | 加速 GROUP BY 的松散索引扫描（但更推荐直接读 courses.enrolled_cnt） |
| 场景3 | courses | `(course_type, enrolled_cnt)` | 联合索引 | course_type 等值过滤在前，enrolled_cnt 排序在后，完美匹配最左前缀，消除 filesort |
