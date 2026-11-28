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
 * 任务：court-form-filling —— 填写加州小额诉讼表格。
 * <p>
 * 编排：确认可填 → 导出字段 → 映射案件信息 → 生成填好的 PDF。
 */
@Component
public class CourtFormFillingTask implements TaskOrchestration {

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

    public String name() {
        return "court-form-filling";
    }

    public String title() {
        return "填写小额诉讼表格（PDF）";
    }

    /** 画布展示用 */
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

    public ChainReport run() throws Exception {
        File work = new File(new File(SkillPaths.root(), "reports"), name());
        work.mkdirs();

        String blank = new File(SkillPaths.root(),
                "dataset/environment/court-form-filling/sc100-blank.pdf").getAbsolutePath();
        String fieldsJson = new File(work, "fields.json").getAbsolutePath();
        String filledJson = new File(work, "fields-filled.json").getAbsolutePath();
        String outPdf = new File(work, "sc100-filled.pdf").getAbsolutePath();

        ChainRecorder rec = new ChainRecorder(name(), name() + "-" + System.currentTimeMillis());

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
