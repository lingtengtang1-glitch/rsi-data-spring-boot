package com.horsecoder.common.whuTalent.core.flow.Skill.code.tools;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.horsecoder.common.whuTalent.core.flow.bridge.PythonBridge;
import com.horsecoder.common.whuTalent.core.flow.bridge.PythonSkillException;
import com.horsecoder.common.whuTalent.core.flow.bridge.SkillPaths;

import java.io.File;

/**
 * 表格差异比对（包装 skill-data/tools/table_diff.py）。
 * <p>
 * 为什么要有这一层：大模型生成的编排代码只应该调用「普通 Java 方法」，
 * 不应该去拼 PythonBridge + 解析 JSON。
 */
public class ToolTableDiff {

    /**
     * 比对 PDF 提取出的表格 JSON 与 Excel。
     *
     * @param tablesJson pdf.extractTables 的输出
     * @param xlsx       当前 Excel 文件
     * @param outJson    差异结果输出路径
     * @return 一句话摘要，例如 "PDF 4 行 / Excel 4 行；删除 1，新增 1，修改 1 处"
     */
    public static String compare(String tablesJson, String xlsx, String outJson)
            throws PythonSkillException {
        requireArg(tablesJson, "tablesJson");
        requireArg(xlsx, "xlsx");
        requireArg(outJson, "outJson");

        File tool = SkillPaths.tool("table_diff.py");
        if (!tool.isFile()) {
            throw new IllegalStateException("比对工具不存在: " + tool.getAbsolutePath());
        }
        String out = PythonBridge.runScript(tool, tablesJson, xlsx, outJson);
        JSONObject json = parse(out);
        if (!json.getBooleanValue("ok")) {
            throw new PythonSkillException("比对失败: " + json.getString("error"), (String) null);
        }
        return json.getString("summary");
    }

    static JSONObject parse(String text) throws PythonSkillException {
        try {
            JSONObject json = JSON.parseObject(text);
            if (json == null) {
                throw new PythonSkillException("工具返回为空", (String) text);
            }
            return json;
        } catch (PythonSkillException e) {
            throw e;
        } catch (Exception e) {
            throw new PythonSkillException("工具返回的不是合法 JSON: " + text, (String) text);
        }
    }

    static void requireArg(String v, String name) {
        if (v == null || v.trim().isEmpty()) {
            throw new IllegalArgumentException("缺少参数 " + name);
        }
    }

    private ToolTableDiff() {
    }
}
