package com.horsecoder.common.whuTalent.core.flow.experience;

import java.util.ArrayList;
import java.util.List;

/**
 * 正例经验卡：一类需求的推荐编排做法。
 */
public class ExperienceCard {

    private String id;
    private String title;
    /** 用于按需求检索的关键词（中英文都可有） */
    private List<String> keywords = new ArrayList<String>();
    /** 涉及的方法 id（与 SkillMethodCatalog 对应） */
    private List<String> skills = new ArrayList<String>();
    private List<Step> steps = new ArrayList<Step>();
    /** 图形形态描述，帮助模型理解结构 */
    private String graphShape;
    private List<String> pitfalls = new ArrayList<String>();

    /** 一个步骤 */
    public static class Step {
        private String op;
        private String why;

        public Step() {
        }

        public Step(String op, String why) {
            this.op = op;
            this.why = why;
        }

        public String getOp() {
            return op;
        }

        public void setOp(String op) {
            this.op = op;
        }

        public String getWhy() {
            return why;
        }

        public void setWhy(String why) {
            this.why = why;
        }
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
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

    public List<String> getSkills() {
        return skills;
    }

    public void setSkills(List<String> skills) {
        this.skills = skills;
    }

    public List<Step> getSteps() {
        return steps;
    }

    public void setSteps(List<Step> steps) {
        this.steps = steps;
    }

    public String getGraphShape() {
        return graphShape;
    }

    public void setGraphShape(String graphShape) {
        this.graphShape = graphShape;
    }

    public List<String> getPitfalls() {
        return pitfalls;
    }

    public void setPitfalls(List<String> pitfalls) {
        this.pitfalls = pitfalls;
    }
}
