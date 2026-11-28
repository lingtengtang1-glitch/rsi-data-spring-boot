package com.horsecoder.common.whuTalent.core.flow.orchestration;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.horsecoder.common.whuTalent.core.flow.Skill.code.FlowCodeSkillExceltableInPptPptx;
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

/**
 * 任务：pptx-reference-formatting —— 按模板修改 PPT 内容。
 * <p>
 * 编排：盘点结构 → 改 JSON → 替换生成新 PPT → 回读校验。
 */
@Component
public class PptxFormattingTask implements TaskOrchestration {

    private static final String NEW_TITLE = "Reference Formatting Demo";

    public String name() {
        return "pptx-reference-formatting";
    }

    public String title() {
        return "按模板修改 PPT（pptx）";
    }

    /** 画布展示用 */
    @Override
    public com.horsecoder.common.whuTalent.core.flow.task.TaskGraph graph() {
        return new com.horsecoder.common.whuTalent.core.flow.task.TaskGraph(name(), title())
                .node("n1-盘点PPT", "pptx", "盘点PPT")
                .node("n2-替换内容", "pptx", "替换内容")
                .node("n3-回读校验", "pptx", "回读校验")
                .edge("n1-盘点PPT", "n2-替换内容")
                .edge("n2-替换内容", "n3-回读校验");
    }

    public ChainReport run() throws Exception {
        File work = new File(new File(SkillPaths.root(), "reports"), name());
        work.mkdirs();

        String src = new File(SkillPaths.root(),
                "dataset/environment/pptx-reference-formatting/Awesome-Agent-Papers.pptx").getAbsolutePath();
        String invJson = new File(work, "inventory.json").getAbsolutePath();
        String editedJson = new File(work, "inventory-edited.json").getAbsolutePath();
        String outPptx = new File(work, "edited.pptx").getAbsolutePath();
        String verifyJson = new File(work, "inventory-verify.json").getAbsolutePath();

        ChainRecorder rec = new ChainRecorder(name(), name() + "-" + System.currentTimeMillis());

        rec.step("n1-盘点PPT", "pptx", src,
                () -> FlowCodeSkillExceltableInPptPptx.inventory(src, invJson));

        String changed = editTitle(invJson, editedJson);

        rec.step("n2-替换内容", "pptx", editedJson,
                () -> FlowCodeSkillExceltableInPptPptx.replace(src, editedJson, outPptx));

        rec.step("n3-回读校验", "pptx", outPptx,
                () -> FlowCodeSkillExceltableInPptPptx.inventory(outPptx, verifyJson));

        ChainReport report = rec.report();
        rec.writeReports(work);
        return report;
    }

    /** 把第一段文字改成新标题 */
    private static String editTitle(String inJson, String outJson) throws Exception {
        String text = new String(Files.readAllBytes(new File(inJson).toPath()), StandardCharsets.UTF_8);
        JSONObject root = JSON.parseObject(text);
        outer:
        for (String slideKey : root.keySet()) {
            JSONObject slide = root.getJSONObject(slideKey);
            for (String shapeKey : slide.keySet()) {
                JSONObject shape = slide.getJSONObject(shapeKey);
                if (shape.containsKey("paragraphs")) {
                    JSONArray paras = shape.getJSONArray("paragraphs");
                    if (paras != null && !paras.isEmpty()) {
                        paras.getJSONObject(0).put("text", NEW_TITLE);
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
        return NEW_TITLE;
    }
}
