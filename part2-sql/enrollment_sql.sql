-- ============================================================
-- 高校选课管理系统 - SQL编程题目
-- 基于选课记录表（enrollments）和课程表（courses）
-- ============================================================

-- 表结构参考：
-- enrollments 表：
--   student_id  VARCHAR(20)  学生ID（主键部分）
--   course_id   VARCHAR(20)  课程ID（主键部分）
--   enroll_time DATETIME     选课时间

-- courses 表：
--   course_id   VARCHAR(20)  课程ID（主键）
--   course_name VARCHAR(50)  课程名称
--   course_type VARCHAR(20)  课程类型（公共课/专业课）
--   capacity    INT          课程容量

-- ============================================================
-- 题目1：统计每门课程的选课人数
-- 使用 GROUP BY
-- 返回：课程ID、课程名称、选课人数（别名：enroll_count）
-- 结果按选课人数降序排序
-- ============================================================

SELECT
    c.course_id,
    c.course_name,
    COUNT(e.student_id) AS enroll_count
FROM
    courses c
    LEFT JOIN enrollments e ON c.course_id = e.course_id
GROUP BY
    c.course_id, c.course_name
ORDER BY
    enroll_count DESC;

-- 说明：
-- 1. 使用 LEFT JOIN 确保无人选课的课程也会出现在结果中（enroll_count为0）
-- 2. GROUP BY 按 course_id 和 course_name 分组，统计每门课程的选课人数
-- 3. ORDER BY enroll_count DESC 按选课人数降序排列


-- ============================================================
-- 题目2：统计选课人数超过50人的专业课
-- 使用 GROUP BY + HAVING
-- 返回：课程ID、课程名称、选课人数
-- 结果按选课人数升序排序
-- ============================================================

SELECT
    c.course_id,
    c.course_name,
    COUNT(e.student_id) AS enroll_count
FROM
    courses c
    INNER JOIN enrollments e ON c.course_id = e.course_id
WHERE
    c.course_type = '专业课'
GROUP BY
    c.course_id, c.course_name
HAVING
    COUNT(e.student_id) > 50
ORDER BY
    enroll_count ASC;

-- 说明：
-- 1. WHERE 先筛选课程类型为"专业课"的记录
-- 2. GROUP BY 按 course_id 和 course_name 分组统计
-- 3. HAVING 过滤分组后选课人数超过50人的课程（HAVING用于分组后的条件过滤）
-- 4. INNER JOIN 确保只统计有选课记录的课程（无人选课的专业课不需要展示）
-- 5. ORDER BY enroll_count ASC 按选课人数升序排列