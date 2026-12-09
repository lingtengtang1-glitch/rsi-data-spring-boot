package com.horsecoder.common.whuTalent.core.flow.Skills.code;

import cc.eamon.open.flow.core.FlowEngine;
import cc.eamon.open.flow.core.stereotype.Flow;
import cc.eamon.open.flow.spring.FlowComponent;
import com.horsecoder.common.whuTalent.core.flow.bridge.PythonBridge;
import com.horsecoder.common.whuTalent.core.flow.bridge.PythonSkillException;
import com.horsecoder.common.whuTalent.core.flow.bridge.SkillPaths;

import java.io.File;


/**
 * 技能：exceltable-in-ppt / pptx
 * <p>
 * 来源：skill-data/dataset/skills/exceltable-in-ppt/pptx/SKILL.md
 * 调用脚本：scripts/inventory.py（盘点 PPT 里所有形状、位置、文字）
 * <p>
 * 用法：{@code inventory(pptxPath, outJsonPath)} → 返回生成的 JSON 路径
 * <p>
 * Author: skillsbench-import
 */
@FlowComponent
public class FlowCodeSkillExceltableInPptPptx {

    private static final String TASK = "exceltable-in-ppt";
    private static final String SKILL = "pptx";

    /** 手动编排用：盘点 PPT 结构，输出 JSON */
    public static String inventory(String pptxPath, String outJsonPath) throws PythonSkillException {
        if (pptxPath == null || pptxPath.trim().isEmpty()) {
            throw new IllegalArgumentException("pptx 技能需要入参 input（pptx 文件路径）");
        }
        if (outJsonPath == null || outJsonPath.trim().isEmpty()) {
            throw new IllegalArgumentException("pptx 技能需要入参 output（输出 JSON 路径）");
        }
        File script = SkillPaths.script(TASK, SKILL, "inventory.py");
        if (!script.isFile()) {
            throw new IllegalStateException("技能脚本不存在: " + script.getAbsolutePath());
        }
        File out = new File(outJsonPath);
        if (out.getParentFile() != null) {
            out.getParentFile().mkdirs();
        }
        PythonBridge.runScript(script, pptxPath, outJsonPath);
        return outJsonPath;
    }

    /** 手动编排用：按 inventory 输出的 JSON（改过的）替换 PPT 内容，生成新 PPT */
    public static String replace(String pptxPath, String replacementsJsonPath, String outPptxPath)
            throws PythonSkillException {
        if (pptxPath == null || pptxPath.trim().isEmpty()) {
            throw new IllegalArgumentException("pptx 技能需要入参 input（pptx 文件路径）");
        }
        if (replacementsJsonPath == null || replacementsJsonPath.trim().isEmpty()) {
            throw new IllegalArgumentException("pptx 技能需要入参 replacements（替换规则 JSON 路径）");
        }
        if (outPptxPath == null || outPptxPath.trim().isEmpty()) {
            throw new IllegalArgumentException("pptx 技能需要入参 output（输出 pptx 路径）");
        }
        File script = SkillPaths.script(TASK, SKILL, "replace.py");
        if (!script.isFile()) {
            throw new IllegalStateException("技能脚本不存在: " + script.getAbsolutePath());
        }
        File out = new File(outPptxPath);
        if (out.getParentFile() != null) {
            out.getParentFile().mkdirs();
        }
        PythonBridge.runScript(script, pptxPath, replacementsJsonPath, outPptxPath);
        return outPptxPath;
    }

    /**
     * pptx
     * FLOW_CODE_SKILL_EXCELTABLE_IN_PPT_PPTX
     *
     * @param input  pptx 文件路径
     * @param output 输出 JSON 路径
     * @result result 输出 JSON 路径
     */
    @Flow("FLOW_CODE_SKILL_EXCELTABLE_IN_PPT_PPTX")
    public void flowCodeSkillExceltableInPptPptx(
            String input,
            String output
    ) {
        String result;
        try {
            result = inventory(input, output);
        } catch (PythonSkillException e) {
            throw new RuntimeException("pptx 技能执行失败: " + e.getMessage(), e);
        }
        FlowEngine.instance().register("result", result);

    }


}
