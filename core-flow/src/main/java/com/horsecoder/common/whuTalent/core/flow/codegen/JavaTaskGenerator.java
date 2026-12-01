package com.horsecoder.common.whuTalent.core.flow.codegen;

import com.horsecoder.common.whuTalent.core.flow.bridge.SkillPaths;
import com.horsecoder.common.whuTalent.core.flow.llm.LlmClient;
import com.horsecoder.common.whuTalent.core.flow.llm.LlmException;
import com.horsecoder.common.whuTalent.core.flow.llm.PromptBuilder;
import com.horsecoder.common.whuTalent.core.flow.task.TaskOrchestration;
import com.horsecoder.common.whuTalent.core.flow.task.TaskRegistry;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.text.SimpleDateFormat;
import java.util.Date;

/**
 * 生成器：需求 → 提示词 → 调模型 → 编译 → 加载 → 注册。
 * <p>
 * 产物落在 {@code skill-data/generated/<任务名>/}：
 * <pre>
 * prompt.txt            实际发给模型的完整提示词（可审计）
 * Xxx.java              模型输出的源码
 * src/ classes/         编译的工作目录与产物
 * </pre>
 */
@Component
public class JavaTaskGenerator {

    @Autowired
    private LlmClient llmClient;

    @Autowired
    private PromptBuilder promptBuilder;

    @Autowired
    private TaskRegistry taskRegistry;

    private final JavaTaskCompiler compiler = new JavaTaskCompiler();
    private final DynamicTaskLoader loader = new DynamicTaskLoader();

    /** 生成并注册一个任务 */
    public GeneratedTask generate(String requirement) {
        long start = System.currentTimeMillis();
        String stamp = new SimpleDateFormat("yyyyMMdd_HHmmss").format(new Date());
        String taskName = "auto-" + stamp.replace('_', '-');
        String className = "AutoTask" + stamp;

        File workDir = new File(new File(SkillPaths.root(), "generated"), taskName);
        if (!workDir.exists() && !workDir.mkdirs()) {
            throw new IllegalStateException("无法创建目录: " + workDir.getAbsolutePath());
        }

        GeneratedTask result = new GeneratedTask();
        result.setTaskName(taskName);
        result.setClassName(className);

        // 1. 提示词（落盘可审计）
        PromptBuilder.Prompt prompt = promptBuilder.build(requirement, className, taskName);
        File promptFile = new File(workDir, "prompt.txt");
        write(promptFile, prompt.getSystem() + "\n\n===== USER =====\n\n" + prompt.getUser());
        result.setPromptPath(promptFile.getAbsolutePath());

        // 2. 调模型
        String source;
        try {
            source = llmClient.chat(prompt.getSystem(), prompt.getUser());
        } catch (LlmException e) {
            result.setOk(false);
            result.setError(e.getMessage());
            result.setElapsedMs(System.currentTimeMillis() - start);
            return result;
        }
        if (source == null || source.trim().isEmpty()) {
            result.setOk(false);
            result.setError("模型返回空内容");
            result.setElapsedMs(System.currentTimeMillis() - start);
            return result;
        }
        File sourceFile = new File(workDir, className + ".java");
        write(sourceFile, source);
        result.setSourcePath(sourceFile.getAbsolutePath());
        result.setSourceLength(source.length());

        // 3. 编译
        CompileResult compiled = compiler.compile(className, source, workDir);
        result.setCompileOk(compiled.isOk());
        result.setDiagnostics(compiled.getDiagnostics());
        result.setCompileMs(compiled.getElapsedMs());
        if (!compiled.isOk()) {
            result.setOk(false);
            result.setError("编译失败");
            result.setElapsedMs(System.currentTimeMillis() - start);
            return result;
        }

        // 4. 加载 + 注册
        try {
            TaskOrchestration task = loader.load(compiled.getClassDir(), className);
            taskRegistry.register(task);
            result.setRegistered(true);
            result.setTaskName(task.name());
            result.setOk(true);
        } catch (Exception e) {
            result.setOk(false);
            result.setError("加载失败: " + e.getClass().getSimpleName() + ": " + e.getMessage());
        }
        result.setElapsedMs(System.currentTimeMillis() - start);
        return result;
    }

    private static void write(File file, String content) {
        try {
            if (file.getParentFile() != null) {
                file.getParentFile().mkdirs();
            }
            Files.write(file.toPath(), content.getBytes(StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new IllegalStateException("写文件失败: " + file.getAbsolutePath() + " - " + e.getMessage(), e);
        }
    }
}
