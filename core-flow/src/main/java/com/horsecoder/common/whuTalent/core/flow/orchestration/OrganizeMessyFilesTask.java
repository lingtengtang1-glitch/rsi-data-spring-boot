package com.horsecoder.common.whuTalent.core.flow.orchestration;

import com.horsecoder.common.whuTalent.core.flow.Skill.code.FlowCodeSkillOrganizeMessyFilesFileOrganizer;
import com.horsecoder.common.whuTalent.core.flow.bridge.SkillPaths;
import com.horsecoder.common.whuTalent.core.flow.report.ChainRecorder;
import com.horsecoder.common.whuTalent.core.flow.report.ChainReport;
import com.horsecoder.common.whuTalent.core.flow.task.TaskGraph;
import com.horsecoder.common.whuTalent.core.flow.task.TaskOrchestration;
import org.springframework.stereotype.Component;

import java.io.File;

/**
 * 任务：organize-messy-files —— 把一堆文档按主题归类。
 * <p>
 * 编排：主题分类归档 → 统计结果
 * <p>
 * 说明：原始任务的 100+ 篇论文不在数据集 environment 里（由镜像的 download_papers.sh 下载），
 * 这里用 skill-data/samples/organize-messy-files 下的 10 个文档演示链路。
 */
@Component
public class OrganizeMessyFilesTask implements TaskOrchestration {

    public String name() {
        return "organize-messy-files";
    }

    public String title() {
        return "整理乱文件（按主题分类）";
    }

    @Override
    public TaskGraph graph() {
        return new TaskGraph(name(), title())
                .node("n1-主题分类归档", "file-organizer", "主题分类归档")
                .node("n2-统计结果", "mapping", "统计分类结果")
                .edge("n1-主题分类归档", "n2-统计结果");
    }

    public ChainReport run() throws Exception {
        File work = new File(new File(SkillPaths.root(), "reports"), name());
        work.mkdirs();

        String src = new File(SkillPaths.root(), "samples/organize-messy-files").getAbsolutePath();
        String outDir = new File(work, "classified").getAbsolutePath();

        ChainRecorder rec = new ChainRecorder(name(), "v1");

        rec.step("n1-主题分类归档", "file-organizer", src,
                () -> FlowCodeSkillOrganizeMessyFilesFileOrganizer.organize(src, outDir));

        rec.stepOk("n2-统计结果", "mapping", outDir, summarize(outDir));

        ChainReport report = rec.report();
        rec.writeReports(work);
        return report;
    }

    /** 统计各主题目录下有多少文件 */
    private static String summarize(String dir) {
        File d = new File(dir);
        File[] subs = d.listFiles();
        if (subs == null) {
            return "输出目录为空: " + dir;
        }
        StringBuilder sb = new StringBuilder();
        int total = 0;
        for (File sub : subs) {
            if (!sub.isDirectory()) {
                continue;
            }
            File[] files = sub.listFiles();
            int n = files == null ? 0 : files.length;
            total += n;
            if (sb.length() > 0) {
                sb.append("；");
            }
            sb.append(sub.getName()).append("=").append(n);
        }
        return "共归档 " + total + " 个文件（" + sb + "）";
    }
}
