package com.horsecoder.common.whuTalent.core.flow.report;

import java.util.ArrayList;
import java.util.List;

/**
 * 报告中的一条“问题发现”。
 */
public class Finding {

    /** error / warn / info */
    private String level;
    /** 问题分类，见 {@link FindingCategory} */
    private String category;
    /** 出问题的节点 id，可能为 null（链路级问题） */
    private String nodeId;
    /** 节点对应的技能名 */
    private String skill;
    /** 一句话结论 */
    private String title;
    /** 证据：异常信息、缺失的输入、空出参等 */
    private String evidence;
    /** 修复建议：照着改就能重新编排 */
    private String fix;
    /** 关联节点（如上游失败节点） */
    private List<String> related = new ArrayList<String>();

    public Finding() {
    }

    public Finding(String level, String category, String nodeId, String skill,
                   String title, String evidence, String fix) {
        this.level = level;
        this.category = category;
        this.nodeId = nodeId;
        this.skill = skill;
        this.title = title;
        this.evidence = evidence;
        this.fix = fix;
    }

    public Finding related(String nodeId) {
        this.related.add(nodeId);
        return this;
    }

    public String getLevel() {
        return level;
    }

    public void setLevel(String level) {
        this.level = level;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public String getNodeId() {
        return nodeId;
    }

    public void setNodeId(String nodeId) {
        this.nodeId = nodeId;
    }

    public String getSkill() {
        return skill;
    }

    public void setSkill(String skill) {
        this.skill = skill;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getEvidence() {
        return evidence;
    }

    public void setEvidence(String evidence) {
        this.evidence = evidence;
    }

    public String getFix() {
        return fix;
    }

    public void setFix(String fix) {
        this.fix = fix;
    }

    public List<String> getRelated() {
        return related;
    }

    public void setRelated(List<String> related) {
        this.related = related;
    }
}
