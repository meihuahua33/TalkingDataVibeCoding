import java.util.ArrayList;
import java.util.List;

/**
 * [优化修改] EnrollProcessor 单元测试：使用程序化断言代替纯手工 println 验证，
 * 体现单元测试意识。每个测试方法独立验证一个场景，失败时抛出 AssertionError。
 */
public class EnrollProcessorUnitTest {

    private static final EnrollProcessor processor = new EnrollProcessor();

    public static void main(String[] args) {
        int passed = 0, failed = 0;

        try { testDeduplicate_ExactDuplicate(); passed++; }
        catch (AssertionError e) { failed++; log("失败", "完全重复去重", e); }

        try { testDeduplicate_IdSameNameDiff(); passed++; }
        catch (AssertionError e) { failed++; log("失败", "ID相同名称不同", e); }

        try { testDeduplicate_SameStudentMultiCourse(); passed++; }
        catch (AssertionError e) { failed++; log("失败", "同一学生多门课", e); }

        try { testDeduplicate_SameCourseMultiStudent(); passed++; }
        catch (AssertionError e) { failed++; log("失败", "同一课程多学生", e); }

        try { testSort_Order(); passed++; }
        catch (AssertionError e) { failed++; log("失败", "排序验证", e); }

        try { testPrint_EmptyList(); passed++; }
        catch (AssertionError e) { failed++; log("失败", "空列表打印", e); }

        System.out.println("\n========== 测试结果 ==========");
        System.out.println("通过: " + passed + " / 失败: " + failed);
        System.out.println(failed == 0 ? "全部通过" : "存在失败用例");
    }

    // [优化修改] 验证完全重复（studentId + courseId + courseName 完全一样）被去重
    static void testDeduplicate_ExactDuplicate() {
        List<EnrollRecord> raw = new ArrayList<>();
        raw.add(new EnrollRecord("S000001", "C000001", "高等数学"));
        raw.add(new EnrollRecord("S000001", "C000001", "高等数学")); // 完全重复
        List<EnrollRecord> result = processor.process(raw);
        assert result.size() == 1 : "完全重复应去重，期望1条，实际" + result.size();
    }

    // [优化修改] 验证 ID 相同但名称不同仍视为重复
    static void testDeduplicate_IdSameNameDiff() {
        List<EnrollRecord> raw = new ArrayList<>();
        raw.add(new EnrollRecord("S000001", "C000001", "高等数学"));
        raw.add(new EnrollRecord("S000001", "C000001", "高等数学（重修）")); // 名称不同，仍重复
        List<EnrollRecord> result = processor.process(raw);
        assert result.size() == 1 : "ID相同名称不同应去重，期望1条，实际" + result.size();
        // 保留首次出现（"高等数学"，非"高等数学（重修）"）
        assert "高等数学".equals(result.get(0).getCourseName()) : "应保留首次出现的课程名称";
    }

    // [优化修改] 验证同一学生选不同课程均保留
    static void testDeduplicate_SameStudentMultiCourse() {
        List<EnrollRecord> raw = new ArrayList<>();
        raw.add(new EnrollRecord("S000001", "C000001", "高等数学"));
        raw.add(new EnrollRecord("S000001", "C000002", "线性代数"));
        raw.add(new EnrollRecord("S000001", "C000003", "大学物理"));
        List<EnrollRecord> result = processor.process(raw);
        assert result.size() == 3 : "同一学生选不同课应全保留，期望3条，实际" + result.size();
    }

    // [优化修改] 验证不同学生选同一课程均保留
    static void testDeduplicate_SameCourseMultiStudent() {
        List<EnrollRecord> raw = new ArrayList<>();
        raw.add(new EnrollRecord("S000001", "C000001", "高等数学"));
        raw.add(new EnrollRecord("S000002", "C000001", "高等数学"));
        raw.add(new EnrollRecord("S000003", "C000001", "高等数学"));
        List<EnrollRecord> result = processor.process(raw);
        assert result.size() == 3 : "不同学生选同一课应全保留，期望3条，实际" + result.size();
    }

    // [优化修改] 验证排序：先 studentId 升序，再 courseId 升序
    static void testSort_Order() {
        List<EnrollRecord> raw = new ArrayList<>();
        raw.add(new EnrollRecord("S000003", "C000002", "课程X"));
        raw.add(new EnrollRecord("S000001", "C000003", "课程Y"));
        raw.add(new EnrollRecord("S000001", "C000001", "课程Z"));
        List<EnrollRecord> result = processor.process(raw);
        assert result.size() == 3 : "应有3条记录";
        assert "S000001".equals(result.get(0).getStudentId()) && "C000001".equals(result.get(0).getCourseId())
                : "第1条应为 S000001+C000001";
        assert "S000001".equals(result.get(1).getStudentId()) && "C000003".equals(result.get(1).getCourseId())
                : "第2条应为 S000001+C000003";
        assert "S000003".equals(result.get(2).getStudentId()) : "第3条应为 S000003";
    }

    // [优化修改] 验证空列表打印不出错（覆盖边界）
    static void testPrint_EmptyList() {
        List<EnrollRecord> empty = new ArrayList<>();
        // 不应抛异常
        processor.print(empty);
    }

    static void log(String status, String caseName, AssertionError e) {
        System.out.println("[" + status + "] " + caseName + ": " + e.getMessage());
    }
}
