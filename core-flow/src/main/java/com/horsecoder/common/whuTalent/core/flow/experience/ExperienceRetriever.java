package com.horsecoder.common.whuTalent.core.flow.experience;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * 经验检索：按需求文本给经验卡打分，取最相关的 top-k。
 * <p>
 * 打分规则（简单可解释）：
 * <ul>
 *   <li>关键词命中：每命中一个 +2</li>
 *   <li>技能前缀命中：卡片的技能前缀（pdf/xlsx/pptx/docx/...)出现在需求里，每个 +3</li>
 * </ul>
 * 只返回得分大于 0 的卡片，保持原有顺序作为同分时的次序。
 */
@Component
public class ExperienceRetriever {

    private static final int KEYWORD_WEIGHT = 2;
    private static final int SKILL_WEIGHT = 3;

    @Autowired
    private ExperienceStore store;

    /** 最相关的正例 */
    public List<ExperienceCard> topPatterns(String requirement, int k) {
        String req = lower(requirement);
        List<Scored<ExperienceCard>> scored = new ArrayList<Scored<ExperienceCard>>();
        for (ExperienceCard c : store.getPatterns()) {
            int s = scorePattern(c, req);
            if (s > 0) {
                scored.add(new Scored<ExperienceCard>(c, s));
            }
        }
        return top(scored, k);
    }

    /** 最相关的反例 */
    public List<AntiPatternCard> topAntiPatterns(String requirement, int k) {
        String req = lower(requirement);
        List<Scored<AntiPatternCard>> scored = new ArrayList<Scored<AntiPatternCard>>();
        for (AntiPatternCard c : store.getAntiPatterns()) {
            int s = scoreAnti(c, req);
            if (s > 0) {
                scored.add(new Scored<AntiPatternCard>(c, s));
            }
        }
        return top(scored, k);
    }

    /** 最相关的反例；不足 k 张时用最常见的反例补足（INPUT_MISSING / PARAM_MISSING 等） */
    public List<AntiPatternCard> topAntiPatternsWithFallback(String requirement, int k) {
        List<AntiPatternCard> matched = topAntiPatterns(requirement, k);
        if (matched.size() >= k) {
            return matched;
        }
        List<AntiPatternCard> result = new ArrayList<AntiPatternCard>(matched);
        String[] fallbackIds = {"anti-input-missing", "anti-param-missing", "anti-config-error"};
        for (String id : fallbackIds) {
            if (result.size() >= k) {
                break;
            }
            for (AntiPatternCard c : store.getAntiPatterns()) {
                if (id.equals(c.getId()) && !contains(result, c)) {
                    result.add(c);
                }
            }
        }
        return result;
    }

    private static boolean contains(List<AntiPatternCard> list, AntiPatternCard c) {
        for (AntiPatternCard x : list) {
            if (x.getId() != null && x.getId().equals(c.getId())) {
                return true;
            }
        }
        return false;
    }

    /** 正例得分 */
    public int scorePattern(ExperienceCard c, String lowerReq) {
        int score = 0;
        for (String kw : c.getKeywords()) {
            if (!kw.isEmpty() && lowerReq.contains(kw.toLowerCase(Locale.ROOT))) {
                score += KEYWORD_WEIGHT;
            }
        }
        for (String token : skillTokens(c.getSkills())) {
            if (lowerReq.contains(token)) {
                score += SKILL_WEIGHT;
            }
        }
        return score;
    }

    /** 反例得分 */
    public int scoreAnti(AntiPatternCard c, String lowerReq) {
        int score = 0;
        for (String kw : c.getKeywords()) {
            if (!kw.isEmpty() && lowerReq.contains(kw.toLowerCase(Locale.ROOT))) {
                score += KEYWORD_WEIGHT;
            }
        }
        if (c.getFindingCategory() != null
                && lowerReq.contains(c.getFindingCategory().toLowerCase(Locale.ROOT))) {
            score += SKILL_WEIGHT;
        }
        return score;
    }

    // ==================== 内部 ====================

    private static Set<String> skillTokens(List<String> skills) {
        Set<String> tokens = new LinkedHashSet<String>();
        for (String s : skills) {
            int dot = s.indexOf('.');
            String token = dot > 0 ? s.substring(0, dot) : s;
            if (!token.isEmpty()) {
                tokens.add(token.toLowerCase(Locale.ROOT));
            }
        }
        return tokens;
    }

    private static String lower(String s) {
        return s == null ? "" : s.toLowerCase(Locale.ROOT);
    }

    private static <T> List<T> top(List<Scored<T>> scored, int k) {
        Collections.sort(scored, new Comparator<Scored<T>>() {
            public int compare(Scored<T> a, Scored<T> b) {
                return Integer.compare(b.score, a.score);
            }
        });
        List<T> result = new ArrayList<T>();
        for (int i = 0; i < scored.size() && i < k; i++) {
            result.add(scored.get(i).item);
        }
        return result;
    }

    /** 带分数的条目 */
    private static class Scored<T> {
        final T item;
        final int score;

        Scored(T item, int score) {
            this.item = item;
            this.score = score;
        }
    }
}
