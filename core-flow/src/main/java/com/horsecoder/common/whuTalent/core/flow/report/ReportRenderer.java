package com.horsecoder.common.whuTalent.core.flow.report;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.serializer.SerializerFeature;

/**
 * 把 {@link ChainReport} 渲染成两种形式：
 * <ul>
 *   <li>{@link #toText(ChainReport)}：给人看的纯文本，直接贴进日志或控制台</li>
 *   <li>{@link #toJson(ChainReport)}：给前端/接口用的 JSON</li>
 * </ul>
 */
public class ReportRenderer {

    /** 给人看的报告 */
    public static String toText(ChainReport r) {
        StringBuilder sb = new StringBuilder();
        sb.append("========== 编排执行报告 ==========\n");
        sb.append("任务: ").append(nvl(r.getTaskId())).append('\n');
        sb.append("编排: ").append(nvl(r.getChainId())).append('\n');
        sb.append("结论: ").append("failed".equals(r.getVerdict()) ? "失败" : "通过")
                .append("（").append(r.getTotalNodes()).append(" 个节点，失败 ").append(r.getFailedNodes()).append(" 个）\n");
        sb.append("摘要: ").append(nvl(r.getSummary())).append('\n');

        sb.append("\n---------- 节点执行 ----------\n");
        if (r.getNodeTable().isEmpty()) {
            sb.append("  (无节点)\n");
        }
        for (java.util.Map<String, Object> row : r.getNodeTable()) {
            sb.append(String.format("  %-6s %-28s %-4s %6sms  %s%n",
                    nvl(str(row.get("nodeId"))),
                    nvl(str(row.get("skill"))),
                    str(row.get("status")),
                    str(row.get("durationMs")),
                    nvl(str(row.get("output")))));
        }

        sb.append("\n---------- 问题清单 ----------\n");
        if (r.getFindings().isEmpty()) {
            sb.append("  未发现编排问题。\n");
        }
        int i = 0;
        for (Finding f : r.getFindings()) {
            i++;
            sb.append(String.format("[%d] [%s] %s  %s%n", i, f.getLevel().toUpperCase(), f.getCategory(), f.getTitle()));
            if (f.getNodeId() != null) {
                sb.append("    节点: ").append(f.getNodeId());
                if (f.getSkill() != null) {
                    sb.append(" (").append(f.getSkill()).append(')');
                }
                sb.append('\n');
            }
            if (f.getRelated() != null && !f.getRelated().isEmpty()) {
                sb.append("    关联: ").append(f.getRelated()).append('\n');
            }
            sb.append("    证据: ").append(nvl(f.getEvidence())).append('\n');
            sb.append("    建议: ").append(nvl(f.getFix())).append('\n');
        }
        sb.append("================================\n");
        return sb.toString();
    }

    /** 给接口/前端用的 JSON */
    public static String toJson(ChainReport r) {
        return JSON.toJSONString(r, SerializerFeature.PrettyFormat, SerializerFeature.WriteMapNullValue);
    }

    private static String str(Object o) {
        return o == null ? "" : String.valueOf(o);
    }

    private static String nvl(String s) {
        return s == null ? "" : s;
    }
}
