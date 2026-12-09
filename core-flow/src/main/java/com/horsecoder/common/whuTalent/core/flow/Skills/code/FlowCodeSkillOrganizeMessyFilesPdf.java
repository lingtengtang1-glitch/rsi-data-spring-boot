package com.horsecoder.common.whuTalent.core.flow.Skills.code;

import cc.eamon.open.flow.core.FlowEngine;
import cc.eamon.open.flow.core.stereotype.Flow;
import cc.eamon.open.flow.spring.FlowComponent;
import com.horsecoder.common.whuTalent.core.flow.bridge.PythonBridge;
import com.horsecoder.common.whuTalent.core.flow.bridge.PythonSkillException;
import com.horsecoder.common.whuTalent.core.flow.bridge.SkillPaths;

import java.io.File;


/**
 * 技能：organize-messy-files / pdf
 * <p>
 * 来源：skill-data/dataset/skills/organize-messy-files/pdf/SKILL.md
 * 调用脚本：scripts/check_fillable_fields.py（判断 PDF 是否有可填写表单）
 * <p>
 * Author: skillsbench-import
 */
@FlowComponent
public class FlowCodeSkillOrganizeMessyFilesPdf {

    private static final String TASK = "organize-messy-files";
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
     * pdf
     * FLOW_CODE_SKILL_ORGANIZE_MESSY_FILES_PDF
     *
     * @param input PDF 文件路径
     * @result result 判断结果文本
     */
    @Flow("FLOW_CODE_SKILL_ORGANIZE_MESSY_FILES_PDF")
    public void flowCodeSkillOrganizeMessyFilesPdf(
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
