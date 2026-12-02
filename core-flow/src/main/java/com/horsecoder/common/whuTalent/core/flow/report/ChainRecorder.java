package com.horsecoder.common.whuTalent.core.flow.report;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * 编排记录器：把你的「按顺序调用技能」变成一份可读的错误报告。
 * <p>
 * 用法：
 * <pre>
 * ChainRecorder rec = new ChainRecorder("court-form-filling", "try-01");
 *
 * String out1 = rec.step("n1", "pdf", pdfPath, () -&gt; SkillPdf.check(pdfPath));
 * String out2 = rec.step("n2", "xlsx", out1,     () -&gt; SkillXlsx.recalc(out1));
 * String out3 = rec.step("n3", "docx", docxPath, () -&gt; SkillDocx.unpack(docxPath, dir));
 *
 * System.out.println(rec.reportText());
 * rec.writeReports(new File("reports"));
 * </pre>
 * <p>
 * 特点：
 * <ul>
 *   <li>自动把每一步串联成链（n1→n2→n3），报告能判断"上游失败导致下游缺输入"</li>
 *   <li>某一步抛异常时**不会中断**后续记录（默认继续执行，便于一次拿到多个问题）</li>
 *   <li>异常类型/消息/堆栈自动进报告作为证据</li>
 * </ul>
 */
public class ChainRecorder {

    /** 一步技能调用 */
    public interface StepAction {
        Object run() throws Exception;
    }

    private final ChainRun run;
    private final List<String> order = new ArrayList<String>();
    private String lastNodeId;

    public ChainRecorder(String taskId, String chainId) {
        this.run = new ChainRun(chainId, taskId);
        this.run.setCodeDriven(true);
    }

    /** 手动补一条连线（默认按调用顺序自动串联，通常不需要） */
    public ChainRecorder link(String fromNodeId, String toNodeId) {
        run.addEdge(fromNodeId, toNodeId);
        return this;
    }

    /**
     * 断开自动串联：下一个 step 不会和上一个节点建立上下游关系。
     * <p>
     * 用于「这一步与前面失败无关」的场景，避免报告误报 UPSTREAM_FAILED。
     */
    public ChainRecorder newBranch() {
        this.lastNodeId = null;
        return this;
    }

    /**
     * 执行并记录一步。
     *
     * @param nodeId 节点 id（你在编排里给这一步起的名字）
     * @param skill  技能名（如 pdf / xlsx / docx）
     * @param input  这一步的输入描述（路径或上游输出，进报告当证据）
     * @param action 真正调用技能的代码
     * @return 成功的返回值（字符串）；失败返回 null
     */
    public String step(String nodeId, String skill, String input, StepAction action) {
        long start = System.currentTimeMillis();
        NodeRun node;
        String output = null;
        try {
            Object result = action.run();
            output = result == null ? null : String.valueOf(result);
            node = NodeRun.ok(nodeId, skill, input, output);
            node.setDurationMs(System.currentTimeMillis() - start);
        } catch (Throwable t) {
            node = NodeRun.fail(nodeId, skill, input,
                    t.getClass().getName(), t.getMessage(), stackOf(t));
            node.setDurationMs(System.currentTimeMillis() - start);
        }
        append(node);
        return node.isSuccess() ? output : null;
    }

    /** 手动记录一次失败（例如你在编排里自己做的检查） */
    public ChainRecorder stepFailed(String nodeId, String skill, String input, String title, String evidence) {
        NodeRun node = NodeRun.fail(nodeId, skill, input, null, title + ": " + evidence, null);
        append(node);
        return this;
    }

    /** 手动记录一次成功（例如调用的是非技能代码） */
    public ChainRecorder stepOk(String nodeId, String skill, String input, String output) {
        append(NodeRun.ok(nodeId, skill, input, output));
        return this;
    }

    /** 生成报告 */
    public ChainReport report() {
        return new ReportGenerator().generate(run);
    }

    /** 生成人看的文本报告 */
    public String reportText() {
        return ReportRenderer.toText(report());
    }

    /** 生成 JSON 报告 */
    public String reportJson() {
        return ReportRenderer.toJson(report());
    }

    /**
     * 把 txt + json 两份报告写到目录下，文件名用编排 id 命名。
     *
     * @return 生成的 txt 报告文件
     */
    public File writeReports(File dir) throws IOException {
        if (dir != null && !dir.isDirectory()) {
            dir.mkdirs();
        }
        String base = (run.getChainId() == null ? "chain" : run.getChainId());
        File txt = new File(dir, base + ".report.txt");
        File json = new File(dir, base + ".report.json");
        write(txt, reportText());
        write(json, reportJson());
        System.out.println("[ChainRecorder] 报告已写入: " + txt.getAbsolutePath());
        System.out.println("[ChainRecorder] 报告已写入: " + json.getAbsolutePath());
        return txt;
    }

    public ChainRun getRun() {
        return run;
    }

    // ==================== 内部 ====================

    private void append(NodeRun node) {
        run.addNode(node);
        if (lastNodeId != null) {
            run.addEdge(lastNodeId, node.getNodeId());
        }
        order.add(node.getNodeId());
        lastNodeId = node.getNodeId();
        logStep(node);
    }

    /** 每步执行时打一行日志，方便在控制台（IDEA）直接看到进度 */
    private static void logStep(NodeRun node) {
        if (!Boolean.parseBoolean(System.getProperty("skill.log.steps", "true"))) {
            return;
        }
        StringBuilder sb = new StringBuilder();
        sb.append("[step] ").append(node.getNodeId())
                .append(" | ").append(node.getSkill())
                .append(" | ").append(node.isSuccess() ? "OK" : "FAIL")
                .append(" | ").append(node.getDurationMs()).append("ms");
        if (node.isSuccess()) {
            sb.append(" | out=").append(brief(node.getOutput()));
        } else {
            sb.append(" | ").append(node.getErrorType()).append(": ").append(brief(node.getErrorMessage()));
        }
        System.out.println(sb.toString());
    }

    private static String brief(String s) {
        if (s == null) {
            return "";
        }
        String t = s.replace("\n", " \\n ").trim();
        return t.length() <= 120 ? t : t.substring(0, 120) + "...";
    }

    private static String stackOf(Throwable t) {
        StringWriter sw = new StringWriter();
        t.printStackTrace(new PrintWriter(sw));
        String s = sw.toString();
        // Python 技能的完整堆栈单独带出来，Java 侧异常消息可能是截断的
        if (t instanceof com.horsecoder.common.whuTalent.core.flow.bridge.PythonSkillException) {
            String tb = ((com.horsecoder.common.whuTalent.core.flow.bridge.PythonSkillException) t).getTraceback();
            if (tb != null && !tb.isEmpty()) {
                s = s + "\n--- python traceback ---\n" + tb;
            }
        }
        return s.length() > 4000 ? s.substring(0, 4000) + "..." : s;
    }

    private static void write(File file, String content) throws IOException {
        Writer w = new OutputStreamWriter(new FileOutputStream(file), StandardCharsets.UTF_8);
        try {
            w.write(content);
        } finally {
            w.close();
        }
    }
}
