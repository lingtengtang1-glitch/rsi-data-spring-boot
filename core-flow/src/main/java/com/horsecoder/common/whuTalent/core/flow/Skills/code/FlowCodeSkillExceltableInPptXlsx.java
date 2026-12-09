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
 * 技能：exceltable-in-ppt / xlsx
 * <p>
 * 来源：skill-data/dataset/skills/exceltable-in-ppt/xlsx/SKILL.md
 * <p>
 * 数据集原始脚本 recalc.py 为 Linux/macOS 设计（宏路径写死 + 调 soffice 无超时），Windows 下会挂起。
 * 这里改用 skill-data/tools/xlsx_recalc.py：调 LibreOffice 重算并回写缓存值，再扫描错误。
 * <p>
 * Author: skillsbench-import
 */
@FlowComponent
public class FlowCodeSkillExceltableInPptXlsx {

    private static final String TASK = "exceltable-in-ppt";
    private static final String SKILL = "xlsx";

    /**
     * 重算 Excel 公式。
     *
     * @param xlsxPath 输入 xlsx
     * @param outDir   重算后文件输出目录
     * @return 重算后文件路径
     */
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
     * FLOW_CODE_SKILL_EXCELTABLE_IN_PPT_XLSX
     *
     * @param input  输入 xlsx 路径
     * @param output 重算后输出目录
     * @result result 重算后文件路径
     */
    @Flow("FLOW_CODE_SKILL_EXCELTABLE_IN_PPT_XLSX")
    public void flowCodeSkillExceltableInPptXlsx(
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
