package com.horsecoder.common.whuTalent.core.flow.Skills.code;

import cc.eamon.open.flow.core.FlowEngine;
import cc.eamon.open.flow.core.stereotype.Flow;
import cc.eamon.open.flow.spring.FlowComponent;
import com.horsecoder.common.whuTalent.core.flow.bridge.PythonBridge;
import com.horsecoder.common.whuTalent.core.flow.bridge.PythonSkillException;
import com.horsecoder.common.whuTalent.core.flow.bridge.SkillPaths;

import java.io.File;


/**
 * 技能：pdf-excel-diff / pdf
 * <p>
 * 来源：skill-data/dataset/skills/pdf-excel-diff/pdf/SKILL.md
 * 调用脚本：scripts/check_fillable_fields.py
 * <p>
 * Author: skillsbench-import
 */
@FlowComponent
public class FlowCodeSkillPdfExcelDiffPdf {

    private static final String TASK = "pdf-excel-diff";
    private static final String SKILL = "pdf";
    private static final String SCRIPT = "check_fillable_fields.py";

    /** 手动编排用：判断 PDF 是否有可填写表单字段 */
    public static String checkFillable(String pdfPath) throws PythonSkillException {
        if (pdfPath == null || pdfPath.trim().isEmpty()) {
            throw new IllegalArgumentException("pdf 技能需要入参 input（PDF 文件路径）");
        }
        File script = SkillPaths.script(TASK, SKILL, SCRIPT);
        if (!script.isFile()) {
            throw new IllegalStateException("技能脚本不存在: " + script.getAbsolutePath());
        }
        return PythonBridge.runScript(script, pdfPath);
    }

    /**
     * 提取 PDF 中的表格（用 skill-data/tools/pdf_tables.py，数据集自带的脚本没有这个能力）。
     *
     * @return 生成的 JSON 路径
     */
    public static String extractTables(String pdfPath, String outJsonPath) throws PythonSkillException {
        if (pdfPath == null || pdfPath.trim().isEmpty()) {
            throw new IllegalArgumentException("pdf 技能需要入参 input（PDF 文件路径）");
        }
        if (outJsonPath == null || outJsonPath.trim().isEmpty()) {
            throw new IllegalArgumentException("pdf 技能需要入参 output（表格 JSON 输出路径）");
        }
        File tool = SkillPaths.tool("pdf_tables.py");
        if (!tool.isFile()) {
            throw new IllegalStateException("表格提取工具不存在: " + tool.getAbsolutePath());
        }
        File out = new File(outJsonPath);
        if (out.getParentFile() != null) {
            out.getParentFile().mkdirs();
        }
        String r = PythonBridge.runScript(tool, pdfPath, outJsonPath);
        com.alibaba.fastjson.JSONObject json = com.alibaba.fastjson.JSON.parseObject(r);
        if (json == null || !json.getBooleanValue("ok")) {
            throw new PythonSkillException("表格提取失败: "
                    + (json == null ? r : json.getString("error")), (String) null);
        }
        return outJsonPath;
    }

    /**
     * pdf
     * FLOW_CODE_SKILL_PDF_EXCEL_DIFF_PDF
     *
     * @param input PDF 文件路径
     * @result result 判断结果文本
     */
    @Flow("FLOW_CODE_SKILL_PDF_EXCEL_DIFF_PDF")
    public void flowCodeSkillPdfExcelDiffPdf(
            String input
    ) {
        String result;
        try {
            result = checkFillable(input);
        } catch (PythonSkillException e) {
            throw new RuntimeException("pdf 技能执行失败: " + e.getMessage(), e);
        }
        FlowEngine.instance().register("result", result);

    }


}
