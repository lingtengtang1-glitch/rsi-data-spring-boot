package com.horsecoder.common.whuTalent.core.flow.codegen;

import cc.eamon.open.flow.core.FlowEngine;
import com.horsecoder.common.whuTalent.core.flow.bridge.SkillPaths;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;

/**
 * 生成流程的持久化：把大模型生成的 flow JSON 落盘，并在启动时恢复。
 * <p>
 * 目录：{@code skill-data/generated/flows/<flowId 短名>.json}
 * <p>
 * 为什么要落盘：
 * <ul>
 *   <li>前端要画流程图，得能按 id 取到结构；重启后也要在</li>
 *   <li>生成过程可审计（文件在，就能对比不同轮次）</li>
 * </ul>
 * 只保存"生成"的流程，内置技能 flow 仍在 resources 里。
 */
@Component
public class GeneratedFlowStore {

    private static final String DIR = "generated/flows";

    /** 保存一个生成的流程；同名覆盖 */
    public File save(String flowId, String flowJson) {
        File dir = new File(SkillPaths.root(), DIR);
        if (!dir.exists() && !dir.mkdirs()) {
            throw new IllegalStateException("无法创建目录: " + dir.getAbsolutePath());
        }
        String name = shortName(flowId);
        File file = new File(dir, name + ".json");
        try {
            Files.write(file.toPath(), flowJson.getBytes(StandardCharsets.UTF_8));
            System.out.println("[GeneratedFlowStore] 已保存: " + file.getAbsolutePath());
            return file;
        } catch (Exception e) {
            throw new IllegalStateException("保存流程失败: " + e.getMessage(), e);
        }
    }

    /** 启动完成后把磁盘上的生成流程重新注册到引擎 */
    @EventListener(ApplicationReadyEvent.class)
    public void restore() {
        File dir = new File(SkillPaths.root(), DIR);
        File[] files = dir.listFiles();
        if (files == null || files.length == 0) {
            return;
        }
        int ok = 0;
        for (File f : files) {
            if (!f.isFile() || !f.getName().endsWith(".json")) {
                continue;
            }
            try {
                String json = new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8);
                FlowEngine.instance().addFlow(json);
                ok++;
            } catch (Exception e) {
                System.out.println("[GeneratedFlowStore] 恢复失败: " + f.getName() + " - " + e.getMessage());
            }
        }
        System.out.println("[GeneratedFlowStore] 启动恢复完成，成功 " + ok + " 个，当前流程数="
                + FlowEngine.instance().getFlows().size());
    }

    /** 保存生成时的原始需求，供修复环使用 */
    public void saveMeta(String flowId, String requirement) {
        if (requirement == null) {
            return;
        }
        File dir = new File(SkillPaths.root(), DIR);
        if (!dir.exists()) {
            dir.mkdirs();
        }
        File file = new File(dir, shortName(flowId) + ".meta.json");
        try {
            com.alibaba.fastjson.JSONObject meta = new com.alibaba.fastjson.JSONObject(true);
            meta.put("requirement", requirement);
            meta.put("savedAt", System.currentTimeMillis());
            Files.write(file.toPath(), meta.toJSONString().getBytes(StandardCharsets.UTF_8));
        } catch (Exception ignored) {
        }
    }

    /** 读取生成时的原始需求 */
    public String readRequirement(String flowId) {
        File file = new File(new File(SkillPaths.root(), DIR), shortName(flowId) + ".meta.json");
        if (!file.isFile()) {
            return null;
        }
        try {
            String text = new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8);
            return com.alibaba.fastjson.JSON.parseObject(text).getString("requirement");
        } catch (Exception e) {
            return null;
        }
    }

    /** 列出磁盘上已保存的流程文件 */
    public List<File> list() {
        List<File> list = new ArrayList<File>();
        File dir = new File(SkillPaths.root(), DIR);
        File[] files = dir.listFiles();
        if (files != null) {
            for (File f : files) {
                if (f.isFile() && f.getName().endsWith(".json")) {
                    list.add(f);
                }
            }
        }
        return list;
    }

    private static String shortName(String flowId) {
        int idx = flowId.lastIndexOf('/');
        return idx >= 0 ? flowId.substring(idx + 1) : flowId;
    }
}
