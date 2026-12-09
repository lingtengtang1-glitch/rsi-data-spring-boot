package com.horsecoder.common.whuTalent.core.flow.Skills.code;

import cc.eamon.open.flow.core.FlowEngine;
import cc.eamon.open.flow.core.stereotype.Flow;
import cc.eamon.open.flow.spring.FlowComponent;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.horsecoder.common.whuTalent.core.flow.bridge.PyRunner;

/**
 * Python 技能样板：提取 PPT 内嵌的 Excel。
 * <p>
 * 对应流：@cn.edu.whu/FLOW_PY_PPTX_EMBED_EXTRACT
 * <p>
 * 这个类和已有的 math 技能写法完全一致（@FlowComponent + @Flow + register 输出），
 * 唯一区别是方法体里调用 PythonBridge 执行 skill-data/tools/pptx_embed.py。
 */
@FlowComponent
public class FlowCodePyPptxEmbed {

    /**
     * 提取 PPT 内嵌 Excel
     * FLOW_CODE_PY_PPTX_EMBED_EXTRACT
     *
     * @param pptx   源 PPT 路径
     * @param outDir 输出目录
     * @result xlsxPath 第一个被抽出的 Excel 路径
     */
    @Flow("FLOW_CODE_PY_PPTX_EMBED_EXTRACT")
    public void extract(String pptx, String outDir) {
        JSONObject result = PyRunner.run("tools/pptx_embed.py", "extract", pptx, outDir);

        JSONArray files = result.getJSONArray("files");
        String xlsxPath = (files != null && !files.isEmpty()) ? files.getString(0) : null;

        FlowEngine.instance().register("xlsxPath", xlsxPath);
        FlowEngine.instance().register("count", result.getIntValue("count"));
    }
}
