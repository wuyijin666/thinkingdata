import java.util.*;

/**
 * 学生选课基础处理工具
 * 实现去重、排序、输出三大核心功能
 */
public class EnrollmentProcessor {

    /**
     * 去重：学生ID + 课程ID完全一致视为重复记录，直接移除
     * 使用LinkedHashSet保证去重的同时保留插入顺序
     *
     * @param records 原始选课记录列表
     * @return 去重后的选课记录列表
     */
    public static List<EnrollRecord> deduplicate(List<EnrollRecord> records) {
        if (records == null || records.isEmpty()) {
            return new ArrayList<>();
        }
        // LinkedHashSet去重，保留首次出现的记录，移除后续重复记录
        Set<EnrollRecord> uniqueSet = new LinkedHashSet<>(records);
        return new ArrayList<>(uniqueSet);
    }

    /**
     * 排序：先按学生ID升序，学生ID相同时按课程ID升序
     *
     * @param records 选课记录列表
     * @return 排序后的选课记录列表
     */
    public static List<EnrollRecord> sort(List<EnrollRecord> records) {
        if (records == null || records.isEmpty()) {
            return new ArrayList<>();
        }
        List<EnrollRecord> sortedList = new ArrayList<>(records);
        sortedList.sort((r1, r2) -> {
            int studentIdCompare = r1.getStudentId().compareTo(r2.getStudentId());
            if (studentIdCompare != 0) {
                return studentIdCompare;
            }
            return r1.getCourseId().compareTo(r2.getCourseId());
        });
        return sortedList;
    }

    /**
     * 输出：逐行打印格式化信息
     * 格式：学生ID：XXX，课程ID：XXX，课程名称：XXX
     *
     * @param records 选课记录列表
     */
    public static void printRecords(List<EnrollRecord> records) {
        if (records == null || records.isEmpty()) {
            System.out.println("无选课记录");
            return;
        }
        for (EnrollRecord record : records) {
            System.out.println(record.toString());
        }
    }

    /**
     * 主处理流程：先去重 → 再排序 → 返回处理结果并打印
     *
     * @param records 原始选课记录列表
     * @return 处理后的选课记录列表（去重+排序）
     */
    public static List<EnrollRecord> process(List<EnrollRecord> records) {
        // 第一步：去重
        List<EnrollRecord> deduplicated = deduplicate(records);
        // 第二步：排序
        List<EnrollRecord> sorted = sort(deduplicated);
        // 第三步：输出
        printRecords(sorted);
        return sorted;
    }

    /**
     * 主方法：演示完整功能
     */
    public static void main(String[] args) {
        // 构造测试数据（含重复记录）
        List<EnrollRecord> records = new ArrayList<>();
        records.add(new EnrollRecord("S000002", "C000003", "计算机网络"));
        records.add(new EnrollRecord("S000001", "C000001", "Java程序设计"));  // 重复
        records.add(new EnrollRecord("S000001", "C000002", "数据结构"));
        records.add(new EnrollRecord("S000001", "C000001", "Java程序设计(重)"));  // 重复：studentId+courseId相同，courseName不同
        records.add(new EnrollRecord("S000003", "C000001", "Java程序设计"));
        records.add(new EnrollRecord("S000002", "C000001", "操作系统"));

        System.out.println("========== 原始选课记录 ==========");
        printRecords(records);
        System.out.println("原始记录数：" + records.size());

        System.out.println("\n========== 处理后选课记录（去重+排序） ==========");
        List<EnrollRecord> result = process(records);
        System.out.println("处理后记录数：" + result.size());
    }
}