package com.horsecoder.common.whuTalent.core.test.report;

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

/**
 * court-form-filling 完整链路演示：提取字段 → 填值 → 生成新 PDF。
 * <p>
 * 演示里只填第一个文本字段，用来证明「技能真的能改 PDF」；
 * 真实使用时由你把案件描述映射成各字段的值。
 * <p>
 * 运行参数：-Dskill.python=&lt;venv python&gt; -Dout.dir=&lt;产物目录&gt;
 */
public class CourtFormDemo {

    private static final String SAMPLES =
            "D:\\skills_research\\rsi-skill-spring-boot\\skill-data\\samples";

    public static void main(String[] args) throws Exception {
        String outDir = System.getProperty("out.dir", "skill-out");
        new File(outDir).mkdirs();

        String blank = SAMPLES + "\\sc100-blank.pdf";
        String fieldsJson = outDir + "\\sc100-fields.json";
        String filledFieldsJson = outDir + "\\sc100-fields-filled.json";
        String filledPdf = outDir + "\\sc100-filled.pdf";

        ChainRecorder rec = new ChainRecorder("court-form-filling", "court-demo-01");

        // ① 判断能否填写
        rec.step("n1", "pdf", blank,
                () -> FlowCodeSkillCourtFormFillingPdf.checkFillable(blank));

        // ② 导出字段
        rec.step("n2", "pdf", blank,
                () -> FlowCodeSkillCourtFormFillingPdf.extractFields(blank, fieldsJson));

        // ③ 填值（演示：把第一个文本字段填上）
        String fieldId = fillFirstField(fieldsJson, filledFieldsJson);
        System.out.println("[demo] 填入字段: " + fieldId);

        // ④ 生成新 PDF
        rec.step("n3", "pdf", filledFieldsJson,
                () -> FlowCodeSkillCourtFormFillingPdf.fillForm(blank, filledFieldsJson, filledPdf));

        System.out.println();
        System.out.println(rec.reportText());

        File produced = new File(filledPdf);
        System.out.println("[demo] 输出 PDF: " + produced.getAbsolutePath()
                + "  存在=" + produced.isFile()
                + "  大小=" + (produced.isFile() ? produced.length() + " 字节" : "-"));
        rec.writeReports(new File(outDir + "\\reports"));
    }

    /** 读字段 JSON，给第一个 text 字段填一个值，写出新 JSON */
    private static String fillFirstField(String inJson, String outJson) throws Exception {
        String text = new String(Files.readAllBytes(new File(inJson).toPath()), StandardCharsets.UTF_8);
        JSONArray arr = JSON.parseArray(text);
        String chosen = null;
        for (int i = 0; i < arr.size(); i++) {
            JSONObject f = arr.getJSONObject(i);
            if ("text".equals(f.getString("type"))) {
                f.put("value", "Santa Clara");
                chosen = f.getString("field_id");
                break;
            }
        }
        if (chosen == null && !arr.isEmpty()) {
            JSONObject f = arr.getJSONObject(0);
            f.put("value", "Santa Clara");
            chosen = f.getString("field_id");
        }
        Writer w = new OutputStreamWriter(new FileOutputStream(outJson), StandardCharsets.UTF_8);
        try {
            w.write(arr.toJSONString());
        } finally {
            w.close();
        }
        return chosen;
    }
}
