-- ============================================================
-- 题目1：统计每门课程的选课人数（含无人选课程）
-- 关键点：LEFT JOIN 保留 courses 全部行，COUNT(e.student_id) 不计数 NULL
-- ============================================================
SELECT
    c.course_id,
    c.course_name,
    COUNT(e.student_id) AS enroll_count   -- COUNT(column) 忽略 NULL，无人选时返回 0
FROM courses c
LEFT JOIN enrollments e ON c.course_id = e.course_id   -- LEFT JOIN 确保无人选课程也保留
GROUP BY c.course_id, c.course_name
ORDER BY enroll_count DESC;


-- ============================================================
-- 题目2：统计选课人数超过50人的专业课
-- 关键点：INNER JOIN 自动排除无人选课程；WHERE 过滤原始行，HAVING 过滤聚合结果
-- ============================================================
SELECT
    c.course_id,
    c.course_name,
    COUNT(e.student_id) AS enroll_count
FROM courses c
INNER JOIN enrollments e ON c.course_id = e.course_id   -- INNER JOIN 只保留有人选的课程
WHERE c.course_type = '专业课'                            -- WHERE 在分组前过滤课程类型
GROUP BY c.course_id, c.course_name
HAVING COUNT(e.student_id) > 50                          -- HAVING 在分组后过滤聚合值
ORDER BY enroll_count ASC;                               -- 升序排列
