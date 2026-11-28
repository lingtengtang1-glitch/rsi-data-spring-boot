package com.horsecoder.common.whuTalent.core.flow.report;

/**
 * 问题分类。
 * <p>
 * 前 4 类是“编排问题”，可以靠改编排修复；
 * 最后一类是“技能自身问题”，改编排修不好，需要换技能或修技能。
 */
public final class FindingCategory {

    private FindingCategory() {
    }

    /** 调用的技能流程根本不存在（id / 域名 / 目录 / reference 写错） */
    public static final String SKILL_NOT_FOUND = "SKILL_NOT_FOUND";
    /** 技能存在，但入参没绑上（null / 缺字段） */
    public static final String PARAM_MISSING = "PARAM_MISSING";
    /** 技能需要的前置文件/输入不存在（通常缺上游步骤） */
    public static final String INPUT_MISSING = "INPUT_MISSING";
    /** 上游节点失败，导致本节点拿不到输入 */
    public static final String UPSTREAM_FAILED = "UPSTREAM_FAILED";
    /** 技能执行报错（技能自身问题） */
    public static final String SKILL_ERROR = "SKILL_ERROR";
    /** 执行成功但没产出结果 */
    public static final String EMPTY_OUTPUT = "EMPTY_OUTPUT";
    /** 节点没有连线（编排漏了） */
    public static final String ORPHAN_NODE = "ORPHAN_NODE";
    /** 运行环境/数据目录没配好（skill-data 找不到、脚本路径不存在） */
    public static final String CONFIG_ERROR = "CONFIG_ERROR";
    /** 其余未归类问题 */
    public static final String UNKNOWN = "UNKNOWN";
}
