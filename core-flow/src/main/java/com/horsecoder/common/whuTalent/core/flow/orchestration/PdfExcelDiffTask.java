package com.horsecoder.common.whuTalent.core.flow.orchestration;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.horsecoder.common.whuTalent.core.flow.Skill.code.FlowCodeSkillPdfExcelDiffPdf;
import com.horsecoder.common.whuTalent.core.flow.Skill.code.FlowCodeSkillPdfExcelDiffXlsx;
import com.horsecoder.common.whuTalent.core.flow.bridge.PythonBridge;
import com.horsecoder.common.whuTalent.core.flow.bridge.SkillPaths;
import com.horsecoder.common.whuTalent.core.flow.report.ChainRecorder;
import com.horsecoder.common.whuTalent.core.flow.report.ChainReport;
import com.horsecoder.common.whuTalent.core.flow.task.TaskGraph;
import com.horsecoder.common.whuTalent.core.flow.task.TaskOrchestration;
import org.springframework.stereotype.Component;

import java.io.File;

/**
 * 任务：pdf-excel-diff —— 比对旧 PDF 员工表与当前 Excel 库。
 * <p>
 * 编排：提取 PDF 表格 → 重算 Excel → 比对差异 → 汇总
 * <p>
 * 说明：数据集 environment 里没有该任务的输入文件，这里用
 * skill-data/samples/pdf-excel-diff 下的合成样例（4 行员工数据，含删除/新增/修改各一处）。
 */
@Component
public class PdfExcelDiffTask implements TaskOrchestration {

    public String name() {
        return "pdf-excel-diff";
    }

    public String title() {
        return "PDF 与 Excel 差异比对";
    }

    @Override
    public TaskGraph graph() {
        return new TaskGraph(name(), title())
                .node("n1-提取PDF表格", "pdf", "提取 PDF 表格")
                .node("n2-重算Excel", "xlsx", "重算 Excel")
                .node("n3-比对差异", "table-diff", "比对差异")
                .node("n4-汇总", "mapping", "汇总结果")
                .edge("n1-提取PDF表格", "n2-重算Excel")
                .edge("n2-重算Excel", "n3-比对差异")
                .edge("n3-比对差异", "n4-汇总");
    }

    public ChainReport run() throws Exception {
        File work = new File(new File(SkillPaths.root(), "reports"), name());
        work.mkdirs();

        String pdf = new File(SkillPaths.root(), "samples/pdf-excel-diff/old_records.pdf").getAbsolutePath();
        String xlsx = new File(SkillPaths.root(), "samples/pdf-excel-diff/current.xlsx").getAbsolutePath();
        String tablesJson = new File(work, "tables.json").getAbsolutePath();
        String recalcDir = new File(work, "recalc").getAbsolutePath();
        String diffJson = new File(work, "diff.json").getAbsolutePath();

        ChainRecorder rec = new ChainRecorder(name(), "v1");

        rec.step("n1-提取PDF表格", "pdf", pdf,
                () -> FlowCodeSkillPdfExcelDiffPdf.extractTables(pdf, tablesJson));

        String recalced = rec.step("n2-重算Excel", "xlsx", xlsx,
                () -> FlowCodeSkillPdfExcelDiffXlsx.recalc(xlsx, recalcDir));

        String target = recalced != null ? recalced : xlsx;
        rec.step("n3-比对差异", "table-diff", tablesJson,
                () -> runDiff(tablesJson, target, diffJson));

        rec.stepOk("n4-汇总", "mapping", diffJson, readSummary(diffJson));

        ChainReport report = rec.report();
        rec.writeReports(work);
        return report;
    }

    /** 调自建工具 table_diff.py */
    private static String runDiff(String tablesJson, String xlsx, String outJson) throws Exception {
        File tool = SkillPaths.tool("table_diff.py");
        if (!tool.isFile()) {
            throw new IllegalStateException("比对工具不存在: " + tool.getAbsolutePath());
        }
        String out = PythonBridge.runScript(tool, tablesJson, xlsx, outJson);
        JSONObject json = JSON.parseObject(out);
        if (json == null || !json.getBooleanValue("ok")) {
            throw new IllegalStateException("比对失败: " + (json == null ? out : json.getString("error")));
        }
        return outJson;
    }

    private static String readSummary(String diffJson) {
        try {
            String text = new String(java.nio.file.Files.readAllBytes(new File(diffJson).toPath()),
                    java.nio.charset.StandardCharsets.UTF_8);
            JSONObject json = JSON.parseObject(text);
            return json == null ? "无结果" : json.getString("summary");
        } catch (Exception e) {
            return "读取结果失败: " + e.getMessage();
        }
    }
}
