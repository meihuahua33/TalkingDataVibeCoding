import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;

/**
 * 学生选课记录处理工具，提供去重、排序、输出功能。
 */
public class EnrollProcessor {

    /**
     * 对原始选课记录依次执行去重 → 排序，返回处理后的列表。
     *
     * @param rawList 原始选课记录列表
     * @return 去重并排序后的记录列表
     */
    public List<EnrollRecord> process(List<EnrollRecord> rawList) {
        // 步骤1：去重 —— 使用 HashSet 记录已出现的组合，O(n) 时间复杂度
        List<EnrollRecord> deduplicated = deduplicate(rawList);

        // 步骤2：排序 —— 先按 studentId 升序，再按 courseId 升序
        deduplicated.sort(Comparator.comparing(EnrollRecord::getStudentId)
                .thenComparing(EnrollRecord::getCourseId));

        return deduplicated;
    }

    /**
     * 去重：以 studentId + courseId 组合为唯一键，保留首次出现的记录。
     * 使用 HashSet 保证 O(n) 时间复杂度。
     */
    private List<EnrollRecord> deduplicate(List<EnrollRecord> rawList) {
        List<EnrollRecord> result = new ArrayList<>();
        // 组合键用于快速判重，与 courseName 无关
        HashSet<String> seen = new HashSet<>();
        for (EnrollRecord record : rawList) {
            String key = record.getStudentId() + "|" + record.getCourseId();
            if (seen.add(key)) { // add 返回 true 表示首次出现
                result.add(record);
            }
        }
        return result;
    }

    /**
     * 逐行打印选课记录列表。空列表时打印提示信息。
     */
    public void print(List<EnrollRecord> list) {
        if (list.isEmpty()) {
            System.out.println("无选课记录");
            return;
        }
        for (EnrollRecord record : list) {
            System.out.println(record);
        }
    }
}
