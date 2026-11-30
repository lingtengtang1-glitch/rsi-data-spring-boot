package com.horsecoder.common.whuTalent.core.flow.Skill.code.tools;

import com.alibaba.fastjson.JSONObject;
import com.horsecoder.common.whuTalent.core.flow.bridge.PythonBridge;
import com.horsecoder.common.whuTalent.core.flow.bridge.PythonSkillException;
import com.horsecoder.common.whuTalent.core.flow.bridge.SkillPaths;

import java.io.File;

/**
 * 文档主题分类归档（包装 skill-data/tools/classify_docs.py）。
 */
public class ToolClassifyDocs {

    /**
     * 把源目录里的文档按主题分到输出目录的若干子目录。
     *
     * @return 输出目录路径
     */
    public static String organize(String srcDir, String outDir) throws PythonSkillException {
        ToolTableDiff.requireArg(srcDir, "srcDir");
        ToolTableDiff.requireArg(outDir, "outDir");

        File tool = SkillPaths.tool("classify_docs.py");
        if (!tool.isFile()) {
            throw new IllegalStateException("工具不存在: " + tool.getAbsolutePath());
        }
        String out = PythonBridge.runScript(tool, srcDir, outDir);
        JSONObject json = ToolTableDiff.parse(out);
        if (!json.getBooleanValue("ok")) {
            throw new PythonSkillException("文档分类失败: " + json.getString("error"), (String) null);
        }
        return outDir;
    }

    private ToolClassifyDocs() {
    }
}
