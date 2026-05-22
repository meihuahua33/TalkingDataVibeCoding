// [优化修改] 添加 public 修饰符：实体类应对外暴露，包级私有不符合 Java Bean 规范，限制跨包复用
public class EnrollRecord {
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
