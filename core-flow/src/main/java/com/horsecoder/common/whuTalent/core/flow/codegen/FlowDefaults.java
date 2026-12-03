package com.horsecoder.common.whuTalent.core.flow.codegen;

import cc.eamon.open.flow.config.flow.FlowConfig;
import cc.eamon.open.flow.config.flow.node.FlowParamConfig;
import com.horsecoder.common.whuTalent.core.flow.bridge.SkillPaths;

import java.io.File;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 流程参数的默认值：按参数名映射到仓库里的样例文件。
 * <p>
 * 用途：前端只点「运行」时不传参数，这里给出可执行的默认值；
 * 生成、修复、手动运行三处共用，保证行为一致。
 */
public class FlowDefaults {

    /** 为一组参数生成默认值（未提供的才填） */
    public static Map<String, Object> fill(FlowConfig flow, String tag, Map<String, Object> given) {
        Map<String, Object> params = new LinkedHashMap<String, Object>();
        File work = new File(new File(SkillPaths.root(), "reports"), "run-" + tag);
        work.mkdirs();
        if (flow.getParams() != null) {
            for (FlowParamConfig p : flow.getParams()) {
                String name = p.getName();
                Object value = given != null && given.containsKey(name) ? given.get(name) : valueOf(name, work);
                params.put(name, value);
            }
        }
        return params;
    }

    /** 单个参数的默认值 */
    public static Object valueOf(String name, File work) {
        String n = name == null ? "" : name;
        if ("pdfPath".equals(n)) {
            return new File(SkillPaths.root(), "samples/pdf-excel-diff/old_records.pdf").getAbsolutePath();
        }
        if ("xlsxPath".equals(n)) {
            return new File(SkillPaths.root(), "samples/pdf-excel-diff/current.xlsx").getAbsolutePath();
        }
        if ("pptx".equals(n) || "pptxPath".equals(n)) {
            return new File(SkillPaths.root(), "dataset/environment/exceltable-in-ppt/input.pptx").getAbsolutePath();
        }
        if ("docxPath".equals(n)) {
            return new File(SkillPaths.root(), "samples/sample.docx").getAbsolutePath();
        }
        if ("srcDir".equals(n)) {
            return new File(SkillPaths.root(), "samples/organize-messy-files").getAbsolutePath();
        }
        if ("sex".equals(n)) {
            return "M";
        }
        if ("bodyweightKg".equals(n)) {
            return "83";
        }
        if ("totalKg".equals(n)) {
            return "600";
        }
        return new File(work, n).getAbsolutePath();
    }

    private FlowDefaults() {
    }
}
