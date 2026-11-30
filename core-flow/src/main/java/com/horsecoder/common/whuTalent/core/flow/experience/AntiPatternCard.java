package com.horsecoder.common.whuTalent.core.flow.experience;

import java.util.ArrayList;
import java.util.List;

/**
 * 反例经验卡：从错误报告提炼的「现象 → 原因 → 修法」。
 */
public class AntiPatternCard {

    private String id;
    /** 对应报告里的 FindingCategory */
    private String findingCategory;
    private String title;
    /** 用于按需求/错误描述检索的关键词 */
    private List<String> keywords = new ArrayList<String>();
    private String symptom;
    private List<Cause> causes = new ArrayList<Cause>();
    private Example example;

    /** 一种典型原因与修法 */
    public static class Cause {
        private String pattern;
        private String fix;

        public Cause() {
        }

        public Cause(String pattern, String fix) {
            this.pattern = pattern;
            this.fix = fix;
        }

        public String getPattern() {
            return pattern;
        }

        public void setPattern(String pattern) {
            this.pattern = pattern;
        }

        public String getFix() {
            return fix;
        }

        public void setFix(String fix) {
            this.fix = fix;
        }
    }

    /** 真实的正反例对照 */
    public static class Example {
        private String bad;
        private String good;

        public String getBad() {
            return bad;
        }

        public void setBad(String bad) {
            this.bad = bad;
        }

        public String getGood() {
            return good;
        }

        public void setGood(String good) {
            this.good = good;
        }
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getFindingCategory() {
        return findingCategory;
    }

    public void setFindingCategory(String findingCategory) {
        this.findingCategory = findingCategory;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public List<String> getKeywords() {
        return keywords;
    }

    public void setKeywords(List<String> keywords) {
        this.keywords = keywords;
    }

    public String getSymptom() {
        return symptom;
    }

    public void setSymptom(String symptom) {
        this.symptom = symptom;
    }

    public List<Cause> getCauses() {
        return causes;
    }

    public void setCauses(List<Cause> causes) {
        this.causes = causes;
    }

    public Example getExample() {
        return example;
    }

    public void setExample(Example example) {
        this.example = example;
    }
}
