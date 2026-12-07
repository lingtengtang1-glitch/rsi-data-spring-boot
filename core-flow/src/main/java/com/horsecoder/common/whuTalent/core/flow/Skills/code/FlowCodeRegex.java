package com.horsecoder.common.whuTalent.core.flow.Skills.code;

import cc.eamon.open.flow.core.FlowEngine;
import cc.eamon.open.flow.core.stereotype.Flow;
import cc.eamon.open.flow.spring.FlowComponent;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 正则提取首个运算
 * @cn.edu.whu/FLOW_REGEX
 * <p>
 * Author: horsecoder
 * Email: eamon@horsecoder.com
 */
@FlowComponent
public class FlowCodeRegex {

    /** 匹配形如 "76 + 3 - 20" 里第一个 "76 + 3" */
    private static final Pattern FIRST_OPERATION = Pattern.compile("^\\s*(-?\\d+)\\s*([+\\-])\\s*(-?\\d+)");

    /**
     * 运行
     * FLOW_CODE_REGEX
     *
     * @param expression 算式
     * @result left 左操作数
     * @result right 右操作数
     * @result operator 运算符
     */
    @Flow("FLOW_CODE_REGEX")
    public void flowCodeRun(
            String expression
    ) {
        String text = expression == null ? "" : expression;
        Matcher matcher = FIRST_OPERATION.matcher(text);
        if (!matcher.find()) {
            throw new IllegalArgumentException("无法从算式中提取首个加减运算: " + text);
        }

        Double left = Double.valueOf(matcher.group(1));
        Double right = Double.valueOf(matcher.group(3));
        String operator = matcher.group(2);

        // 出参按 results 的顺序注册：left、right、operator
        FlowEngine.instance().register("left", left);
        FlowEngine.instance().register("right", right);
        FlowEngine.instance().register("operator", operator);
    }
}
