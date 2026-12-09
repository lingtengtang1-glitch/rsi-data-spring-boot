package com.horsecoder.common.whuTalent.core.flow.Skills.code;

import cc.eamon.open.flow.core.FlowEngine;
import cc.eamon.open.flow.core.stereotype.Flow;
import cc.eamon.open.flow.spring.FlowComponent;

import java.util.Locale;


/**
 * 技能：powerlifting-coef-calc / powerlifting
 * <p>
 * 来源：skill-data/dataset/skills/powerlifting-coef-calc/powerlifting/SKILL.md
 * <p>
 * 该技能没有 Python 脚本，SKILL.md 里给的是 DOTS（Dynamic Objective Team Scoring）公式，
 * 因此这里用 Java 直接实现，公式与文档一致：
 * <pre>
 *   系数 = 500 / (a·BW⁴ + b·BW³ + c·BW² + d·BW + e)
 *   得分 = 系数 × 总成绩(kg)
 * </pre>
 * 男：BW 限定 [40, 210]；女：BW 限定 [40, 150]，超出按边界值计算。
 * <p>
 * Author: skillsbench-import
 */
@FlowComponent
public class FlowCodeSkillPowerliftingCoefCalcPowerlifting {

    /** 男子系数 */
    private static final double[] MEN = {-0.0000010930, 0.0007391293, -0.1918759221, 24.0900756, -307.75076};
    /** 女子系数 */
    private static final double[] WOMEN = {-0.0000010706, 0.0005158568, -0.1126655495, 13.6175032, -57.96288};

    /**
     * 计算 DOTS 得分。
     *
     * @param sex         "M" / "F"（大小写不敏感；Mx 按男子公式）
     * @param bodyweightKg 体重（kg）
     * @param totalKg      三项总成绩（kg）
     * @return DOTS 得分
     */
    public static double dots(String sex, double bodyweightKg, double totalKg) {
        if (bodyweightKg <= 0 || totalKg <= 0) {
            return 0.0;
        }
        return coefficient(sex, bodyweightKg) * totalKg;
    }

    /**
     * 计算 DOTS 系数（500 / 多项式）。
     */
    public static double coefficient(String sex, double bodyweightKg) {
        boolean female = sex != null && sex.trim().toUpperCase(Locale.ROOT).startsWith("F");
        if (female) {
            double bw = clamp(bodyweightKg, 40.0, 150.0);
            return 500.0 / poly4(WOMEN, bw);
        }
        double bw = clamp(bodyweightKg, 40.0, 210.0);
        return 500.0 / poly4(MEN, bw);
    }

    /** a·x⁴ + b·x³ + c·x² + d·x + e */
    private static double poly4(double[] c, double x) {
        return c[0] * Math.pow(x, 4) + c[1] * Math.pow(x, 3) + c[2] * x * x + c[3] * x + c[4];
    }

    private static double clamp(double v, double lo, double hi) {
        return v < lo ? lo : (v > hi ? hi : v);
    }

    /** 便于编排：返回带一位小数的字符串 */
    public static String dotsText(String sex, double bodyweightKg, double totalKg) {
        return String.format(Locale.ROOT, "%.2f", dots(sex, bodyweightKg, totalKg));
    }

    /**
     * powerlifting
     * FLOW_CODE_SKILL_POWERLIFTING_COEF_CALC_POWERLIFTING
     *
     * @param input 形如 "M,83,600"（性别,体重kg,总成绩kg）
     * @result result DOTS 得分
     */
    @Flow("FLOW_CODE_SKILL_POWERLIFTING_COEF_CALC_POWERLIFTING")
    public void flowCodeSkillPowerliftingCoefCalcPowerlifting(
            String input
    ) {
        String result;
        if (input == null || input.trim().isEmpty()) {
            throw new IllegalArgumentException("powerlifting 技能需要入参 input，格式：性别,体重kg,总成绩kg");
        }
        String[] parts = input.split(",");
        if (parts.length != 3) {
            throw new IllegalArgumentException("入参格式应为 性别,体重kg,总成绩kg，实际：" + input);
        }
        try {
            String sex = parts[0].trim();
            double bw = Double.parseDouble(parts[1].trim());
            double total = Double.parseDouble(parts[2].trim());
            result = dotsText(sex, bw, total);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("体重/总成绩必须是数字，实际：" + input, e);
        }
        FlowEngine.instance().register("result", result);

    }


}
