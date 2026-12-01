package com.horsecoder.common.whuTalent.core.flow.codegen;

import com.horsecoder.common.whuTalent.core.flow.bridge.SkillPaths;
import com.horsecoder.common.whuTalent.core.flow.task.TaskOrchestration;
import com.horsecoder.common.whuTalent.core.flow.task.TaskRegistry;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import javax.annotation.PostConstruct;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;

/**
 * 启动时恢复历史生成任务。
 * <p>
 * 动态注册表在内存里，重启会丢。这里扫描 {@code skill-data/generated/<任务名>/}：
 * <ul>
 *   <li>已有 {@code classes/*.class} → 直接加载</li>
 *   <li>只有 {@code *.java} → 先编译再加载</li>
 * </ul>
 * 单个任务失败不影响启动（跳过并记录）。
 */
@Component
public class GeneratedTaskRestorer {

    @Autowired
    private TaskRegistry taskRegistry;

    private final JavaTaskCompiler compiler = new JavaTaskCompiler();
    private final DynamicTaskLoader loader = new DynamicTaskLoader();

    @PostConstruct
    public void restore() {
        File root = new File(SkillPaths.root(), "generated");
        File[] dirs = root.listFiles();
        if (dirs == null) {
            return;
        }
        for (File dir : dirs) {
            if (!dir.isDirectory()) {
                continue;
            }
            for (File javaFile : javaFiles(dir)) {
                String className = javaFile.getName().substring(0,
                        javaFile.getName().length() - ".java".length());
                try {
                    File classes = new File(dir, "classes");
                    File classFile = new File(classes, className + ".class");
                    if (!classFile.isFile()) {
                        String source = new String(Files.readAllBytes(javaFile.toPath()),
                                StandardCharsets.UTF_8);
                        CompileResult compiled = compiler.compile(className, source, dir);
                        if (!compiled.isOk()) {
                            continue;
                        }
                    }
                    TaskOrchestration task = loader.load(classes, className);
                    taskRegistry.register(task);
                } catch (Exception ignored) {
                    // 单个任务恢复失败不影响启动
                }
            }
        }
    }

    private static List<File> javaFiles(File dir) {
        List<File> list = new ArrayList<File>();
        File[] files = dir.listFiles();
        if (files == null) {
            return list;
        }
        for (File f : files) {
            if (f.isFile() && f.getName().endsWith(".java")) {
                list.add(f);
            }
        }
        return list;
    }
}
