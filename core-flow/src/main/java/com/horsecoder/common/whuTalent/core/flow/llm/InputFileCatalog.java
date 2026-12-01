package com.horsecoder.common.whuTalent.core.flow.llm;

import java.util.ArrayList;
import java.util.List;

/**
 * 可用的输入文件清单：告诉大模型「磁盘上有什么」，避免它编造路径。
 * <p>
 * 目前是人工维护的清单（只列已确认存在、且对演示有用的文件），
 * 不做递归扫描，避免提示词膨胀。
 */
public class InputFileCatalog {

    /** 一个输入文件 */
    public static class InputFile {
        private final String name;
        private final String path;
        private final String desc;

        public InputFile(String name, String path, String desc) {
            this.name = name;
            this.path = path;
            this.desc = desc;
        }

        public String getName() {
            return name;
        }

        public String getPath() {
            return path;
        }

        public String getDesc() {
            return desc;
        }
    }

    /**
     * 列出可用输入文件（相对 skill-data 的路径）。
     */
    public static List<InputFile> all() {
        List<InputFile> list = new ArrayList<InputFile>();
        list.add(new InputFile("old_pdf", "samples/pdf-excel-diff/old_records.pdf",
                "旧员工名单（PDF 表格）"));
        list.add(new InputFile("current_xlsx", "samples/pdf-excel-diff/current.xlsx",
                "当前员工名单（Excel）"));
        list.add(new InputFile("court_pdf", "dataset/environment/court-form-filling/sc100-blank.pdf",
                "加州小额诉讼表 SC-100（可填写 PDF）"));
        list.add(new InputFile("powerlifting_xlsx", "dataset/environment/powerlifting-coef-calc/openipf_cleaned.xlsx",
                "举重成绩表（含公式）"));
        list.add(new InputFile("embedded_pptx", "dataset/environment/exceltable-in-ppt/input.pptx",
                "内嵌 Excel 的 PPT"));
        list.add(new InputFile("reference_pptx", "dataset/environment/pptx-reference-formatting/Awesome-Agent-Papers.pptx",
                "待改格式的 PPT"));
        list.add(new InputFile("messy_docs_dir", "samples/organize-messy-files",
                "10 篇待整理文档（目录）"));
        list.add(new InputFile("sample_table_pdf", "samples/sample-table.pdf",
                "通用表格 PDF 样例"));
        list.add(new InputFile("sample_xlsx", "samples/sample.xlsx",
                "通用 Excel 样例"));
        list.add(new InputFile("sample_pptx", "samples/sample.pptx",
                "通用 PPT 样例"));
        return list;
    }
}
