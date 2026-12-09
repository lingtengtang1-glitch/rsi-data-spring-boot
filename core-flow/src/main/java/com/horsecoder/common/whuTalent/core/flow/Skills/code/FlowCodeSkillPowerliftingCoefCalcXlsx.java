package com.horsecoder.common.whuTalent.core.flow.Skills.code;

import cc.eamon.open.flow.core.FlowEngine;
import cc.eamon.open.flow.core.stereotype.Flow;
import cc.eamon.open.flow.spring.FlowComponent;
import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.horsecoder.common.whuTalent.core.flow.bridge.PythonBridge;
import com.horsecoder.common.whuTalent.core.flow.bridge.PythonSkillException;
import com.horsecoder.common.whuTalent.core.flow.bridge.SkillPaths;

import java.io.File;


/**
 * 技能：powerlifting-coef-calc / xlsx
 * <p>
 * 来源：skill-data/dataset/skills/powerlifting-coef-calc/xlsx/SKILL.md
 * 重算用 skill-data/tools/xlsx_recalc.py（Windows 兼容）。
 * <p>
 * Author: skillsbench-import
 */
@FlowComponent
public class FlowCodeSkillPowerliftingCoefCalcXlsx {

    private static final String TASK = "powerlifting-coef-calc";
    private static final String SKILL = "xlsx";

    /** 重算 Excel 公式 */
    public static String recalc(String xlsxPath, String outDir) throws PythonSkillException {
        if (xlsxPath == null || xlsxPath.trim().isEmpty()) {
            throw new IllegalArgumentException("xlsx 技能需要入参 input（xlsx 文件路径）");
        }
        if (outDir == null || outDir.trim().isEmpty()) {
            throw new IllegalArgumentException("xlsx 技能需要入参 output（输出目录）");
        }
        File tool = SkillPaths.tool("xlsx_recalc.py");
        if (!tool.isFile()) {
            throw new IllegalStateException("重算工具不存在: " + tool.getAbsolutePath());
        }
        String out = PythonBridge.runScript(tool, xlsxPath, outDir);
        JSONObject json = JSON.parseObject(out);
        if (json == null || !json.getBooleanValue("ok")) {
            throw new PythonSkillException("重算失败: "
                    + (json == null ? out : json.getString("error")), (String) null);
        }
        return json.getString("output");
    }

    /**
     * xlsx
     * FLOW_CODE_SKILL_POWERLIFTING_COEF_CALC_XLSX
     *
     * @param input  输入 xlsx 路径
     * @param output 重算后输出目录
     * @result result 重算后文件路径
     */
    @Flow("FLOW_CODE_SKILL_POWERLIFTING_COEF_CALC_XLSX")
    public void flowCodeSkillPowerliftingCoefCalcXlsx(
            String input,
            String output
    ) {
        String result;
        try {
            result = recalc(input, output);
        } catch (PythonSkillException e) {
            throw new RuntimeException("xlsx 技能执行失败: " + e.getMessage(), e);
        }
        FlowEngine.instance().register("result", result);

    }


}
