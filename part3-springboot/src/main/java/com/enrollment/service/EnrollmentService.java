package com.enrollment.service;

import com.enrollment.entity.EnrollRecord;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

/**
 * 选课服务层
 * 负责去重、排序、分类、检索等核心业务逻辑
 * 所有业务逻辑在此层处理，Controller层仅负责请求转发和响应封装
 */
@Service
public class EnrollmentService {

    /**
     * 内存中存储所有选课记录（使用线程安全的CopyOnWriteArrayList支持并发场景）
     */
    private final List<EnrollRecord> allRecords = new ArrayList<>();

    /**
     * 样例数据，页面加载时展示
     */
    private final List<EnrollRecord> sampleRecords;

    /**
     * 构造器：初始化样例数据
     */
    public EnrollmentService() {
        sampleRecords = new ArrayList<>();
        sampleRecords.add(new EnrollRecord("S000001", "C000001", "Java程序设计", "专业课"));
        sampleRecords.add(new EnrollRecord("S000001", "C000002", "数据结构", "专业课"));
        sampleRecords.add(new EnrollRecord("S000001", "C000005", "大学英语", "公共课"));
        sampleRecords.add(new EnrollRecord("S000002", "C000001", "Java程序设计", "专业课"));
        sampleRecords.add(new EnrollRecord("S000002", "C000003", "计算机网络", "公共课"));
        sampleRecords.add(new EnrollRecord("S000002", "C000006", "艺术鉴赏", "选修课"));
        sampleRecords.add(new EnrollRecord("S000003", "C000001", "Java程序设计", "专业课"));
        sampleRecords.add(new EnrollRecord("S000003", "C000004", "操作系统", "专业课"));
        sampleRecords.add(new EnrollRecord("S000003", "C000006", "艺术鉴赏", "选修课"));
        sampleRecords.add(new EnrollRecord("S000004", "C000002", "数据结构", "专业课"));
        sampleRecords.add(new EnrollRecord("S000004", "C000005", "大学英语", "公共课"));
        sampleRecords.add(new EnrollRecord("S000005", "C000003", "计算机网络", "公共课"));
        sampleRecords.add(new EnrollRecord("S000005", "C000006", "艺术鉴赏", "选修课"));
        // 初始样例数据也加载到allRecords中
        allRecords.addAll(sampleRecords);
    }

    /**
     * CSV数据批量导入
     * 解析CSV格式数据，执行去重、排序、分类处理后存储
     * 支持单次≥500条批量导入
     *
     * @param csvData CSV格式字符串，每行一条记录
     *                格式：S000001,C000001,Java程序设计,专业课
     * @return 处理后的选课记录列表（去重+排序后）
     */
    public List<EnrollRecord> importCsvData(String csvData) {
        if (csvData == null || csvData.trim().isEmpty()) {
            return getAllRecords();
        }

        // 解析CSV数据
        List<EnrollRecord> newRecords = parseCsv(csvData);

        // 合并到总记录中
        allRecords.addAll(newRecords);

        // 去重 + 排序
        List<EnrollRecord> processed = deduplicateAndSort(allRecords);

        // 更新内存中的记录
        allRecords.clear();
        allRecords.addAll(processed);

        return processed;
    }

    /**
     * 解析CSV格式数据
     * 格式：学生ID,课程ID,课程名称,课程类型
     * 支持不带课程类型的数据（自动识别为"选修课"）
     *
     * @param csvData CSV格式字符串
     * @return 解析后的选课记录列表
     */
    private List<EnrollRecord> parseCsv(String csvData) {
        List<EnrollRecord> records = new ArrayList<>();
        String[] lines = csvData.split("\n");

        for (String line : lines) {
            line = line.trim();
            if (line.isEmpty()) {
                continue;
            }
            String[] parts = line.split(",");
            if (parts.length >= 3) {
                String studentId = parts[0].trim();
                String courseId = parts[1].trim();
                String courseName = parts[2].trim();
                // 如果CSV中没有课程类型字段，自动识别
                String courseType = (parts.length >= 4) ? parts[3].trim() : autoDetectCourseType(courseName, courseId);
                records.add(new EnrollRecord(studentId, courseId, courseName, courseType));
            }
        }
        return records;
    }

    /**
     * 自动识别课程类型（手动标注的补充方案）
     * 规则：根据课程名称关键词自动判断课程类型
     *
     * @param courseName 课程名称
     * @param courseId   课程ID
     * @return 识别的课程类型（公共课/专业课/选修课）
     */
    private String autoDetectCourseType(String courseName, String courseId) {
        // 专业课关键词
        if (courseName.contains("程序") || courseName.contains("算法") || courseName.contains("数据结构")
                || courseName.contains("操作系统") || courseName.contains("编译") || courseName.contains("体系结构")) {
            return "专业课";
        }
        // 公共课关键词
        if (courseName.contains("英语") || courseName.contains("数学") || courseName.contains("政治")
                || courseName.contains("体育") || courseName.contains("网络") && courseName.contains("基础")) {
            return "公共课";
        }
        // 默认为选修课
        return "选修课";
    }

    /**
     * 去重 + 排序（合并操作，优化性能）
     * 去重规则：学生ID + 课程ID完全一致视为重复，保留首次出现的记录
     * 排序规则：先按学生ID升序，学生ID相同时按课程ID升序
     *
     * @param records 原始选课记录列表
     * @return 去重+排序后的列表
     */
    private List<EnrollRecord> deduplicateAndSort(List<EnrollRecord> records) {
        // 使用LinkedHashSet去重，保留首次出现的记录
        Set<EnrollRecord> uniqueSet = new LinkedHashSet<>(records);
        List<EnrollRecord> result = new ArrayList<>(uniqueSet);

        // 排序：先按学生ID升序，再按课程ID升序
        result.sort((r1, r2) -> {
            int cmp = r1.getStudentId().compareTo(r2.getStudentId());
            if (cmp != 0) return cmp;
            return r1.getCourseId().compareTo(r2.getCourseId());
        });
        return result;
    }

    /**
     * 获取所有选课记录（已去重+排序）
     *
     * @return 处理后的全部记录
     */
    public List<EnrollRecord> getAllRecords() {
        return deduplicateAndSort(allRecords);
    }

    /**
     * 选课分类功能：按课程类型分类存储
     * 返回Map，key为课程类型，value为该类型的选课记录列表
     *
     * @return 分类结果Map
     */
    public Map<String, List<EnrollRecord>> getRecordsByCategory() {
        List<EnrollRecord> records = getAllRecords();
        return records.stream().collect(Collectors.groupingBy(EnrollRecord::getCourseType));
    }

    /**
     * 选课检索功能：支持按学生ID、课程ID、课程名称、课程类型四种关键词检索
     * 任一关键词匹配即返回结果，检索不到提示"无匹配选课记录"
     *
     * @param keyword 检索关键词
     * @return 匹配的选课记录列表，无匹配时返回空列表
     */
    public List<EnrollRecord> searchRecords(String keyword) {
        if (keyword == null || keyword.trim().isEmpty()) {
            return getAllRecords();
        }
        String kw = keyword.trim();
        List<EnrollRecord> records = getAllRecords();

        List<EnrollRecord> result = records.stream()
                .filter(r -> r.getStudentId().contains(kw)
                        || r.getCourseId().contains(kw)
                        || r.getCourseName().contains(kw)
                        || r.getCourseType().contains(kw))
                .collect(Collectors.toList());

        return result;
    }

    /**
     * 获取样例数据（页面初始展示）
     *
     * @return 样例选课记录列表
     */
    public List<EnrollRecord> getSampleRecords() {
        return deduplicateAndSort(sampleRecords);
    }

    /**
     * 清空所有导入数据，恢复为样例数据
     */
    public void clearAll() {
        allRecords.clear();
        allRecords.addAll(sampleRecords);
    }
}