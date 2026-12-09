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
 * 技能：organize-messy-files / file-organizer
 * <p>
 * 来源：skill-data/dataset/skills/organize-messy-files/file-organizer/SKILL.md
 * <p>
 * 该技能只有说明书（整理建议），没有可执行脚本。这里用
 * skill-data/tools/classify_docs.py 补上：按文档内容关键词打分，
 * 归入 LLM / trapped_ion_and_qc / black_hole / DNA / music_history 五个目录。
 * <p>
 * 注意：这是启发式实现（关键词打分），不等价于语义理解。
 * <p>
 * Author: skillsbench-import
 */
@FlowComponent
public class FlowCodeSkillOrganizeMessyFilesFileOrganizer {

    /** 手动编排用：把 sourceDir 里的文档按主题分到 outputDir 下的 5 个目录 */
    public static String organize(String sourceDir, String outputDir) throws PythonSkillException {
        if (sourceDir == null || sourceDir.trim().isEmpty()) {
            throw new IllegalArgumentException("file-organizer 需要入参 input（待整理目录）");
        }
        if (outputDir == null || outputDir.trim().isEmpty()) {
            throw new IllegalArgumentException("file-organizer 需要入参 output（输出目录）");
        }
        File tool = SkillPaths.tool("classify_docs.py");
        if (!tool.isFile()) {
            throw new IllegalStateException("分类工具不存在: " + tool.getAbsolutePath());
        }
        String r = PythonBridge.runScript(tool, sourceDir, outputDir);
        JSONObject json = JSON.parseObject(r);
        if (json == null || !json.getBooleanValue("ok")) {
            throw new PythonSkillException("文档分类失败: "
                    + (json == null ? r : json.getString("error")), (String) null);
        }
        return outputDir;
    }

    /**
     * file-organizer
     * FLOW_CODE_SKILL_ORGANIZE_MESSY_FILES_FILE_ORGANIZER
     *
     * @param input  待整理目录
     * @param output 输出目录
     * @result result 输出目录
     */
    @Flow("FLOW_CODE_SKILL_ORGANIZE_MESSY_FILES_FILE_ORGANIZER")
    public void flowCodeSkillOrganizeMessyFilesFileOrganizer(
            String input,
            String output
    ) {
        String result;
        try {
            result = organize(input, output);
        } catch (PythonSkillException e) {
            throw new RuntimeException("file-organizer 技能执行失败: " + e.getMessage(), e);
        }
        FlowEngine.instance().register("result", result);

    }


}
