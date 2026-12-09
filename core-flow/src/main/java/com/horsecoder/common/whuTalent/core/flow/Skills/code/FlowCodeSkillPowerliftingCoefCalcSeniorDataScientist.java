package com.horsecoder.common.whuTalent.core.flow.Skills.code;

import cc.eamon.open.flow.core.FlowEngine;
import cc.eamon.open.flow.core.stereotype.Flow;
import cc.eamon.open.flow.spring.FlowComponent;
import com.horsecoder.common.whuTalent.core.flow.bridge.PythonBridge;
import com.horsecoder.common.whuTalent.core.flow.bridge.PythonSkillException;
import com.horsecoder.common.whuTalent.core.flow.bridge.SkillPaths;

import java.io.File;


/**
 * 技能：powerlifting-coef-calc / senior-data-scientist
 * <p>
 * 来源：skill-data/dataset/skills/powerlifting-coef-calc/senior-data-scientist/SKILL.md
 * 调用脚本：scripts/experiment_designer.py --input &lt;path&gt; --output &lt;path&gt;
 * <p>
 * Author: skillsbench-import
 */
@FlowComponent
public class FlowCodeSkillPowerliftingCoefCalcSeniorDataScientist {

    private static final String TASK = "powerlifting-coef-calc";
    private static final String SKILL = "senior-data-scientist";

    /** 手动编排用：运行实验设计脚本 */
    public static String experimentDesigner(String inputPath, String outputPath) throws PythonSkillException {
        if (inputPath == null || inputPath.trim().isEmpty()) {
            throw new IllegalArgumentException("senior-data-scientist 需要入参 input（输入路径）");
        }
        if (outputPath == null || outputPath.trim().isEmpty()) {
            throw new IllegalArgumentException("senior-data-scientist 需要入参 output（输出路径）");
        }
        File script = SkillPaths.script(TASK, SKILL, "experiment_designer.py");
        if (!script.isFile()) {
            throw new IllegalStateException("技能脚本不存在: " + script.getAbsolutePath());
        }
        File out = new File(outputPath);
        if (out.getParentFile() != null) {
            out.getParentFile().mkdirs();
        }
        String stdout = PythonBridge.runScript(script, "--input", inputPath, "--output", outputPath);
        return stdout != null && !stdout.trim().isEmpty() ? stdout.trim() : outputPath;
    }

    /**
     * senior-data-scientist
     * FLOW_CODE_SKILL_POWERLIFTING_COEF_CALC_SENIOR_DATA_SCIENTIST
     *
     * @param input  输入路径
     * @param output 输出路径
     * @result result 脚本输出或输出路径
     */
    @Flow("FLOW_CODE_SKILL_POWERLIFTING_COEF_CALC_SENIOR_DATA_SCIENTIST")
    public void flowCodeSkillPowerliftingCoefCalcSeniorDataScientist(
            String input,
            String output
    ) {
        String result;
        try {
            result = experimentDesigner(input, output);
        } catch (PythonSkillException e) {
            throw new RuntimeException("senior-data-scientist 技能执行失败: " + e.getMessage(), e);
        }
        FlowEngine.instance().register("result", result);

    }


}
