package com.horsecoder.common.whuTalent.core.flow.codegen.catalog;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 可调用方法清单（给大模型看的"能力目录"）。
 * <p>
 * 每条描述一个「生成代码可以调用的 Java 方法」：全类名、方法名、参数、返回、说明。
 * 大模型据此选择技能并写出编排代码；自检会逐个用反射校验类与方法真实存在。
 * <p>
 * 维护约定：新增技能方法时同步在这里登记，否则模型"不知道"它存在。
 */
public class SkillMethodCatalog {

    private static final String PKG_SKILL =
            "com.horsecoder.common.whuTalent.core.flow.Skill.code.";
    private static final String PKG_TOOL =
            "com.horsecoder.common.whuTalent.core.flow.Skill.code.tools.";

    private static List<Map<String, Object>> catalog;

    /** 全部方法 */
    public static synchronized List<Map<String, Object>> all() {
        if (catalog == null) {
            catalog = build();
        }
        return catalog;
    }

    /** 条目数 */
    public static int count() {
        return all().size();
    }

    private static List<Map<String, Object>> build() {
        List<Map<String, Object>> list = new ArrayList<Map<String, Object>>();

        list.add(entry("pdf.checkFillable", "skill",
                PKG_SKILL + "FlowCodeSkillCourtFormFillingPdf", "checkFillable",
                "static String checkFillable(String pdfPath)",
                "判断 PDF 是否有可填写表单字段，返回一句结论文本",
                params(param("pdfPath", "file", true, "PDF 文件绝对路径")),
                returns(ret("result", "string", "结论文本")),
                "court-form-filling", "organize-messy-files", "pdf-excel-diff",
                PKG_SKILL + "FlowCodeSkillOrganizeMessyFilesPdf",
                PKG_SKILL + "FlowCodeSkillPdfExcelDiffPdf"));

        list.add(entry("pdf.extractFields", "skill",
                PKG_SKILL + "FlowCodeSkillCourtFormFillingPdf", "extractFields",
                "static String extractFields(String pdfPath, String outJsonPath)",
                "导出 PDF 全部表单字段到 JSON（字段含 field_id/type/page/rect）",
                params(param("pdfPath", "file", true, "PDF 路径"),
                        param("outJsonPath", "file", true, "字段 JSON 输出路径")),
                returns(ret("outJsonPath", "file", "生成的 JSON 路径")),
                "court-form-filling"));

        list.add(entry("pdf.fillForm", "skill",
                PKG_SKILL + "FlowCodeSkillCourtFormFillingPdf", "fillForm",
                "static String fillForm(String pdfPath, String fieldsJsonPath, String outPdfPath)",
                "按字段 JSON（每个字段带 value）填写 PDF，生成新文件",
                params(param("pdfPath", "file", true, "原始 PDF"),
                        param("fieldsJsonPath", "file", true, "已填值的字段 JSON"),
                        param("outPdfPath", "file", true, "输出 PDF 路径")),
                returns(ret("outPdfPath", "file", "填好的 PDF")),
                "court-form-filling"));

        list.add(entry("pdf.extractTables", "skill",
                PKG_SKILL + "FlowCodeSkillPdfExcelDiffPdf", "extractTables",
                "static String extractTables(String pdfPath, String outJsonPath)",
                "从 PDF 提取表格到 JSON（第一张表的第一行作为表头）",
                params(param("pdfPath", "file", true, "PDF 路径"),
                        param("outJsonPath", "file", true, "表格 JSON 输出路径")),
                returns(ret("outJsonPath", "file", "生成的 JSON 路径")),
                "pdf-excel-diff"));

        list.add(entry("pptx.inventory", "skill",
                PKG_SKILL + "FlowCodeSkillExceltableInPptPptx", "inventory",
                "static String inventory(String pptxPath, String outJsonPath)",
                "盘点 PPT 结构（幻灯片、形状、位置、文字）到 JSON",
                params(param("pptxPath", "file", true, "PPT 路径"),
                        param("outJsonPath", "file", true, "清单 JSON 输出路径")),
                returns(ret("outJsonPath", "file", "生成的 JSON 路径")),
                "exceltable-in-ppt", "organize-messy-files", "pptx-reference-formatting",
                PKG_SKILL + "FlowCodeSkillOrganizeMessyFilesPptx",
                PKG_SKILL + "FlowCodeSkillPptxReferenceFormattingPptx"));

        list.add(entry("pptx.replace", "skill",
                PKG_SKILL + "FlowCodeSkillExceltableInPptPptx", "replace",
                "static String replace(String pptxPath, String replacementsJsonPath, String outPptxPath)",
                "按 inventory 输出的 JSON（改过的）替换 PPT 内容，生成新 PPT",
                params(param("pptxPath", "file", true, "源 PPT"),
                        param("replacementsJsonPath", "file", true, "改过的清单 JSON"),
                        param("outPptxPath", "file", true, "输出 PPT 路径")),
                returns(ret("outPptxPath", "file", "新 PPT")),
                "exceltable-in-ppt", "organize-messy-files", "pptx-reference-formatting",
                PKG_SKILL + "FlowCodeSkillOrganizeMessyFilesPptx",
                PKG_SKILL + "FlowCodeSkillPptxReferenceFormattingPptx"));

        list.add(entry("xlsx.recalc", "skill",
                PKG_SKILL + "FlowCodeSkillExceltableInPptXlsx", "recalc",
                "static String recalc(String xlsxPath, String outDir)",
                "用 LibreOffice 重算 Excel 公式并扫描错误，返回重算后文件路径（耗时 5~9 秒）",
                params(param("xlsxPath", "file", true, "源 xlsx"),
                        param("outDir", "dir", true, "重算结果输出目录")),
                returns(ret("output", "file", "重算后的 xlsx 路径")),
                "exceltable-in-ppt", "pdf-excel-diff", "powerlifting-coef-calc",
                PKG_SKILL + "FlowCodeSkillPdfExcelDiffXlsx",
                PKG_SKILL + "FlowCodeSkillPowerliftingCoefCalcXlsx"));

        list.add(entry("docx.unpack", "skill",
                PKG_SKILL + "FlowCodeSkillOrganizeMessyFilesDocx", "unpack",
                "static String unpack(String docxPath, String outDir)",
                "把 docx 解包成目录（便于直接改 XML）",
                params(param("docxPath", "file", true, "docx 路径"),
                        param("outDir", "dir", true, "解包输出目录")),
                returns(ret("outDir", "dir", "解包目录")),
                "organize-messy-files"));

        list.add(entry("tool.tableDiff", "tool",
                PKG_TOOL + "ToolTableDiff", "compare",
                "static String compare(String tablesJson, String xlsx, String outJson)",
                "按第一列作为 key，比对 PDF 表格 JSON 与 Excel，输出删除/新增/修改",
                params(param("tablesJson", "file", true, "pdf.extractTables 的输出"),
                        param("xlsx", "file", true, "Excel 文件"),
                        param("outJson", "file", true, "差异结果输出路径")),
                returns(ret("summary", "string", "一句话摘要")),
                "pdf-excel-diff"));

        list.add(entry("tool.pptxEmbed.extract", "tool",
                PKG_TOOL + "ToolPptxEmbed", "extract",
                "static String extract(String pptx, String outDir)",
                "从 PPT 中提取内嵌的 Excel 表格，返回该 xlsx 路径",
                params(param("pptx", "file", true, "PPT 路径"),
                        param("outDir", "dir", true, "解压输出目录")),
                returns(ret("xlsxPath", "file", "内嵌 Excel 路径")),
                "exceltable-in-ppt"));

        list.add(entry("tool.pptxEmbed.replace", "tool",
                PKG_TOOL + "ToolPptxEmbed", "replace",
                "static String replace(String pptx, String xlsx, String outPptx)",
                "把新的 Excel 写回 PPT 并输出新文件",
                params(param("pptx", "file", true, "源 PPT"),
                        param("xlsx", "file", true, "新的 Excel"),
                        param("outPptx", "file", true, "输出 PPT 路径")),
                returns(ret("outPptx", "file", "新 PPT 路径")),
                "exceltable-in-ppt"));

        list.add(entry("tool.classifyDocs", "tool",
                PKG_TOOL + "ToolClassifyDocs", "organize",
                "static String organize(String srcDir, String outDir)",
                "把文档按主题关键词分类归档到输出目录的子目录",
                params(param("srcDir", "dir", true, "待整理目录"),
                        param("outDir", "dir", true, "分类输出目录")),
                returns(ret("outDir", "dir", "输出目录")),
                "organize-messy-files"));

        list.add(entry("powerlifting.dots", "formula",
                PKG_SKILL + "FlowCodeSkillPowerliftingCoefCalcPowerlifting", "dotsText",
                "static String dotsText(String sex, double bodyweightKg, double totalKg)",
                "计算 DOTS 系数（纯 Java 公式，不依赖外部脚本）",
                params(param("sex", "string", true, "M 或 F"),
                        param("bodyweightKg", "number", true, "体重 kg"),
                        param("totalKg", "number", true, "总成绩 kg")),
                returns(ret("score", "string", "两位小数的得分")),
                "powerlifting-coef-calc"));

        return list;
    }

    // ==================== 构造工具 ====================

    private static Map<String, Object> entry(String id, String kind, String className, String method,
                                             String signature, String description,
                                             List<Map<String, Object>> params,
                                             List<Map<String, Object>> returns,
                                             String... tasksAndVariants) {
        Map<String, Object> m = new LinkedHashMap<String, Object>();
        m.put("id", id);
        m.put("kind", kind);
        m.put("className", className);
        m.put("method", method);
        m.put("signature", signature);
        m.put("description", description);
        m.put("params", params);
        m.put("returns", returns);

        List<String> tasks = new ArrayList<String>();
        List<String> variants = new ArrayList<String>();
        for (String t : tasksAndVariants) {
            if (t.startsWith("com.")) {
                variants.add(t);
            } else {
                tasks.add(t);
            }
        }
        m.put("tasks", tasks);
        if (!variants.isEmpty()) {
            m.put("variants", variants);
        }
        return m;
    }

    private static List<Map<String, Object>> params(Map<String, Object>... items) {
        return new ArrayList<Map<String, Object>>(Arrays.asList(items));
    }

    private static List<Map<String, Object>> returns(Map<String, Object>... items) {
        return new ArrayList<Map<String, Object>>(Arrays.asList(items));
    }

    private static Map<String, Object> param(String name, String type, boolean required, String desc) {
        Map<String, Object> m = new LinkedHashMap<String, Object>();
        m.put("name", name);
        m.put("type", type);
        m.put("required", required);
        m.put("desc", desc);
        return m;
    }

    private static Map<String, Object> ret(String name, String type, String desc) {
        Map<String, Object> m = new LinkedHashMap<String, Object>();
        m.put("name", name);
        m.put("type", type);
        m.put("desc", desc);
        return m;
    }

    private SkillMethodCatalog() {
    }
}
