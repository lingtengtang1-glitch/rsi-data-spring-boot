package com.horsecoder.common.whuTalent.core.flow.orchestration;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.horsecoder.common.whuTalent.core.flow.Skill.code.FlowCodeSkillExceltableInPptPptx;
import com.horsecoder.common.whuTalent.core.flow.Skill.code.FlowCodeSkillExceltableInPptXlsx;
import com.horsecoder.common.whuTalent.core.flow.bridge.PythonBridge;
import com.horsecoder.common.whuTalent.core.flow.bridge.SkillPaths;
import com.horsecoder.common.whuTalent.core.flow.report.ChainRecorder;
import com.horsecoder.common.whuTalent.core.flow.report.ChainReport;
import com.horsecoder.common.whuTalent.core.flow.task.TaskGraph;
import com.horsecoder.common.whuTalent.core.flow.task.TaskOrchestration;
import org.springframework.stereotype.Component;

import java.io.File;

/**
 * 任务：exceltable-in-ppt —— 更新 PPT 里内嵌的 Excel 表格。
 * <p>
 * 编排：盘点 PPT → 提取内嵌 Excel → 重算表格 → 写回 PPT → 校验
 * <p>
 * 说明：数据集 pptx 技能没有"提取/回写内嵌对象"的脚本，用自建的
 * skill-data/tools/pptx_embed.py 补上。
 */
@Component
public class ExceltableInPptTask implements TaskOrchestration {

    public String name() {
        return "exceltable-in-ppt";
    }

    public String title() {
        return "更新 PPT 内嵌 Excel 表格";
    }

    @Override
    public TaskGraph graph() {
        return new TaskGraph(name(), title())
                .node("n1-盘点PPT", "pptx", "盘点 PPT")
                .node("n2-提取内嵌表格", "pptx-embed", "提取内嵌 Excel")
                .node("n3-重算表格", "xlsx", "重算表格")
                .node("n4-写回PPT", "pptx-embed", "写回 PPT")
                .node("n5-校验", "pptx", "回读校验")
                .edge("n1-盘点PPT", "n2-提取内嵌表格")
                .edge("n2-提取内嵌表格", "n3-重算表格")
                .edge("n3-重算表格", "n4-写回PPT")
                .edge("n4-写回PPT", "n5-校验");
    }

    public ChainReport run() throws Exception {
        File work = new File(new File(SkillPaths.root(), "reports"), name());
        work.mkdirs();

        String pptx = new File(SkillPaths.root(),
                "dataset/environment/exceltable-in-ppt/input.pptx").getAbsolutePath();
        String invJson = new File(work, "inventory.json").getAbsolutePath();
        String embedDir = new File(work, "embedded").getAbsolutePath();
        String recalcDir = new File(work, "recalc").getAbsolutePath();
        String outPptx = new File(work, "input-updated.pptx").getAbsolutePath();
        String verifyJson = new File(work, "inventory-verify.json").getAbsolutePath();

        ChainRecorder rec = new ChainRecorder(name(), "v1");

        rec.step("n1-盘点PPT", "pptx", pptx,
                () -> FlowCodeSkillExceltableInPptPptx.inventory(pptx, invJson));

        String xlsxPath = rec.step("n2-提取内嵌表格", "pptx-embed", pptx,
                () -> extractEmbedded(pptx, embedDir));

        final String xlsx = xlsxPath != null ? xlsxPath : "";
        String recalced = rec.step("n3-重算表格", "xlsx", xlsx,
                () -> FlowCodeSkillExceltableInPptXlsx.recalc(xlsx, recalcDir));

        final String target = recalced != null ? recalced : xlsx;
        rec.step("n4-写回PPT", "pptx-embed", target,
                () -> replaceEmbedded(pptx, target, outPptx));

        rec.step("n5-校验", "pptx", outPptx,
                () -> FlowCodeSkillExceltableInPptPptx.inventory(outPptx, verifyJson));

        ChainReport report = rec.report();
        rec.writeReports(work);
        return report;
    }

    /** 提取内嵌 xlsx，返回第一个文件路径 */
    private static String extractEmbedded(String pptx, String outDir) throws Exception {
        File tool = SkillPaths.tool("pptx_embed.py");
        if (!tool.isFile()) {
            throw new IllegalStateException("工具不存在: " + tool.getAbsolutePath());
        }
        String out = PythonBridge.runScript(tool, "extract", pptx, outDir);
        JSONObject json = JSON.parseObject(out);
        if (json == null || !json.getBooleanValue("ok")) {
            throw new IllegalStateException("提取失败: " + (json == null ? out : json.getString("error")));
        }
        JSONArray files = json.getJSONArray("files");
        if (files == null || files.isEmpty()) {
            throw new IllegalStateException("没有提取到内嵌 Excel");
        }
        return files.getString(0);
    }

    /** 把新 xlsx 写回 pptx */
    private static String replaceEmbedded(String pptx, String xlsx, String outPptx) throws Exception {
        File tool = SkillPaths.tool("pptx_embed.py");
        String out = PythonBridge.runScript(tool, "replace", pptx, xlsx, outPptx);
        JSONObject json = JSON.parseObject(out);
        if (json == null || !json.getBooleanValue("ok")) {
            throw new IllegalStateException("写回失败: " + (json == null ? out : json.getString("error")));
        }
        return outPptx;
    }
}
