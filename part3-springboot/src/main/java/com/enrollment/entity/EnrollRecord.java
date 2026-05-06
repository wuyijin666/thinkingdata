package com.enrollment.entity;

/**
 * 选课记录实体类
 * 用于存储学生选课信息，包含学生ID、课程ID、课程名称、课程类型
 */
public class EnrollRecord {

    /**
     * 学生ID，格式：S+6位数字
     */
    private String studentId;

    /**
     * 课程ID，格式：C+6位数字
     */
    private String courseId;

    /**
     * 课程名称
     */
    private String courseName;

    /**
     * 课程类型：公共课、专业课、选修课
     */
    private String courseType;

    /**
     * 全参构造器
     */
    public EnrollRecord(String studentId, String courseId, String courseName, String courseType) {
        this.studentId = studentId;
        this.courseId = courseId;
        this.courseName = courseName;
        this.courseType = courseType;
    }

    /**
     * 无参构造器
     */
    public EnrollRecord() {
    }

    // getter 和 setter 方法
    public String getStudentId() {
        return studentId;
    }

    public void setStudentId(String studentId) {
        this.studentId = studentId;
    }

    public String getCourseId() {
        return courseId;
    }

    public void setCourseId(String courseId) {
        this.courseId = courseId;
    }

    public String getCourseName() {
        return courseName;
    }

    public void setCourseName(String courseName) {
        this.courseName = courseName;
    }

    public String getCourseType() {
        return courseType;
    }

    public void setCourseType(String courseType) {
        this.courseType = courseType;
    }

    /**
     * 重写equals方法，去重规则：学生ID + 课程ID完全一致视为重复记录
     */
    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (obj == null || getClass() != obj.getClass()) return false;
        EnrollRecord other = (EnrollRecord) obj;
        return studentId.equals(other.studentId) && courseId.equals(other.courseId);
    }

    /**
     * 重写hashCode方法，与equals保持一致
     */
    @Override
    public int hashCode() {
        return studentId.hashCode() * 31 + courseId.hashCode();
    }

    /**
     * 重写toString方法，满足输出格式要求
     */
    @Override
    public String toString() {
        return String.format("学生ID：%s，课程ID：%s，课程名称：%s，课程类型：%s",
                studentId, courseId, courseName, courseType);
    }
}