# 分析及设计 - 高校选课管理系统核心数据架构

## 1. 核心数据模型

### 1.1 完善后的数据表设计

在前两题的 enrollments（选课记录表）和 courses（课程表）基础上，补充教师表（teachers）和完整的学生表（students），完善各表字段。

#### 学生表（students）

| 字段名 | 数据类型 | 说明 |
|--------|---------|------|
| student_id | VARCHAR(20) | 学生ID（主键），格式：S+6位数字 |
| student_name | VARCHAR(50) | 学生姓名 |
| gender | VARCHAR(5) | 性别 |
| grade | VARCHAR(10) | 年级（如：2023级） |
| major | VARCHAR(50) | 专业 |
| department | VARCHAR(50) | 所属院系 |
| email | VARCHAR(100) | 邮箱 |
| enrollment_year | INT | 入学年份 |

#### 教师表（teachers）

| 字段名 | 数据类型 | 说明 |
|--------|---------|------|
| teacher_id | VARCHAR(20) | 教师ID（主键），格式：T+6位数字 |
| teacher_name | VARCHAR(50) | 教师姓名 |
| gender | VARCHAR(5) | 性别 |
| title | VARCHAR(20) | 职称（教授/副教授/讲师/助教） |
| department | VARCHAR(50) | 所属院系 |
| email | VARCHAR(100) | 邮箱 |
| phone | VARCHAR(20) | 电话 |

#### 课程表（courses）

| 字段名 | 数据类型 | 说明 |
|--------|---------|------|
| course_id | VARCHAR(20) | 课程ID（主键），格式：C+6位数字 |
| course_name | VARCHAR(50) | 课程名称 |
| course_type | VARCHAR(20) | 课程类型（公共课/专业课/选修课） |
| capacity | INT | 课程容量 |
| credit | INT | 学分 |
| teacher_id | VARCHAR(20) | 授课教师ID（外键 → teachers） |
| semester | VARCHAR(20) | 开课学期（如：2024春） |
| classroom | VARCHAR(50) | 教室 |

#### 选课记录表（enrollments）

| 字段名 | 数据类型 | 说明 |
|--------|---------|------|
| student_id | VARCHAR(20) | 学生ID（主键部分，外键 → students） |
| course_id | VARCHAR(20) | 课程ID（主键部分，外键 → courses） |
| enroll_time | DATETIME | 选课时间 |
| status | VARCHAR(10) | 选课状态（已选/已退/待审核） |

### 1.2 表间关联关系

| 关系类型 | 说明 |
|---------|------|
| students ↔ enrollments | 一对多：一个学生可以有多条选课记录 |
| courses ↔ enrollments | 一对多：一门课程可以被多名学生选修 |
| teachers ↔ courses | 一对多：一位教师可以开设多门课程（授课） |
| students ↔ courses | 多对多：通过 enrollments 中间表实现，一个学生可选多门课，一门课可被多名学生选 |

### 1.3 ER图

```mermaid
erDiagram
    STUDENT {
        string student_id PK "学生ID"
        string student_name "学生姓名"
        string gender "性别"
        string grade "年级"
        string major "专业"
        string department "院系"
        string email "邮箱"
        int enrollment_year "入学年份"
    }

    TEACHER {
        string teacher_id PK "教师ID"
        string teacher_name "教师姓名"
        string gender "性别"
        string title "职称"
        string department "院系"
        string email "邮箱"
        string phone "电话"
    }

    COURSE {
        string course_id PK "课程ID"
        string course_name "课程名称"
        string course_type "课程类型"
        int capacity "课程容量"
        int credit "学分"
        string teacher_id FK "授课教师ID"
        string semester "开课学期"
        string classroom "教室"
    }

    ENROLLMENT {
        string student_id PK_FK "学生ID"
        string course_id PK_FK "课程ID"
        datetime enroll_time "选课时间"
        string status "选课状态"
    }

    STUDENT ||--o{ ENROLLMENT : "选修"
    COURSE ||--o{ ENROLLMENT : "被选"
    TEACHER ||--o{ COURSE : "授课"
```

ER图说明：
- **STUDENT ↔ ENROLLMENT**：一个学生（student）可以有多条选课记录（enrollment），形成一对多关系
- **COURSE ↔ ENROLLMENT**：一门课程（course）可以被多个学生选修，同样是一对多关系
- **TEACHER ↔ COURSE**：一位教师（teacher）可以教授多门课程，形成一对多关系
- **STUDENT ↔ COURSE**：通过中间表 ENROLLMENT 实现多对多关系

---

## 2. 并发风险分析及解决方案

### 2.1 核心并发问题：选课高峰期"超选"问题

在选课高峰期（如开学第一周），大量学生同时抢选热门课程，最核心的并发问题是**课程容量超限**（即选课人数超过课程设定的capacity上限）。

**问题场景**：
假设课程C000001容量为50人，当前已有49人选中。在选课高峰期，同一时刻有3名学生（S001、S002、S003）同时提交选课请求。如果系统没有并发控制：
- 3个请求同时读取当前选课人数=49
- 3个请求均判断 49 < 50，通过容量校验
- 3个请求均写入选课记录
- 最终选课人数变为52，超过容量50，出现"超选"

这就是典型的**读-写竞态条件**（Read-Write Race Condition），属于"先读后写"的并发冲突。

### 2.2 简单可行的解决方案：数据库层面使用乐观锁

**乐观锁方案**：
在课程表（courses）中增加一个 `version` 字段（整型，初始值为0），每次选课操作时：

1. 读取课程信息（包括当前选课人数和version值）
2. 检查选课人数是否 < capacity
3. 更新选课记录时，同时在WHERE条件中带上version值：`UPDATE courses SET version = version + 1 WHERE course_id = ? AND version = ?`
4. 如果更新影响行数为0，说明version已被其他事务修改（其他学生已先选成功），需要重新尝试

**SQL实现示例**：

```sql
-- Step1: 查询课程容量和当前版本号
SELECT capacity, version FROM courses WHERE course_id = 'C000001';

-- Step2: 查询当前选课人数
SELECT COUNT(*) FROM enrollments WHERE course_id = 'C000001' AND status = '已选';

-- Step3: 判断是否超出容量（业务逻辑层判断）
-- 如果当前选课人数 < capacity，继续

-- Step4: 插入选课记录 + 更新版本号（同一事务中）
BEGIN;
INSERT INTO enrollments (student_id, course_id, enroll_time, status)
VALUES ('S000001', 'C000001', NOW(), '已选');

UPDATE courses SET version = version + 1
WHERE course_id = 'C000001' AND version = 之前读取的版本号;
-- 如果UPDATE影响行数为0，说明并发冲突，需要回滚并重试
COMMIT;
```

**优势**：
- 实现简单，只需在courses表加一个version字段
- 无需引入额外的分布式锁组件
- 在冲突概率较低的场景（选课高峰期虽有并发，但单门课程同时抢选的学生数一般不超过10人）下性能较好
- 冲突时自动重试即可，不需要阻塞等待

**不足及补充**：
- 如果冲突概率很高（极端热门课程），可退化为悲观锁方案：使用 `SELECT ... FOR UPDATE` 直接锁住课程行，保证串行化选课

---

## 3. 索引设计

### 3.1 选课记录表（enrollments）索引设计

| 索引名称 | 索引类型 | 索引字段 | 设计理由 |
|---------|---------|---------|---------|
| idx_enroll_course | 普通索引（B+Tree） | course_id | ① 支持按课程ID统计选课人数（GROUP BY场景）；② 支持检索功能中按课程ID查询；③ WHERE course_id = ? 的快速定位 |
| idx_enroll_student | 普通索引（B+Tree） | student_id | ① 支持检索功能中按学生ID查询；② WHERE student_id = ? 的快速定位 |
| idx_enroll_course_status | 复合索引（B+Tree） | (course_id, status) | ① 精确支持"统计某课程已选人数"的查询：SELECT COUNT(*) WHERE course_id = ? AND status = '已选'；② 复合索引可同时满足按course_id和按course_id+status两种查询，避免冗余索引 |
| idx_enroll_time | 普通索引（B+Tree） | enroll_time | ① 支持按选课时间排序和范围查询（如查询某时间段内的选课记录）；② 选课高峰期按时间统计分析 |

**说明**：enrollments的主键本身就是(student_id, course_id)的复合主键，已经覆盖了"按学生ID+课程ID联合查询"和去重判断的场景，因此不需要额外为(student_id, course_id)建索引。

### 3.2 课程表（courses）索引设计

| 索引名称 | 索引类型 | 紙引字段 | 设计理由 |
|---------|---------|---------|---------|
| idx_course_type | 普通索引（B+Tree） | course_type | ① 支持按课程类型筛选（WHERE course_type = '专业课'）；② 配合GROUP BY统计各类型课程数量 |
| idx_course_teacher | 普通索引（B+Tree） | teacher_id | ① 支持查询某教师开设的所有课程（WHERE teacher_id = ?）；② 外键字段建索引，提升JOIN查询性能 |
| idx_course_name | 普通索引（B+Tree） | course_name | ① 支持检索功能中按课程名称查询（WHERE course_name LIKE '%关键词%'）；② 注意：LIKE前缀匹配可用索引，全文模糊匹配效果有限 |
| idx_course_type_capacity | 复合索引（B+Tree） | (course_type, capacity) | ① 精确支持"查找选课人数超过容量的专业课"等复合条件查询；② WHERE course_type = ? AND capacity > ? 可利用索引同时过滤两个条件 |

**说明**：courses的主键是course_id，已覆盖按课程ID的单值查询。teacher_id作为外键字段必须建索引，否则enrollments与courses的JOIN查询以及courses与teachers的JOIN查询会产生全表扫描。

### 3.3 总体索引设计原则总结

1. **主键即天然索引**：enrollments的(student_id, course_id)复合主键、courses的course_id主键已覆盖高频的精确匹配查询
2. **外键必建索引**：teacher_id（外键→teachers）必须建索引，确保JOIN查询效率
3. **复合索引优于多个单列索引**：(course_id, status)复合索引同时满足单列course_id查询和双列联合查询，遵循"最左前缀原则"
4. **避免过度索引**：索引会降低INSERT/UPDATE性能（选课高峰期频繁写入），因此只为高频查询场景建索引，不建冗余索引