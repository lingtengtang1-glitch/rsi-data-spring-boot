package com.horsecoder.common.whuTalent.core.flow.Skills.code;

import cc.eamon.open.flow.core.FlowEngine;
import cc.eamon.open.flow.core.stereotype.Flow;
import cc.eamon.open.flow.spring.FlowComponent;

import java.io.File;

/**
 * 技能的统一 FlowCode 入口（多参数版）。
 * <p>
 * 与旧的 {@code FlowCodeSkill*.java} 的区别：旧版每个方法只收一个 {@code input} 字符串，
 * 无法在流程里表达"多个输入、多个输出"；本类的方法参数与输出都显式命名，
 * 因而可以被 flow JSON 直接连线（前一个节点的 result 名 = 后一个节点的 param 名）。
 * <p>
 * 约定：
 * <ul>
 *   <li>方法参数顺序 = 节点 params 顺序</li>
 *   <li>方法结束时用 {@code FlowEngine.instance().register("输出名", 值)} 发布结果</li>
 *   <li>输出名必须与 flow JSON 里 results 的 name 一致</li>
 * </ul>
 */
@FlowComponent
public class FlowCodeOffice {

    // ==================== PDF ====================

    @Flow("FLOW_CODE_OP_PDF_CHECK_FILLABLE")
    public void pdfCheckFillable(String pdfPath) {
        String result;
        try {
            result = FlowCodeSkillPdfExcelDiffPdf.checkFillable(pdfPath);
        } catch (Exception e) {
            throw new RuntimeException("pdf.checkFillable 失败: " + e.getMessage(), e);
        }
        FlowEngine.instance().register("result", result);
    }

    @Flow("FLOW_CODE_OP_PDF_EXTRACT_FIELDS")
    public void pdfExtractFields(String pdfPath, String outJsonPath) {
        try {
            FlowCodeSkillCourtFormFillingPdf.extractFields(pdfPath, outJsonPath);
        } catch (Exception e) {
            throw new RuntimeException("pdf.extractFields 失败: " + e.getMessage(), e);
        }
        FlowEngine.instance().register("outJsonPath", outJsonPath);
    }

    @Flow("FLOW_CODE_OP_PDF_FILL_FORM")
    public void pdfFillForm(String pdfPath, String fieldsJsonPath, String outPdfPath) {
        try {
            FlowCodeSkillCourtFormFillingPdf.fillForm(pdfPath, fieldsJsonPath, outPdfPath);
        } catch (Exception e) {
            throw new RuntimeException("pdf.fillForm 失败: " + e.getMessage(), e);
        }
        FlowEngine.instance().register("outPdfPath", outPdfPath);
    }

    @Flow("FLOW_CODE_OP_PDF_EXTRACT_TABLES")
    public void pdfExtractTables(String pdfPath, String outJsonPath) {
        try {
            FlowCodeSkillPdfExcelDiffPdf.extractTables(pdfPath, outJsonPath);
        } catch (Exception e) {
            throw new RuntimeException("pdf.extractTables 失败: " + e.getMessage(), e);
        }
        FlowEngine.instance().register("outJsonPath", outJsonPath);
    }

    // ==================== XLSX ====================

    @Flow("FLOW_CODE_OP_XLSX_RECALC")
    public void xlsxRecalc(String xlsxPath, String outDir) {
        String output;
        try {
            output = FlowCodeSkillExceltableInPptXlsx.recalc(xlsxPath, outDir);
        } catch (Exception e) {
            throw new RuntimeException("xlsx.recalc 失败: " + e.getMessage(), e);
        }
        FlowEngine.instance().register("outputPath", output);
    }

    // ==================== PPTX ====================

    @Flow("FLOW_CODE_OP_PPTX_INVENTORY")
    public void pptxInventory(String pptxPath, String outJsonPath) {
        try {
            FlowCodeSkillExceltableInPptPptx.inventory(pptxPath, outJsonPath);
        } catch (Exception e) {
            throw new RuntimeException("pptx.inventory 失败: " + e.getMessage(), e);
        }
        FlowEngine.instance().register("outJsonPath", outJsonPath);
    }

    @Flow("FLOW_CODE_OP_PPTX_REPLACE")
    public void pptxReplace(String pptxPath, String replacementsJsonPath, String outPptxPath) {
        try {
            FlowCodeSkillExceltableInPptPptx.replace(pptxPath, replacementsJsonPath, outPptxPath);
        } catch (Exception e) {
            throw new RuntimeException("pptx.replace 失败: " + e.getMessage(), e);
        }
        FlowEngine.instance().register("outPptxPath", outPptxPath);
    }

    // ==================== DOCX ====================

    @Flow("FLOW_CODE_OP_DOCX_UNPACK")
    public void docxUnpack(String docxPath, String outDir) {
        String dir;
        try {
            dir = FlowCodeSkillOrganizeMessyFilesDocx.unpack(docxPath, outDir);
        } catch (Exception e) {
            throw new RuntimeException("docx.unpack 失败: " + e.getMessage(), e);
        }
        FlowEngine.instance().register("outDir", dir);
    }

    // ==================== 工具 ====================

    @Flow("FLOW_CODE_OP_TOOL_TABLE_DIFF")
    public void tableDiff(String tablesJson, String xlsx, String outJson) {
        String summary;
        try {
            summary = ToolTableDiff.compare(tablesJson, xlsx, outJson);
        } catch (Exception e) {
            throw new RuntimeException("tool.tableDiff 失败: " + e.getMessage(), e);
        }
        FlowEngine.instance().register("summary", summary);
    }

    @Flow("FLOW_CODE_OP_TOOL_PPTX_EMBED_EXTRACT")
    public void pptxEmbedExtract(String pptx, String outDir) {
        String xlsx;
        try {
            xlsx = ToolPptxEmbed.extract(pptx, outDir);
        } catch (Exception e) {
            throw new RuntimeException("tool.pptxEmbed.extract 失败: " + e.getMessage(), e);
        }
        FlowEngine.instance().register("xlsxPath", xlsx);
    }

    @Flow("FLOW_CODE_OP_TOOL_PPTX_EMBED_REPLACE")
    public void pptxEmbedReplace(String pptx, String xlsx, String outPptx) {
        String out;
        try {
            out = ToolPptxEmbed.replace(pptx, xlsx, outPptx);
        } catch (Exception e) {
            throw new RuntimeException("tool.pptxEmbed.replace 失败: " + e.getMessage(), e);
        }
        FlowEngine.instance().register("outPptx", out);
    }

    @Flow("FLOW_CODE_OP_TOOL_CLASSIFY_DOCS")
    public void classifyDocs(String srcDir, String outDir) {
        String out;
        try {
            out = ToolClassifyDocs.organize(srcDir, outDir);
        } catch (Exception e) {
            throw new RuntimeException("tool.classifyDocs 失败: " + e.getMessage(), e);
        }
        FlowEngine.instance().register("outDir", out);
    }

    // ==================== 公式 ====================

    @Flow("FLOW_CODE_OP_POWERLIFTING_DOTS")
    public void powerliftingDots(String sex, String bodyweightKg, String totalKg) {
        String score;
        try {
            score = FlowCodeSkillPowerliftingCoefCalcPowerlifting.dotsText(
                    sex, Double.parseDouble(bodyweightKg), Double.parseDouble(totalKg));
        } catch (Exception e) {
            throw new RuntimeException("powerlifting.dots 失败: " + e.getMessage(), e);
        }
        FlowEngine.instance().register("score", score);
    }

    /** 供其它类复用：确保父目录存在 */
    static void ensureParent(String path) {
        File f = new File(path);
        if (f.getParentFile() != null) {
            f.getParentFile().mkdirs();
        }
    }
}
