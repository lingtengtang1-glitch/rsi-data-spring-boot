package com.horsecoder.common.whuTalent.core.flow.Skill.code.tools;

import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.horsecoder.common.whuTalent.core.flow.bridge.PythonBridge;
import com.horsecoder.common.whuTalent.core.flow.bridge.PythonSkillException;
import com.horsecoder.common.whuTalent.core.flow.bridge.SkillPaths;

import java.io.File;

/**
 * PPT 内嵌 Excel 读写（包装 skill-data/tools/pptx_embed.py）。
 */
public class ToolPptxEmbed {

    /**
     * 从 pptx 中提取内嵌的 Excel 表格。
     *
     * @param pptx   源 PPT
     * @param outDir 解压输出目录
     * @return 第一个内嵌 Excel 的路径
     */
    public static String extract(String pptx, String outDir) throws PythonSkillException {
        ToolTableDiff.requireArg(pptx, "pptx");
        ToolTableDiff.requireArg(outDir, "outDir");

        File tool = SkillPaths.tool("pptx_embed.py");
        if (!tool.isFile()) {
            throw new IllegalStateException("工具不存在: " + tool.getAbsolutePath());
        }
        String out = PythonBridge.runScript(tool, "extract", pptx, outDir);
        JSONObject json = ToolTableDiff.parse(out);
        if (!json.getBooleanValue("ok")) {
            throw new PythonSkillException("提取内嵌表格失败: " + json.getString("error"), (String) null);
        }
        JSONArray files = json.getJSONArray("files");
        if (files == null || files.isEmpty()) {
            throw new PythonSkillException("没有提取到内嵌 Excel", (String) null);
        }
        return files.getString(0);
    }

    /**
     * 把新的 Excel 写回 pptx。
     *
     * @return 新 pptx 路径
     */
    public static String replace(String pptx, String xlsx, String outPptx)
            throws PythonSkillException {
        ToolTableDiff.requireArg(pptx, "pptx");
        ToolTableDiff.requireArg(xlsx, "xlsx");
        ToolTableDiff.requireArg(outPptx, "outPptx");

        File tool = SkillPaths.tool("pptx_embed.py");
        if (!tool.isFile()) {
            throw new IllegalStateException("工具不存在: " + tool.getAbsolutePath());
        }
        String out = PythonBridge.runScript(tool, "replace", pptx, xlsx, outPptx);
        JSONObject json = ToolTableDiff.parse(out);
        if (!json.getBooleanValue("ok")) {
            throw new PythonSkillException("写回 PPT 失败: " + json.getString("error"), (String) null);
        }
        return outPptx;
    }

    private ToolPptxEmbed() {
    }
}
