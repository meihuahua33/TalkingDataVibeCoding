import java.util.ArrayList;
import java.util.List;

/**
 * EnrollProcessor 测试类，构造覆盖多种场景的测试数据并验证处理结果。
 */
public class EnrollProcessorTest {

    public static void main(String[] args) {
        // [优化修改] 修正注释：S000001+C000001 出现3次(保留1条+应去重2条)，预期结果9条
// 构造原始记录列表（共 11 条，其中 S000001+C000001 重复2次将被移除，覆盖全部场景）
        List<EnrollRecord> rawList = new ArrayList<>();

        // 【场景1 - 正常记录】无重复，应全部保留
        rawList.add(new EnrollRecord("S000001", "C000001", "高等数学"));     // 保留 #1
        rawList.add(new EnrollRecord("S000002", "C000002", "线性代数"));     // 保留 #2
        rawList.add(new EnrollRecord("S000003", "C000003", "大学物理"));     // 保留 #3

        // 【场景2 - 完全重复】studentId + courseId + courseName 完全一样，应去重
        rawList.add(new EnrollRecord("S000001", "C000001", "高等数学"));     // 重复 #1 → 去除

        // 【场景3 - ID重复但名称不同】studentId + courseId 与 #1 相同，courseName 不同，应去重
        rawList.add(new EnrollRecord("S000001", "C000001", "高等数学（重修）")); // 重复 #1 → 去除

        // 【场景4 - 同一学生选多门课】同一 studentId，不同 courseId，应全部保留
        rawList.add(new EnrollRecord("S000001", "C000004", "概率论"));       // 保留 #4
        rawList.add(new EnrollRecord("S000001", "C000005", "数理统计"));      // 保留 #5

        // 【场景5 - 同一课程被多学生选】不同 studentId，同一 courseId，应全部保留
        rawList.add(new EnrollRecord("S000004", "C000001", "高等数学"));     // 保留 #6
        rawList.add(new EnrollRecord("S000005", "C000001", "高等数学"));     // 保留 #7

        // 【边界补充】另一组正常记录，验证排序效果
        rawList.add(new EnrollRecord("S000002", "C000001", "高等数学"));     // 保留 #8 — 与 #6/#7 同学号不同学号
        rawList.add(new EnrollRecord("S000003", "C000002", "线性代数"));     // 保留 #9

        // 预期：去重后 9 条，排序后按 studentId 再按 courseId

        System.out.println("========== 学生选课处理工具测试 ==========");
        System.out.println("原始记录数：" + rawList.size() + " 条（S000001+C000001 出现3次，将去重移除2条）");
        System.out.println("---------------------------------------------");

        EnrollProcessor processor = new EnrollProcessor();
        List<EnrollRecord> result = processor.process(rawList);

        System.out.println("处理后记录数：" + result.size() + " 条");
        System.out.println("---------------------------------------------");
        processor.print(result);
    }
}
