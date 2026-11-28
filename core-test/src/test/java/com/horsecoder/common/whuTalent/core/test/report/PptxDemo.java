package com.horsecoder.common.whuTalent.core.test.report;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.horsecoder.common.whuTalent.core.flow.Skill.code.FlowCodeSkillExceltableInPptPptx;
import com.horsecoder.common.whuTalent.core.flow.report.ChainRecorder;

import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

/**
 * pptx 编辑链路演示：盘点 → 改 JSON → 替换 → 生成新 PPT。
 * <p>
 * 运行参数：-Dskill.python=&lt;venv python&gt; -Dout.dir=&lt;产物目录&gt;
 */
public class PptxDemo {

    private static final String SAMPLES =
            "D:\\skills_research\\rsi-skill-spring-boot\\skill-data\\samples";

    public static void main(String[] args) throws Exception {
        String outDir = System.getProperty("out.dir", "skill-out");
        new File(outDir).mkdirs();

        String src = SAMPLES + "\\sample.pptx";
        String invJson = outDir + "\\pptx-inv.json";
        String editedJson = outDir + "\\pptx-inv-edited.json";
        String outPptx = outDir + "\\sample-edited.pptx";
        String verifyJson = outDir + "\\pptx-inv-verify.json";

        ChainRecorder rec = new ChainRecorder("pptx-reference-formatting", "pptx-demo-01");

        rec.step("n1", "pptx", src, () -> FlowCodeSkillExceltableInPptPptx.inventory(src, invJson));

        String newText = editTitle(invJson, editedJson);
        System.out.println("[demo] 标题改为: " + newText);

        rec.step("n2", "pptx", editedJson,
                () -> FlowCodeSkillExceltableInPptPptx.replace(src, editedJson, outPptx));

        rec.step("n3", "pptx", outPptx,
                () -> FlowCodeSkillExceltableInPptPptx.inventory(outPptx, verifyJson));

        System.out.println();
        System.out.println(rec.reportText());

        File produced = new File(outPptx);
        System.out.println("[demo] 输出 PPT: " + produced.getAbsolutePath()
                + "  存在=" + produced.isFile() + "  大小=" + produced.length() + " 字节");
        System.out.println("[demo] 回读校验 JSON: "
                + new String(Files.readAllBytes(new File(verifyJson).toPath()), StandardCharsets.UTF_8));
    }

    /** 把第一段文字改成新标题 */
    private static String editTitle(String inJson, String outJson) throws Exception {
        String text = new String(Files.readAllBytes(new File(inJson).toPath()), StandardCharsets.UTF_8);
        JSONObject root = JSON.parseObject(text);
        String newText = "Reference Formatting Demo";
        outer:
        for (String slideKey : root.keySet()) {
            JSONObject slide = root.getJSONObject(slideKey);
            for (String shapeKey : slide.keySet()) {
                JSONObject shape = slide.getJSONObject(shapeKey);
                if (shape.containsKey("paragraphs")) {
                    com.alibaba.fastjson.JSONArray paras = shape.getJSONArray("paragraphs");
                    if (paras != null && !paras.isEmpty()) {
                        paras.getJSONObject(0).put("text", newText);
                        break outer;
                    }
                }
            }
        }
        Writer w = new OutputStreamWriter(new FileOutputStream(outJson), StandardCharsets.UTF_8);
        try {
            w.write(root.toJSONString());
        } finally {
            w.close();
        }
        return newText;
    }
}
