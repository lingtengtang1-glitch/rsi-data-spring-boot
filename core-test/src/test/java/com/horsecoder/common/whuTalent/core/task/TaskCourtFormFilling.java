package com.horsecoder.common.whuTalent.core.task;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.horsecoder.common.whuTalent.core.flow.Skill.code.FlowCodeSkillCourtFormFillingPdf;
import com.horsecoder.common.whuTalent.core.flow.report.ChainRecorder;

import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 任务：court-form-filling —— 完整的人工编排示例。
 * <p>
 * 对照两次运行：
 * <ul>
 *   <li>{@code run-ok}：正确编排，应该 verdict=passed</li>
 *   <li>{@code run-broken}：故意写错输入路径，用来看报告如何定位问题</li>
 * </ul>
 * <p>
 * 运行参数：-Dskill.python=&lt;venv python&gt; -Dout.dir=&lt;产物目录&gt;
 */
public class TaskCourtFormFilling {

    private static final String SAMPLES =
            "D:\\skills_research\\rsi-skill-spring-boot\\skill-data\\samples";

    /** 从案件描述里提炼出的字段值（field_id 结尾 → 值） */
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

    public static void main(String[] args) throws Exception {
        String outDir = System.getProperty("out.dir", "skill-out");
        new File(outDir).mkdirs();

        runOk(outDir);
        runBroken(outDir);
    }

    // ==================== 正确编排 ====================

    private static void runOk(String outDir) throws Exception {
        String blank = SAMPLES + "\\sc100-blank.pdf";
        String fieldsJson = outDir + "\\task-cff-fields.json";
        String filledJson = outDir + "\\task-cff-fields-filled.json";
        String outPdf = outDir + "\\task-cff-filled.pdf";

        ChainRecorder rec = new ChainRecorder("court-form-filling", "run-ok");

        // 步骤 1：确认 PDF 可填写
        rec.step("n1", "pdf", blank,
                () -> FlowCodeSkillCourtFormFillingPdf.checkFillable(blank));

        // 步骤 2：导出字段
        rec.step("n2", "pdf", blank,
                () -> FlowCodeSkillCourtFormFillingPdf.extractFields(blank, fieldsJson));

        // 步骤 3：把案件信息映射到字段（这是"判断"，技能不负责）
        int filled = applyCaseValues(fieldsJson, filledJson);
        rec.stepOk("n3", "mapping", fieldsJson, "已填 " + filled + " 个字段");

        // 步骤 4：生成填好的 PDF
        rec.step("n4", "pdf", filledJson,
                () -> FlowCodeSkillCourtFormFillingPdf.fillForm(blank, filledJson, outPdf));

        printAndSave(rec, outDir, "run-ok");
    }

    // ==================== 故意出错的编排 ====================

    private static void runBroken(String outDir) throws Exception {
        String missing = SAMPLES + "\\no-such-form.pdf";
        String fieldsJson = outDir + "\\task-cff-broken-fields.json";
        String outPdf = outDir + "\\task-cff-broken-filled.pdf";

        ChainRecorder rec = new ChainRecorder("court-form-filling", "run-broken");

        // 步骤 1：路径写错（文件不存在）
        rec.step("n1", "pdf", missing,
                () -> FlowCodeSkillCourtFormFillingPdf.extractFields(missing, fieldsJson));

        // 步骤 2：拿上一步的结果继续填 —— 上游失败，这里必然也失败
        rec.step("n2", "pdf", fieldsJson,
                () -> FlowCodeSkillCourtFormFillingPdf.fillForm(missing, fieldsJson, outPdf));

        // 步骤 3：另一个独立问题——参数传空（与前面两步无关，断开串联）
        rec.newBranch();
        rec.step("n3", "pdf", "",
                () -> FlowCodeSkillCourtFormFillingPdf.checkFillable(""));

        printAndSave(rec, outDir, "run-broken");
    }

    // ==================== 工具 ====================

    private static void printAndSave(ChainRecorder rec, String outDir, String name) throws Exception {
        System.out.println("################  " + name + "  ################");
        System.out.println(rec.reportText());
        rec.writeReports(new File(outDir + "\\reports"));
        System.out.println();
    }

    /** 按 field_id 结尾匹配，把案件信息写进字段 JSON */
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
