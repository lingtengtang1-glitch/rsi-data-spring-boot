package com.horsecoder.common.whuTalent.core.flow.Skills.code;

import cc.eamon.open.flow.core.FlowEngine;
import cc.eamon.open.flow.core.stereotype.Flow;
import cc.eamon.open.flow.spring.FlowComponent;
import com.horsecoder.common.whuTalent.core.flow.bridge.PythonBridge;
import com.horsecoder.common.whuTalent.core.flow.bridge.PythonSkillException;
import com.horsecoder.common.whuTalent.core.flow.bridge.SkillPaths;

import java.io.File;


/**
 * 技能：organize-messy-files / docx
 * <p>
 * 来源：skill-data/dataset/skills/organize-messy-files/docx/SKILL.md
 * 调用脚本：ooxml/scripts/unpack.py（把 docx 解包成目录，便于改 XML）
 * <p>
 * 用法：{@code unpack(docxPath, outDir)} → 返回解包目录路径
 * <p>
 * Author: skillsbench-import
 */
@FlowComponent
public class FlowCodeSkillOrganizeMessyFilesDocx {

    private static final String TASK = "organize-messy-files";
    private static final String SKILL = "docx";

    /** 手动编排用：解包 docx 到指定目录 */
    public static String unpack(String docxPath, String outDir) throws PythonSkillException {
        if (docxPath == null || docxPath.trim().isEmpty()) {
            throw new IllegalArgumentException("docx 技能需要入参 input（docx 文件路径）");
        }
        if (outDir == null || outDir.trim().isEmpty()) {
            throw new IllegalArgumentException("docx 技能需要入参 output（解包目录）");
        }
        File skillDir = SkillPaths.skillDir(TASK, SKILL);
        File script = new File(skillDir, "ooxml/scripts/unpack.py");
        if (!script.isFile()) {
            throw new IllegalStateException("技能脚本不存在: " + script.getAbsolutePath());
        }
        new File(outDir).mkdirs();
        PythonBridge.runScript(script, docxPath, outDir);
        return outDir;
    }

    /**
     * docx
     * FLOW_CODE_SKILL_ORGANIZE_MESSY_FILES_DOCX
     *
     * @param input  docx 文件路径
     * @param output 解包目录
     * @result result 解包目录路径
     */
    @Flow("FLOW_CODE_SKILL_ORGANIZE_MESSY_FILES_DOCX")
    public void flowCodeSkillOrganizeMessyFilesDocx(
            String input,
            String output
    ) {
        String result;
        try {
            result = unpack(input, output);
        } catch (PythonSkillException e) {
            throw new RuntimeException("docx 技能执行失败: " + e.getMessage(), e);
        }
        FlowEngine.instance().register("result", result);

    }


}
