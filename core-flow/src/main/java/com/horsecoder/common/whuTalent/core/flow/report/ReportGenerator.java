package com.horsecoder.common.whuTalent.core.flow.report;

import java.util.List;

/**
 * 编排问题报告生成器。
 * <p>
 * 输入：一次人工编排的执行记录 {@link ChainRun}（每个技能调用的成功/失败/异常/出参）。
 * 输出：{@link ChainReport}，逐条给出「哪个节点、什么问题、证据、怎么改」。
 * <p>
 * 定位：把执行期的原始信号（异常、空出参、连线关系）翻译成“可照着改”的结论。
 * 规则是确定性的，便于复现实验；后续可在其上叠加 LLM 生成的解释。
 */
public class ReportGenerator {

    private static final int MAX_EVIDENCE = 300;

    public ChainReport generate(ChainRun run) {
        ChainReport report = new ChainReport();
        report.setChainId(run.getChainId());
        report.setTaskId(run.getTaskId());

        List<NodeRun> nodes = run.getNodes();
        int failed = 0;

        for (NodeRun node : nodes) {
            if (!node.isSuccess()) {
                failed++;
                report.addFinding(classifyFailure(node));
            } else if (isBlank(node.getOutput())) {
                report.addFinding(new Finding("warn", FindingCategory.EMPTY_OUTPUT,
                        node.getNodeId(), node.getSkill(),
                        "节点执行成功但结果为空",
                        "输出 = " + node.getOutput(),
                        "检查该技能是否真的产出了结果；若该节点本应产出文件，确认产物路径是否写到了约定的输出目录"));
            }

            // 上游失败导致本节点拿不到输入
            List<String> ups = run.upstreamOf(node.getNodeId());
            for (String up : ups) {
                NodeRun upNode = run.node(up);
                if (upNode != null && !upNode.isSuccess()) {
                    report.addFinding(new Finding("error", FindingCategory.UPSTREAM_FAILED,
                            node.getNodeId(), node.getSkill(),
                            "上游节点失败，导致本节点缺少输入",
                            "上游 " + up + "(" + upNode.getSkill() + ") 失败：" + safe(upNode.getErrorMessage()),
                            "先修复上游节点 " + up + "，本节点通常无需改动")
                            .related(up));
                }
            }

            // 孤立节点（仅对图形编排提示；代码编排里的独立步骤是有意的）
            if (!run.isCodeDriven() && nodes.size() > 1 && !run.isConnected(node.getNodeId())) {
                report.addFinding(new Finding("warn", FindingCategory.ORPHAN_NODE,
                        node.getNodeId(), node.getSkill(),
                        "节点没有连线，执行顺序中不会真正被调用到",
                        "edges 中找不到该节点",
                        "在画布上把它连到链条中（例如作为某个节点的上游/下游），或确认它是否应该被删除"));
            }

            report.addNodeRow(node.getNodeId(), node.getSkill(), node.isSuccess(),
                    node.getDurationMs(), brief(node.getOutput()));
        }

        report.setTotalNodes(nodes.size());
        report.setFailedNodes(failed);
        report.setVerdict(failed > 0 ? "failed" : "passed");
        report.setSummary(buildSummary(nodes, failed, report));
        return report;
    }

    /** 把一次节点失败归类，并给出针对性修复建议 */
    private Finding classifyFailure(NodeRun node) {
        String type = safe(node.getErrorType());
        String msg = safe(node.getErrorMessage());
        String stack = safe(node.getStackTrace());
        // 关键词匹配用「消息 + 堆栈」：Python 的异常类型往往在完整输出末尾，消息里可能被截断
        String all = msg + "\n" + stack;

        // 1) 技能流程找不到
        if (contains(type, "FlowNotFoundException") || contains(msg, "流程未找到")) {
            return new Finding("error", FindingCategory.SKILL_NOT_FOUND,
                    node.getNodeId(), node.getSkill(),
                    "调用的技能流程不存在",
                    truncate(msg + " | " + oneLine(stack)),
                    "三查：①流程 id 与域名是否写错；②对应的 flow-*.json 是否在 classpath 的 flow/ 目录下；"
                            + "③节点 reference 是否写成裸名（如 FLOW_CODE_XXX），不要带域名");
        }

        // 1.5) 缺输入文件（必须排在 CONFIG_ERROR 前面：Python 堆栈里也会出现 skill-data 路径）
        if (contains(all, "No such file") || contains(all, "FileNotFound")
                || contains(all, "文件不存在") || contains(all, "找不到文件")) {
            return new Finding("error", FindingCategory.INPUT_MISSING,
                    node.getNodeId(), node.getSkill(),
                    "技能需要的前置文件不存在",
                    truncate(msg),
                    "检查该节点的输入路径是否写对；若该文件应由上游产出，说明缺少上游步骤或上游没跑成功");
        }

        // 1.6) 运行环境没配好（只认明确的配置错误，避免被堆栈路径误伤）
        if (contains(all, "找不到 skill-data 目录") || contains(all, "技能脚本不存在")) {
            return new Finding("error", FindingCategory.CONFIG_ERROR,
                    node.getNodeId(), node.getSkill(),
                    "运行环境没配好：找不到技能数据目录或脚本",
                    truncate(msg),
                    "确认 skill-data 目录存在并位于工程根目录；或用 -Dskill.dataset=<路径> 指定；"
                            + "同时检查 -Dskill.python 是否指向装好依赖的 Python");
        }

        // 2) 入参没绑上
        if (contains(type, "NullPointerException")
                || contains(all, "NullPointerException")
                || contains(all, "结果不存在")
                || contains(all, "节点结果")
                || contains(all, "缺少参数")
                || contains(all, "需要入参")
                || (contains(type, "IllegalArgumentException") && contains(all, "参数"))) {
            return new Finding("error", FindingCategory.PARAM_MISSING,
                    node.getNodeId(), node.getSkill(),
                    "技能入参没有绑定（空值导致空指针/无结果）",
                    truncate(type + ": " + msg + " | " + oneLine(stack)),
                    "给节点 " + node.getNodeId() + " 补上入参：在画布上填写参数，"
                            + "或在上游插入一个能产出该参数的节点；同时确认节点 params 的名字与技能方法参数名一致");
        }

        // 4) 技能自身执行错误
        return new Finding("error", FindingCategory.SKILL_ERROR,
                node.getNodeId(), node.getSkill(),
                "技能执行报错（可能不是编排问题）",
                truncate(type + ": " + msg),
                "先看堆栈定位技能内部逻辑；若该技能对当前输入本身不适用，考虑换用其它技能或标记为技能缺陷");
    }

    private String buildSummary(List<NodeRun> nodes, int failed, ChainReport report) {
        if (nodes.isEmpty()) {
            return "编排为空：没有任何节点";
        }
        if (failed == 0) {
            return "全部 " + nodes.size() + " 个节点执行成功";
        }
        // 根因：取第一条 error 级发现
        for (Finding f : report.getFindings()) {
            if ("error".equals(f.getLevel()) && f.getNodeId() != null) {
                return nodes.size() + " 个节点中 " + failed + " 个失败；根因定位在 "
                        + f.getNodeId() + "(" + safe(f.getSkill()) + ")：" + f.getTitle();
            }
        }
        return nodes.size() + " 个节点中 " + failed + " 个失败";
    }

    private static String brief(String s) {
        if (s == null) {
            return "";
        }
        return s.length() <= 80 ? s : s.substring(0, 80) + "...";
    }

    private static String oneLine(String stack) {
        if (stack == null) {
            return "";
        }
        int idx = stack.indexOf('\n');
        return idx > 0 ? stack.substring(0, idx) : stack;
    }

    private static String truncate(String s) {
        if (s == null) {
            return "";
        }
        return s.length() <= MAX_EVIDENCE ? s : s.substring(0, MAX_EVIDENCE) + "...";
    }

    private static boolean contains(String s, String kw) {
        return s != null && s.contains(kw);
    }

    private static boolean isBlank(String s) {
        return s == null || s.trim().isEmpty();
    }

    private static String safe(String s) {
        return s == null ? "" : s;
    }
}
