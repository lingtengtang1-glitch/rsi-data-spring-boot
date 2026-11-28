package com.horsecoder.common.whuTalent.core.test.report;

import com.horsecoder.common.whuTalent.core.flow.Skill.code.FlowCodeSkillCourtFormFillingPdf;
import com.horsecoder.common.whuTalent.core.flow.report.ChainRecorder;

import java.io.File;

/**
 * 完整闭环演示：人工编排（按顺序调技能）→ 执行 → 拿到错误报告 → 按建议改 → 重跑。
 * <p>
 * 这一份演示里故意制造两类问题：
 * <ul>
 *   <li>n2：给一个不存在的 PDF → 真实的 "No such file" 失败</li>
 *   <li>n3：拿 n2 的输出继续 → 上游失败导致下游缺输入</li>
 * </ul>
 * <p>
 * 运行参数：-Dskill.python=&lt;venv python&gt; -Dreport.dir=&lt;报告输出目录&gt;
 */
public class ChainDemo {

    private static final String SAMPLE =
            "D:\\skills_research\\rsi-skill-spring-boot\\skill-data\\samples\\sample-blank.pdf";

    public static void main(String[] args) throws Exception {
        ChainRecorder rec = new ChainRecorder("court-form-filling", "demo-01");

        // ① 正常：用真实 PDF 调 pdf 技能
        String out1 = rec.step("n1", "pdf", SAMPLE,
                () -> FlowCodeSkillCourtFormFillingPdf.checkFillable(SAMPLE));

        // ② 故意失败：传一个不存在的文件（模拟"漏了上游产出"或"路径写错"）
        String missing = SAMPLE.replace("sample-blank.pdf", "not-exist.pdf");
        String out2 = rec.step("n2", "pdf", missing,
                () -> FlowCodeSkillCourtFormFillingPdf.checkFillable(missing));

        // ③ 下游：拿 n2 的结果继续，n2 失败 → 这里必然缺输入
        rec.step("n3", "xlsx", String.valueOf(out2), () -> {
            if (out2 == null) {
                throw new IllegalStateException("缺少上游字段清单，无法重算表格");
            }
            return "recalc-ok";
        });

        // ④ 出一份人看的报告
        System.out.println(rec.reportText());

        // ⑤ 同时落盘 txt + json
        String dir = System.getProperty("report.dir", "reports");
        rec.writeReports(new File(dir));
    }
}
