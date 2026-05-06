package com.enrollment.controller;

import com.enrollment.entity.EnrollRecord;
import com.enrollment.service.EnrollmentService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 选课管理Controller层
 * 仅负责请求转发和响应封装，所有业务逻辑由Service层处理
 * 严格遵循Controller → Service → 实体层架构
 */
@Controller
public class EnrollmentController {

    private final EnrollmentService enrollmentService;

    /**
     * 通过构造器注入Service，遵循Spring最佳实践
     */
    public EnrollmentController(EnrollmentService enrollmentService) {
        this.enrollmentService = enrollmentService;
    }

    /**
     * 首页：展示样例数据（页面加载时自动展示）
     * 路径：/
     */
    @GetMapping("/")
    public String index(Model model) {
        // 样例数据直接在页面加载时展示
        List<EnrollRecord> sampleRecords = enrollmentService.getSampleRecords();
        model.addAttribute("records", sampleRecords);

        // 分类数据
        Map<String, List<EnrollRecord>> categoryMap = enrollmentService.getRecordsByCategory();
        model.addAttribute("categoryMap", categoryMap);

        // 标记当前显示的是样例数据
        model.addAttribute("dataSource", "sample");
        model.addAttribute("searchKeyword", "");

        return "index";
    }

    /**
     * CSV数据批量导入
     * 页面上传的CSV数据提交至后端，经去重、排序、分类处理后回显至页面展示
     * 路径：/import
     *
     * @param csvData 用户输入的CSV格式数据
     */
    @PostMapping("/import")
    public String importCsv(@RequestParam("csvData") String csvData, Model model) {
        // 调用Service层处理：去重、排序、分类
        List<EnrollRecord> processedRecords = enrollmentService.importCsvData(csvData);
        model.addAttribute("records", processedRecords);

        // 分类数据
        Map<String, List<EnrollRecord>> categoryMap = enrollmentService.getRecordsByCategory();
        model.addAttribute("categoryMap", categoryMap);

        // 标记当前显示的是导入数据
        model.addAttribute("dataSource", "imported");
        model.addAttribute("importMessage", "数据导入成功！去重后共 " + processedRecords.size() + " 条记录");
        model.addAttribute("searchKeyword", "");

        return "index";
    }

    /**
     * 选课检索：支持按学生ID、课程ID、课程名称、课程类型检索
     * 路径：/search
     *
     * @param keyword 检索关键词
     */
    @GetMapping("/search")
    public String search(@RequestParam(value = "keyword", required = false, defaultValue = "") String keyword, Model model) {
        List<EnrollRecord> records = enrollmentService.searchRecords(keyword);
        model.addAttribute("records", records);

        // 分类数据（基于检索结果）
        Map<String, List<EnrollRecord>> categoryMap = enrollmentService.getRecordsByCategory();
        model.addAttribute("categoryMap", categoryMap);

        // 检索不到时提示"无匹配选课记录"
        if (records.isEmpty() && !keyword.isEmpty()) {
            model.addAttribute("searchMessage", "无匹配选课记录");
        } else if (!keyword.isEmpty()) {
            model.addAttribute("searchMessage", "找到 " + records.size() + " 条匹配记录");
        }

        model.addAttribute("dataSource", "search");
        model.addAttribute("searchKeyword", keyword);

        return "index";
    }

    /**
     * 清空导入数据，恢复为样例数据
     * 路径：/clear
     */
    @GetMapping("/clear")
    public String clear(Model model) {
        enrollmentService.clearAll();

        List<EnrollRecord> sampleRecords = enrollmentService.getSampleRecords();
        model.addAttribute("records", sampleRecords);

        Map<String, List<EnrollRecord>> categoryMap = enrollmentService.getRecordsByCategory();
        model.addAttribute("categoryMap", categoryMap);

        model.addAttribute("dataSource", "sample");
        model.addAttribute("clearMessage", "数据已清空，恢复为样例数据");
        model.addAttribute("searchKeyword", "");

        return "index";
    }
}