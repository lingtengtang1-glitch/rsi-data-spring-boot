package com.horsecoder.common.whuTalent.core.flow.codegen;

import javax.tools.Diagnostic;
import javax.tools.DiagnosticCollector;
import javax.tools.JavaCompiler;
import javax.tools.JavaFileObject;
import javax.tools.StandardJavaFileManager;
import javax.tools.ToolProvider;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * 运行时 Java 编译器：把一段源码字符串编译成 .class。
 * <p>
 * 依赖 JDK（不是 JRE）：{@link ToolProvider#getSystemJavaCompiler()} 在 JRE 下返回 null。
 * classpath 直接取当前进程的 {@code java.class.path}，因此工程里已有的类都能被引用。
 */
public class JavaTaskCompiler {

    /**
     * 编译源码。
     *
     * @param className 类名（不含包名，需与 public class 名一致）
     * @param source    Java 源码
     * @param workDir   工作目录，会在其下创建 src/ 与 classes/
     */
    public CompileResult compile(String className, String source, File workDir) {
        long start = System.currentTimeMillis();
        CompileResult result = new CompileResult();
        result.setClassName(className);

        File srcDir = new File(workDir, "src");
        File classDir = new File(workDir, "classes");
        if (!srcDir.exists() && !srcDir.mkdirs()) {
            return fail(result, start, "无法创建源码目录: " + srcDir.getAbsolutePath());
        }
        if (!classDir.exists() && !classDir.mkdirs()) {
            return fail(result, start, "无法创建编译输出目录: " + classDir.getAbsolutePath());
        }

        File srcFile = new File(srcDir, className + ".java");
        try {
            Files.write(srcFile.toPath(), source.getBytes(StandardCharsets.UTF_8));
        } catch (IOException e) {
            return fail(result, start, "写源码失败: " + e.getMessage());
        }
        result.setSourceFile(srcFile);

        JavaCompiler compiler = ToolProvider.getSystemJavaCompiler();
        if (compiler == null) {
            return fail(result, start,
                    "当前运行环境没有 Java 编译器（JRE）。请用 JDK 启动后端，"
                            + "或把 JDK 的 bin 目录放进 PATH。");
        }

        DiagnosticCollector<JavaFileObject> diagnostics = new DiagnosticCollector<JavaFileObject>();
        StandardJavaFileManager fileManager = compiler.getStandardFileManager(
                diagnostics, null, StandardCharsets.UTF_8);
        try {
            Iterable<? extends JavaFileObject> units = fileManager.getJavaFileObjects(srcFile);
            List<String> options = Arrays.asList(
                    "-classpath", System.getProperty("java.class.path"),
                    "-d", classDir.getAbsolutePath(),
                    "-encoding", "UTF-8",
                    // 关闭注解处理：classpath 里的 lombok 处理器在运行期加载会报错
                    "-proc:none"
            );
            Boolean ok = compiler.getTask(null, fileManager, diagnostics, options, null, units).call();
            result.setOk(Boolean.TRUE.equals(ok));
            result.setClassDir(classDir);
            result.setDiagnostics(format(diagnostics));
            result.setElapsedMs(System.currentTimeMillis() - start);
            return result;
        } catch (Exception e) {
            return fail(result, start, "编译异常: " + e.getClass().getSimpleName() + ": " + e.getMessage());
        } finally {
            try {
                fileManager.close();
            } catch (IOException ignored) {
                // 忽略
            }
        }
    }

    private CompileResult fail(CompileResult result, long start, String message) {
        result.setOk(false);
        result.setDiagnostics(message);
        result.setElapsedMs(System.currentTimeMillis() - start);
        return result;
    }

    /** 把诊断格式化成「第 N 行: 消息」的形式 */
    private static String format(DiagnosticCollector<JavaFileObject> diagnostics) {
        List<String> lines = new ArrayList<String>();
        for (Diagnostic<? extends JavaFileObject> d : diagnostics.getDiagnostics()) {
            if (d.getKind() == Diagnostic.Kind.ERROR || d.getKind() == Diagnostic.Kind.WARNING) {
                lines.add("第 " + d.getLineNumber() + " 行: " + d.getMessage(null));
            }
        }
        return lines.isEmpty() ? "" : join(lines, "\n");
    }

    private static String join(List<String> list, String sep) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < list.size(); i++) {
            if (i > 0) {
                sb.append(sep);
            }
            sb.append(list.get(i));
        }
        return sb.toString();
    }
}
