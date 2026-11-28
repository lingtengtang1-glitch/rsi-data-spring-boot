package com.horsecoder.common.whuTalent.core.task;

import com.horsecoder.common.whuTalent.core.flow.report.ChainRecorder;

import java.io.File;

/**
 * 编排模板：复制这个文件，改写中间的 step 即可。
 * <p>
 * 用法：
 * <ol>
 *   <li>按顺序写 {@code rec.step(节点名, 技能名, 输入描述, () -> 调用哪个技能)}</li>
 *   <li>跑完 {@code rec.reportText()} 拿报告</li>
 *   <li>{@code rec.writeReports(...)} 落盘 txt + json</li>
 * </ol>
 * <p>
 * 运行参数：
 * <pre>
 * -Dskill.python=D:\skills_research\rsi-skill-spring-boot\skill-data\.venv\Scripts\python.exe
 * -Dout.dir=&lt;产物目录&gt;
 * </pre>
 */
public class MyChainTemplate {

    private static final String SAMPLES =
            "D:\\skills_research\\rsi-skill-spring-boot\\skill-data\\samples";

    public static void main(String[] args) throws Exception {
        String outDir = System.getProperty("out.dir", "skill-out");
        new File(outDir).mkdirs();

        ChainRecorder rec = new ChainRecorder("我的任务", "try-01");

        // ---- 第一步：调一个技能 ----
        // 返回值是技能的输出（失败时为 null）
        String r1 = rec.step("n1", "pdf", SAMPLES + "\\sc100-blank.pdf",
                () -> com.horsecoder.common.whuTalent.core.flow.Skill.code
                        .FlowCodeSkillCourtFormFillingPdf.checkFillable(SAMPLES + "\\sc100-blank.pdf"));

        // ---- 第二步：拿上一步的结果继续（自动建立上下游关系）----
        rec.step("n2", "pdf", String.valueOf(r1),
                () -> com.horsecoder.common.whuTalent.core.flow.Skill.code
                        .FlowCodeSkillCourtFormFillingPdf.extractFields(
                                SAMPLES + "\\sc100-blank.pdf", outDir + "\\fields.json"));

        // ---- 独立步骤：与前面无关时先 newBranch()，避免报告误报上游失败 ----
        rec.newBranch();
        rec.step("n3", "powerlifting", "M,83,600",
                () -> com.horsecoder.common.whuTalent.core.flow.Skill.code
                        .FlowCodeSkillPowerliftingCoefCalcPowerlifting.dotsText("M", 83, 600));

        // ---- 出报告 ----
        System.out.println(rec.reportText());
        rec.writeReports(new File(outDir + "\\reports"));
    }
}

/*
 * ===== 现有技能可以怎么调（备忘） =====
 *
 * court-form-filling/pdf
 *   FlowCodeSkillCourtFormFillingPdf.checkFillable(pdf)
 *   FlowCodeSkillCourtFormFillingPdf.extractFields(pdf, outJson)
 *   FlowCodeSkillCourtFormFillingPdf.fillForm(pdf, fieldsJson, outPdf)
 *
 * organize-messy-files/pdf、pdf-excel-diff/pdf
 *   ...Pdf.checkFillable(pdf)
 *   FlowCodeSkillPdfExcelDiffPdf.extractTables(pdf, outJson)   // 仅 pdf-excel-diff
 *
 * organize-messy-files/docx
 *   FlowCodeSkillOrganizeMessyFilesDocx.unpack(docx, outDir)
 *
 * pptx（exceltable-in-ppt / organize-messy-files / pptx-reference-formatting）
 *   FlowCodeSkillExceltableInPptPptx.inventory(pptx, outJson)
 *   FlowCodeSkillExceltableInPptPptx.replace(pptx, editedJson, outPptx)
 *
 * xlsx（三个任务各一份，用法相同）
 *   FlowCodeSkillExceltableInPptXlsx.recalc(xlsx, outDir)
 *
 * powerlifting
 *   FlowCodeSkillPowerliftingCoefCalcPowerlifting.dots(sex, bodyweightKg, totalKg)
 *
 * file-organizer
 *   FlowCodeSkillOrganizeMessyFilesFileOrganizer.organize(srcDir, outDir)
 *
 * senior-data-scientist
 *   FlowCodeSkillPowerliftingCoefCalcSeniorDataScientist.experimentDesigner(inPath, outPath)
 */
