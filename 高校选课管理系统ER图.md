# 高校选课管理系统 — 核心数据模型 ER 图

```mermaid
erDiagram
    students ||--o{ enrollments : "1:N"
    courses ||--o{ enrollments : "1:N"
    teachers ||--o{ course_assignments : "1:N"
    courses ||--o{ course_assignments : "1:N"

    students {
        VARCHAR_20 student_id PK
        VARCHAR_50 student_name
        VARCHAR_50 major
        VARCHAR_4 grade
        VARCHAR_100 email
        VARCHAR_20 phone
    }

    courses {
        VARCHAR_20 course_id PK
        VARCHAR_50 course_name
        VARCHAR_20 course_type
        INT capacity
        INT enrolled_cnt
        DECIMAL_3_1 credit
    }

    teachers {
        VARCHAR_20 teacher_id PK
        VARCHAR_50 teacher_name
        VARCHAR_50 department
        VARCHAR_20 title
        VARCHAR_100 email
        VARCHAR_20 phone
    }

    enrollments {
        VARCHAR_20 student_id PK_FK
        VARCHAR_20 course_id PK_FK
        DATETIME enroll_time
        DECIMAL_4_1 score
    }

    course_assignments {
        BIGINT id PK
        VARCHAR_20 teacher_id FK
        VARCHAR_20 course_id FK
        VARCHAR_11 semester
        VARCHAR_50 classroom
        VARCHAR_50 schedule_time
    }
```
