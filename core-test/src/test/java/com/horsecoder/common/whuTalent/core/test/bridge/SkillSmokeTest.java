package com.horsecoder.common.whuTalent.core.test.bridge;

import com.horsecoder.common.whuTalent.core.flow.Skill.code.FlowCodeSkillCourtFormFillingPdf;
import com.horsecoder.common.whuTalent.core.flow.Skill.code.FlowCodeSkillExceltableInPptPptx;
import com.horsecoder.common.whuTalent.core.flow.Skill.code.FlowCodeSkillOrganizeMessyFilesDocx;
import com.horsecoder.common.whuTalent.core.flow.Skill.code.FlowCodeSkillOrganizeMessyFilesPdf;
import com.horsecoder.common.whuTalent.core.flow.Skill.code.FlowCodeSkillOrganizeMessyFilesPptx;
import com.horsecoder.common.whuTalent.core.flow.Skill.code.FlowCodeSkillPdfExcelDiffPdf;
import com.horsecoder.common.whuTalent.core.flow.Skill.code.FlowCodeSkillPowerliftingCoefCalcSeniorDataScientist;
import com.horsecoder.common.whuTalent.core.flow.Skill.code.FlowCodeSkillPptxReferenceFormattingPptx;

import java.io.File;

/**
 * 已接线技能的冒烟测试：逐个真实调用，打印结果。
 * <p>
 * 运行参数：-Dskill.python=&lt;venv python&gt; -Dout.dir=&lt;产物目录&gt;
 */
public class SkillSmokeTest {

    private static final String SAMPLES =
            "D:\\skills_research\\rsi-skill-spring-boot\\skill-data\\samples";

    private static int ok = 0;
    private static int fail = 0;

    public static void main(String[] args) {
        String outDir = System.getProperty("out.dir", "skill-out");
        new File(outDir).mkdirs();

        run("court-form-filling/pdf", () ->
                FlowCodeSkillCourtFormFillingPdf.checkFillable(SAMPLES + "\\sample-blank.pdf"));

        run("organize-messy-files/pdf", () ->
                FlowCodeSkillOrganizeMessyFilesPdf.checkFillable(SAMPLES + "\\sample-blank.pdf"));

        run("pdf-excel-diff/pdf", () ->
                FlowCodeSkillPdfExcelDiffPdf.checkFillable(SAMPLES + "\\sample-blank.pdf"));

        run("organize-messy-files/docx", () ->
                FlowCodeSkillOrganizeMessyFilesDocx.unpack(
                        SAMPLES + "\\sample.docx", outDir + "\\unpacked-docx"));

        run("exceltable-in-ppt/pptx", () ->
                FlowCodeSkillExceltableInPptPptx.inventory(
                        SAMPLES + "\\sample.pptx", outDir + "\\inventory-exceltable.json"));

        run("organize-messy-files/pptx", () ->
                FlowCodeSkillOrganizeMessyFilesPptx.inventory(
                        SAMPLES + "\\sample.pptx", outDir + "\\inventory-organize.json"));

        run("pptx-reference-formatting/pptx", () ->
                FlowCodeSkillPptxReferenceFormattingPptx.inventory(
                        SAMPLES + "\\sample.pptx", outDir + "\\inventory-reference.json"));

        run("powerlifting-coef-calc/senior-data-scientist", () ->
                FlowCodeSkillPowerliftingCoefCalcSeniorDataScientist.experimentDesigner(
                        SAMPLES, outDir + "\\exp-design"));

        run("powerlifting-coef-calc/powerlifting (DOTS 男 83kg/600kg)", () ->
                String.valueOf(com.horsecoder.common.whuTalent.core.flow.Skill.code
                        .FlowCodeSkillPowerliftingCoefCalcPowerlifting.dots("M", 83, 600)));

        run("powerlifting-coef-calc/powerlifting (DOTS 女 60kg/400kg)", () ->
                String.valueOf(com.horsecoder.common.whuTalent.core.flow.Skill.code
                        .FlowCodeSkillPowerliftingCoefCalcPowerlifting.dots("F", 60, 400)));

        run("exceltable-in-ppt/xlsx (重算)", () ->
                com.horsecoder.common.whuTalent.core.flow.Skill.code
                        .FlowCodeSkillExceltableInPptXlsx.recalc(
                                SAMPLES + "\\sample.xlsx", outDir + "\\recalc-1"));

        run("pdf-excel-diff/xlsx (重算)", () ->
                com.horsecoder.common.whuTalent.core.flow.Skill.code
                        .FlowCodeSkillPdfExcelDiffXlsx.recalc(
                                SAMPLES + "\\sample.xlsx", outDir + "\\recalc-2"));

        run("powerlifting-coef-calc/xlsx (重算)", () ->
                com.horsecoder.common.whuTalent.core.flow.Skill.code
                        .FlowCodeSkillPowerliftingCoefCalcXlsx.recalc(
                                SAMPLES + "\\sample.xlsx", outDir + "\\recalc-3"));

        run("pdf-excel-diff/pdf (表格提取)", () ->
                FlowCodeSkillPdfExcelDiffPdf.extractTables(
                        SAMPLES + "\\sample-table.pdf", outDir + "\\tables.json"));

        run("organize-messy-files/file-organizer (主题分类)", () ->
                com.horsecoder.common.whuTalent.core.flow.Skill.code
                        .FlowCodeSkillOrganizeMessyFilesFileOrganizer.organize(
                                System.getProperty("classify.src", SAMPLES), outDir + "\\classified"));

        System.out.println();
        System.out.println("========== 结果：" + ok + " 成功 / " + fail + " 失败 ==========");
    }

    private interface Action {
        String run() throws Exception;
    }

    private static void run(String name, Action action) {
        try {
            String r = action.run();
            String brief = r == null ? "null" : (r.length() > 100 ? r.substring(0, 100) + "..." : r);
            System.out.println("[OK]   " + name + "  ->  " + brief);
            ok++;
        } catch (Throwable t) {
            System.out.println("[FAIL] " + name + "  ->  " + t.getClass().getSimpleName() + ": "
                    + (t.getMessage() == null ? "" : t.getMessage().split("\n")[0]));
            fail++;
        }
    }
}
