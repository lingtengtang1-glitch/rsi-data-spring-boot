package com.horsecoder.common.whuTalent.core.test.report;

import com.horsecoder.common.whuTalent.core.flow.report.ChainReport;
import com.horsecoder.common.whuTalent.core.flow.report.ChainRun;
import com.horsecoder.common.whuTalent.core.flow.report.NodeRun;
import com.horsecoder.common.whuTalent.core.flow.report.ReportGenerator;
import com.horsecoder.common.whuTalent.core.flow.report.ReportRenderer;

/**
 * 报告生成演示：构造一条“跑挂了”的编排链，看报告长什么样。
 * <p>
 * 运行方式见项目说明；纯本地，不依赖 Spring、不调 Python。
 */
public class ReportDemo {

    public static void main(String[] args) {
        // 模拟：pdf 提取成功 -> xlsx 参数没绑上失败 -> docx 因为上游失败拿不到输入
        ChainRun run = new ChainRun("view-defaultView", "court-form-filling");

        NodeRun n1 = NodeRun.ok("n1", "pdf",
                "{\"pdf\":\"/root/sc100-blank.pdf\"}",
                "{\"fields\":[\"page1_county\",\"page1_case_name\"]}");
        n1.setFlowId("@com.horsecoder.common.whuTalent.skillTesting.core/FLOW_SKILL_COURT_FORM_FILLING_PDF");
        n1.setDurationMs(1240);

        NodeRun n2 = NodeRun.fail("n2", "xlsx",
                "{}",
                "java.lang.NullPointerException",
                "null",
                "java.lang.NullPointerException\n\tat FlowCodeSkillCourtFormFillingXlsx.flowCode(FlowCodeSkillCourtFormFillingXlsx.java:32)");
        n2.setFlowId("@com.horsecoder.common.whuTalent.skillTesting.core/FLOW_SKILL_EXCELTABLE_IN_PPT_XLSX");
        n2.setDurationMs(85);

        NodeRun n3 = NodeRun.fail("n3", "docx",
                "{\"template\":\"offer_letter.docx\"}",
                "java.io.FileNotFoundException",
                "/root/offer_letter.docx (No such file or directory)",
                "java.io.FileNotFoundException: /root/offer_letter.docx\n\tat FlowCodeSkillOfferLetterGeneratorDocx.flowCode(...)");
        n3.setFlowId("@com.horsecoder.common.whuTalent.skillTesting.core/FLOW_SKILL_OFFER_LETTER_GENERATOR_DOCX");
        n3.setDurationMs(60);

        run.addNode(n1).addNode(n2).addNode(n3)
                .addEdge("n1", "n2")
                .addEdge("n2", "n3");

        ChainReport report = new ReportGenerator().generate(run);

        System.out.println(ReportRenderer.toText(report));
        System.out.println("---------- JSON ----------");
        System.out.println(ReportRenderer.toJson(report));
    }
}
