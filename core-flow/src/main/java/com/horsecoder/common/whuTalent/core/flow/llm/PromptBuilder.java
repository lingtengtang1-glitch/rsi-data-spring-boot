package com.horsecoder.common.whuTalent.core.flow.llm;

import com.horsecoder.common.whuTalent.core.flow.codegen.catalog.SkillMethodCatalog;
import com.horsecoder.common.whuTalent.core.flow.experience.AntiPatternCard;
import com.horsecoder.common.whuTalent.core.flow.experience.ExperienceCard;
import com.horsecoder.common.whuTalent.core.flow.experience.ExperienceRetriever;
import com.horsecoder.common.whuTalent.core.flow.experience.ExperienceStore;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

/**
 * 提示词构建：把「规则 + 技能目录 + 可用文件 + 经验正例/反例 + 模板 + 用户需求」拼成 system/user 两段。
 */
@Component
public class PromptBuilder {

    @Autowired
    private ExperienceStore experienceStore;

    @Autowired
    private ExperienceRetriever experienceRetriever;

    /** 一次生成的提示词 */
    public static class Prompt {
        private final String system;
        private final String user;
        private final int patternCount;
        private final int antiPatternCount;

        public Prompt(String system, String user, int patternCount, int antiPatternCount) {
            this.system = system;
            this.user = user;
            this.patternCount = patternCount;
            this.antiPatternCount = antiPatternCount;
        }

        public String getSystem() {
            return system;
        }

        public String getUser() {
            return user;
        }

        public int getPatternCount() {
            return patternCount;
        }

        public int getAntiPatternCount() {
            return antiPatternCount;
        }

        public int length() {
            return system.length() + user.length();
        }
    }

    /** 按需求构建提示词 */
    public Prompt build(String requirement, String className, String taskName) {
        List<ExperienceCard> patterns = experienceRetriever.topPatterns(requirement, 2);
        List<AntiPatternCard> antis = experienceRetriever.topAntiPatternsWithFallback(requirement, 2);
        return new Prompt(system(className, taskName), user(requirement, patterns, antis),
                patterns.size(), antis.size());
    }

    // ==================== system ====================

    public String system(String className, String taskName) {
        StringBuilder sb = new StringBuilder();
        sb.append("你是一个技能编排器。你的唯一任务：把用户的自然语言需求，翻译成一个 Java 编排类源码。\n\n");

        sb.append("== 通用规则 ==\n");
        sb.append(experienceStore.getRules());
        sb.append("\n\n");

        sb.append("== 可调用方法清单（只能用这些） ==\n");
        for (Map<String, Object> m : SkillMethodCatalog.all()) {
            sb.append("- ").append(m.get("id")).append("  |  ")
                    .append(m.get("signature")).append("\n");
            sb.append("    说明: ").append(m.get("description")).append("\n");
            sb.append("    参数: ").append(renderParams(m.get("params")));
            sb.append("  类: ").append(m.get("className")).append(".").append(m.get("method")).append("\n");
        }
        sb.append("\n");

        sb.append("== 输出要求 ==\n");
        sb.append("1. 只输出一个 public class，类名必须是 ").append(className).append("\n");
        sb.append("2. 只允许 import 这些包：").append(JavaTaskTemplate.ALLOWED_IMPORTS).append("\n");
        sb.append("3. 类名固定、name() 必须返回 \"").append(taskName).append("\"\n");
        sb.append("4. graph() 里的节点 id 必须与 run() 中 rec.step 的第一个参数完全一致\n");
        sb.append("5. lambda 里引用的局部变量必须声明为 final\n");
        sb.append("6. 所有路径用 new File(SkillPaths.root(), \"相对路径\").getAbsolutePath() 生成绝对路径\n");
        sb.append("7. 直接输出 Java 源码，不要用 markdown 代码块，不要任何解释文字\n\n");

        sb.append("== Java 模板骨架 ==\n");
        sb.append(JavaTaskTemplate.skeleton(className, taskName));
        return sb.toString();
    }

    // ==================== user ====================

    public String user(String requirement, List<ExperienceCard> patterns, List<AntiPatternCard> antis) {
        StringBuilder sb = new StringBuilder();

        sb.append("== 可用输入文件（路径相对 skill-data） ==\n");
        for (InputFileCatalog.InputFile f : InputFileCatalog.all()) {
            sb.append("- ").append(f.getName()).append(": ").append(f.getPath())
                    .append("  （").append(f.getDesc()).append("）\n");
        }
        sb.append("\n");

        sb.append("== 参考经验（正例） ==\n");
        if (patterns.isEmpty()) {
            sb.append("（无匹配的正例）\n");
        } else {
            int i = 1;
            for (ExperienceCard c : patterns) {
                sb.append("【正例").append(i++).append("】").append(c.getTitle()).append("\n");
                int step = 1;
                for (ExperienceCard.Step s : c.getSteps()) {
                    sb.append("  ").append(step++).append(". ").append(s.getOp())
                            .append("  —— ").append(s.getWhy()).append("\n");
                }
                if (c.getGraphShape() != null && !c.getGraphShape().isEmpty()) {
                    sb.append("  图形形态: ").append(c.getGraphShape()).append("\n");
                }
                if (!c.getPitfalls().isEmpty()) {
                    sb.append("  注意事项:\n");
                    for (String p : c.getPitfalls()) {
                        sb.append("   - ").append(p).append("\n");
                    }
                }
            }
        }
        sb.append("\n");

        sb.append("== 需要避免的错误（反例） ==\n");
        if (antis.isEmpty()) {
            sb.append("（无反例）\n");
        } else {
            for (AntiPatternCard c : antis) {
                sb.append("【反例】").append(c.getFindingCategory()).append(" - ").append(c.getTitle()).append("\n");
                if (c.getSymptom() != null) {
                    sb.append("  现象: ").append(c.getSymptom()).append("\n");
                }
                for (AntiPatternCard.Cause cause : c.getCauses()) {
                    sb.append("  原因: ").append(cause.getPattern())
                            .append(" → 修法: ").append(cause.getFix()).append("\n");
                }
                if (c.getExample() != null) {
                    sb.append("  错误写法: ").append(c.getExample().getBad()).append("\n");
                    sb.append("  正确写法: ").append(c.getExample().getGood()).append("\n");
                }
            }
        }
        sb.append("\n");

        sb.append("== 用户需求 ==\n");
        sb.append(requirement == null ? "" : requirement.trim()).append("\n");
        return sb.toString();
    }

    private static String renderParams(Object params) {
        StringBuilder sb = new StringBuilder();
        if (params instanceof List) {
            List<?> list = (List<?>) params;
            for (int i = 0; i < list.size(); i++) {
                Map<?, ?> p = (Map<?, ?>) list.get(i);
                if (i > 0) {
                    sb.append(", ");
                }
                sb.append(p.get("name")).append("(").append(p.get("type"));
                if (Boolean.TRUE.equals(p.get("required"))) {
                    sb.append(",必填");
                }
                sb.append(")");
            }
        }
        return sb.toString();
    }
}
