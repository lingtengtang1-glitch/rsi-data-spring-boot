package com.horsecoder.common.whuTalent.core.flow.Skills.code;

import cc.eamon.open.flow.core.FlowEngine;
import cc.eamon.open.flow.core.stereotype.Flow;
import cc.eamon.open.flow.spring.FlowComponent;
import com.horsecoder.common.whuTalent.core.flow.bridge.PythonBridge;
import com.horsecoder.common.whuTalent.core.flow.bridge.PythonSkillException;
import com.horsecoder.common.whuTalent.core.flow.bridge.SkillPaths;

import java.io.File;


/**
 * 技能：court-form-filling / pdf
 * <p>
 * 来源：skill-data/dataset/skills/court-form-filling/pdf/SKILL.md
 * <p>
 * 提供三个操作（手动编排时按需调用）：
 * <ul>
 *   <li>{@link #checkFillable(String)} 判断能否填写</li>
 *   <li>{@link #extractFields(String, String)} 导出全部字段 → JSON</li>
 *   <li>{@link #fillForm(String, String, String)} 按 JSON 填值 → 新 PDF</li>
 * </ul>
 * <p>
 * Author: skillsbench-import
 */
@FlowComponent
public class FlowCodeSkillCourtFormFillingPdf {

    private static final String TASK = "court-form-filling";
    private static final String SKILL = "pdf";

    private static File script(String name) {
        File f = SkillPaths.script(TASK, SKILL, name);
        if (!f.isFile()) {
            throw new IllegalStateException("技能脚本不存在: " + f.getAbsolutePath()
                    + "（检查 skill-data 是否就位，或用 -Dskill.dataset= 指定根目录）");
        }
        return f;
    }

    /** 判断 PDF 是否有可填写表单字段 */
    public static String checkFillable(String pdfPath) throws PythonSkillException {
        requireArg(pdfPath, "input（PDF 文件路径）");
        return PythonBridge.runScript(script("check_fillable_fields.py"), pdfPath);
    }

    /**
     * 导出 PDF 的全部表单字段到 JSON。
     *
     * @return 生成的 JSON 文件路径
     */
    public static String extractFields(String pdfPath, String outJsonPath) throws PythonSkillException {
        requireArg(pdfPath, "pdfPath（PDF 文件路径）");
        requireArg(outJsonPath, "outJsonPath（字段 JSON 输出路径）");
        File out = new File(outJsonPath);
        if (out.getParentFile() != null) {
            out.getParentFile().mkdirs();
        }
        PythonBridge.callFunction(script("extract_form_field_info.py"),
                "write_field_info", pdfPath, outJsonPath);
        if (!out.isFile()) {
            throw new PythonSkillException("字段导出失败：没有生成 " + outJsonPath, (String) null);
        }
        return outJsonPath;
    }

    /**
     * 按字段 JSON 填写 PDF。
     *
     * @param fieldsJsonPath 字段 JSON（数组，元素含 field_id / page / value）
     * @param outPdfPath     输出 PDF 路径
     * @return 输出 PDF 路径
     */
    public static String fillForm(String pdfPath, String fieldsJsonPath, String outPdfPath)
            throws PythonSkillException {
        requireArg(pdfPath, "pdfPath（PDF 文件路径）");
        requireArg(fieldsJsonPath, "fieldsJsonPath（字段 JSON 路径）");
        requireArg(outPdfPath, "outPdfPath（输出 PDF 路径）");
        File out = new File(outPdfPath);
        if (out.getParentFile() != null) {
            out.getParentFile().mkdirs();
        }
        PythonBridge.callFunction(script("fill_fillable_fields.py"),
                "fill_pdf_fields", pdfPath, fieldsJsonPath, outPdfPath);
        if (!out.isFile()) {
            throw new PythonSkillException("填表失败：没有生成 " + outPdfPath, (String) null);
        }
        return outPdfPath;
    }

    private static void requireArg(String v, String name) {
        if (v == null || v.trim().isEmpty()) {
            throw new IllegalArgumentException("pdf 技能缺少参数 " + name);
        }
    }

    /**
     * 流程节点入口：判断 PDF 是否有可填写表单
     *
     * @param input PDF 文件路径
     * @result result 判断结果文本
     */
    @Flow("FLOW_CODE_SKILL_COURT_FORM_FILLING_PDF")
    public void flowCodeSkillCourtFormFillingPdf(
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
