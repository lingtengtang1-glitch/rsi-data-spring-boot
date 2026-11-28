package com.horsecoder.common.whuTalent.core.flow.orchestration;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.horsecoder.common.whuTalent.core.flow.Skill.code.FlowCodeSkillCourtFormFillingPdf;
import com.horsecoder.common.whuTalent.core.flow.bridge.SkillPaths;
import com.horsecoder.common.whuTalent.core.flow.report.ChainRecorder;
import com.horsecoder.common.whuTalent.core.flow.report.ChainReport;
import com.horsecoder.common.whuTalent.core.flow.task.TaskOrchestration;
import org.springframework.stereotype.Component;

import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 任务：court-form-filling 的编排迭代演示（v1 → v2 → v3）。
 * <p>
 * 一次运行会依次执行三个版本的编排，报告分别写到
 * {@code skill-data/reports/court-form-filling-iteration/v1|v2|v3.report.txt|json}。
 * <p>
 * 三个版本对应的典型错误：
 * <ul>
 *   <li><b>v1</b>：输入用了相对路径（Python 子进程工作目录不同 → 文件找不到）</li>
 *   <li><b>v2</b>：路径修好了，但步骤顺序错（先填表、后导出字段 → 字段文件还不存在）</li>
 *   <li><b>v3</b>：路径 + 顺序都正确，另外补了「案件信息 → 字段」的映射 → 通过</li>
 * </ul>
 */
@Component
public class CourtFormFillingIteration implements TaskOrchestration {

    /** 从案件描述里提炼的字段值（field_id 结尾前缀 → 值） */
    private static final Map<String, String> CASE_VALUES = new LinkedHashMap<String, String>();

    static {
        CASE_VALUES.put("CourtInfo", "Santa Clara");
        CASE_VALUES.put("CaseName", "Joyce He v. Zhi Chen");
        CASE_VALUES.put("PlaintiffName1", "Joyce He");
        CASE_VALUES.put("PlaintiffAddress1", "655 S Fair Oaks Ave");
        CASE_VALUES.put("PlaintiffAddress2", "Sunnyvale, CA 94086");
        CASE_VALUES.put("PlaintiffPhone1", "412-588-6066");
        CASE_VALUES.put("PlaintiffEmail1", "he1998@gmail.com");
        CASE_VALUES.put("DefendantName1", "Zhi Chen");
        CASE_VALUES.put("DefendantAddress1", "299 W Washington Ave");
        CASE_VALUES.put("DefendantAddress2", "Sunnyvale, CA 94086");
        CASE_VALUES.put("DefendantPhone1", "512-565-8878");
        CASE_VALUES.put("PlaintiffClaimAmount1", "1500");
    }

    @Override
    public String name() {
        return "court-form-filling-iteration";
    }

    @Override
    public String title() {
        return "填表编排迭代演示（v1→v3）";
    }

    /** 画布展示用：v3 的最终链路 */
    @Override
    public com.horsecoder.common.whuTalent.core.flow.task.TaskGraph graph() {
        return new com.horsecoder.common.whuTalent.core.flow.task.TaskGraph(name(), title())
                .node("n1-检查可填", "pdf", "检查可填")
                .node("n2-导出字段", "pdf", "导出字段")
                .node("n3-映射案件信息", "mapping", "映射案件信息")
                .node("n4-生成PDF", "pdf", "生成PDF")
                .edge("n1-检查可填", "n2-导出字段")
                .edge("n2-导出字段", "n3-映射案件信息")
                .edge("n3-映射案件信息", "n4-生成PDF");
    }

    @Override
    public ChainReport run() throws Exception {
        File work = new File(new File(SkillPaths.root(), "reports"), name());
        work.mkdirs();

        ChainReport v1 = runV1(work);
        ChainReport v2 = runV2(work);
        ChainReport v3 = runV3(work);

        System.out.println("========== 迭代结果 ==========");
        System.out.println("v1: " + v1.getVerdict() + " / findings=" + v1.getFindings().size());
        System.out.println("v2: " + v2.getVerdict() + " / findings=" + v2.getFindings().size());
        System.out.println("v3: " + v3.getVerdict() + " / findings=" + v3.getFindings().size());
        System.out.println("报告目录: " + work.getAbsolutePath());

        // 返回最后一版（v3）作为本次运行的结果
        return v3;
    }

    // ==================== v1：相对路径（错误） ====================

    private ChainReport runV1(File work) throws Exception {
        // 先清掉本版本上一次的产物，保证每次运行状态一致（可复现）
        clean(work, "v1-fields.json", "v1-filled.pdf");

        ChainRecorder rec = new ChainRecorder(name(), "v1");

        // ❌ 错误 1：用相对路径。Python 子进程的工作目录是技能 scripts 目录，找不到这个文件
        String blank = "skill-data/samples/sc100-blank.pdf";
        String fieldsJson = new File(work, "v1-fields.json").getAbsolutePath();

        rec.step("n1-检查可填", "pdf", blank,
                () -> FlowCodeSkillCourtFormFillingPdf.checkFillable(blank));

        rec.step("n2-导出字段", "pdf", blank,
                () -> FlowCodeSkillCourtFormFillingPdf.extractFields(blank, fieldsJson));

        ChainReport report = rec.report();
        rec.writeReports(work);
        return report;
    }

    // ==================== v2：路径修好，但顺序错 ====================

    private ChainReport runV2(File work) throws Exception {
        clean(work, "v2-fields.json", "v2-filled.pdf");

        ChainRecorder rec = new ChainRecorder(name(), "v2");

        // ✅ 路径改成绝对路径
        String blank = new File(SkillPaths.root(), "samples/sc100-blank.pdf").getAbsolutePath();
        String fieldsJson = new File(work, "v2-fields.json").getAbsolutePath();
        String outPdf = new File(work, "v2-filled.pdf").getAbsolutePath();

        // ❌ 错误 2：先填表、后导出字段。填表时 v2-fields.json 还不存在
        rec.step("n1-填表", "pdf", fieldsJson,
                () -> FlowCodeSkillCourtFormFillingPdf.fillForm(blank, fieldsJson, outPdf));

        rec.step("n2-导出字段", "pdf", blank,
                () -> FlowCodeSkillCourtFormFillingPdf.extractFields(blank, fieldsJson));

        ChainReport report = rec.report();
        rec.writeReports(work);
        return report;
    }

    // ==================== v3：顺序正确（通过） ====================

    private ChainReport runV3(File work) throws Exception {
        clean(work, "v3-fields.json", "v3-fields-filled.json", "v3-filled.pdf");

        ChainRecorder rec = new ChainRecorder(name(), "v3");

        String blank = new File(SkillPaths.root(), "samples/sc100-blank.pdf").getAbsolutePath();
        String fieldsJson = new File(work, "v3-fields.json").getAbsolutePath();
        String filledJson = new File(work, "v3-fields-filled.json").getAbsolutePath();
        String outPdf = new File(work, "v3-filled.pdf").getAbsolutePath();

        rec.step("n1-检查可填", "pdf", blank,
                () -> FlowCodeSkillCourtFormFillingPdf.checkFillable(blank));

        rec.step("n2-导出字段", "pdf", blank,
                () -> FlowCodeSkillCourtFormFillingPdf.extractFields(blank, fieldsJson));

        int filled = applyCaseValues(fieldsJson, filledJson);
        rec.stepOk("n3-映射案件信息", "mapping", fieldsJson, "已填 " + filled + " 个字段");

        rec.step("n4-生成PDF", "pdf", filledJson,
                () -> FlowCodeSkillCourtFormFillingPdf.fillForm(blank, filledJson, outPdf));

        ChainReport report = rec.report();
        rec.writeReports(work);
        return report;
    }

    /** 删除指定产物，保证每次运行从干净状态开始 */
    private static void clean(File work, String... names) {
        for (String n : names) {
            File f = new File(work, n);
            if (f.isFile()) {
                f.delete();
            }
        }
    }

    /** 按 field_id 结尾前缀匹配，把案件信息写进字段 JSON */
    private static int applyCaseValues(String inJson, String outJson) throws Exception {
        String text = new String(Files.readAllBytes(new File(inJson).toPath()), StandardCharsets.UTF_8);
        JSONArray arr = JSON.parseArray(text);
        int count = 0;
        for (int i = 0; i < arr.size(); i++) {
            JSONObject f = arr.getJSONObject(i);
            String id = f.getString("field_id");
            if (id == null) {
                continue;
            }
            String tail = id.contains(".") ? id.substring(id.lastIndexOf('.') + 1) : id;
            for (Map.Entry<String, String> e : CASE_VALUES.entrySet()) {
                if (tail.startsWith(e.getKey())) {
                    f.put("value", e.getValue());
                    count++;
                    break;
                }
            }
        }
        Writer w = new OutputStreamWriter(new FileOutputStream(outJson), StandardCharsets.UTF_8);
        try {
            w.write(arr.toJSONString());
        } finally {
            w.close();
        }
        return count;
    }
}
