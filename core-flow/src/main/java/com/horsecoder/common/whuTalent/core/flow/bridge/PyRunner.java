package com.horsecoder.common.whuTalent.core.flow.bridge;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * Java 调用 Python 技能脚本的桥。
 * <p>
 * 约定：脚本接收命令行参数，把结果以 JSON 打到标准输出（stdout），最后一个字段 ok 表示成功。
 * 例：{@code python tools/pptx_embed.py extract in.pptx outDir} → {@code {"ok":true,"files":[...]}}
 * <p>
 * 可配置（-D 系统属性）：
 * <ul>
 *   <li>{@code skill.python}：python 可执行文件，默认 {@code python}</li>
 *   <li>{@code skill.data}：skill-data 根目录，默认从工作目录向上查找</li>
 *   <li>{@code skill.timeout}：默认超时毫秒，默认 180000</li>
 * </ul>
 */
public final class PyRunner {

    private static final String DEFAULT_PYTHON = "python";
    private static final long DEFAULT_TIMEOUT_MS = 180000L;
    private static final int MAX_UP_LEVELS = 6;

    /** 执行脚本（默认超时） */
    public static JSONObject run(String scriptRelativePath, String... args) {
        long timeout = Long.getLong("skill.timeout", DEFAULT_TIMEOUT_MS);
        return run(scriptRelativePath, timeout, args);
    }

    /** 执行脚本并解析 stdout 的 JSON */
    public static JSONObject run(String scriptRelativePath, long timeoutMs, String... args) {
        File script = new File(dataRoot(), scriptRelativePath);
        if (!script.isFile()) {
            throw new IllegalStateException("Python 脚本不存在: " + script.getAbsolutePath());
        }
        List<String> command = new ArrayList<String>();
        command.add(pythonExecutable());
        command.add(script.getAbsolutePath());
        command.addAll(Arrays.asList(args));

        ProcessBuilder builder = new ProcessBuilder(command);
        builder.directory(dataRoot());
        builder.redirectErrorStream(true);
        Map<String, String> env = builder.environment();
        env.put("PYTHONIOENCODING", "utf-8");
        env.put("PYTHONUTF8", "1");

        Process process;
        try {
            process = builder.start();
        } catch (IOException e) {
            throw new IllegalStateException("无法启动 Python（" + pythonExecutable() + "）: " + e.getMessage(), e);
        }
        String output;
        try {
            output = readAll(process.getInputStream());
            if (!process.waitFor(timeoutMs, TimeUnit.MILLISECONDS)) {
                process.destroyForcibly();
                throw new IllegalStateException("Python 技能超时（" + timeoutMs + "ms）: " + scriptRelativePath);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            process.destroyForcibly();
            throw new IllegalStateException("Python 技能被中断: " + scriptRelativePath, e);
        } catch (IOException e) {
            process.destroyForcibly();
            throw new IllegalStateException("读取 Python 输出失败: " + e.getMessage(), e);
        }

        JSONObject result = parse(output);
        if (result == null || !result.getBooleanValue("ok")) {
            String message = result == null ? output.trim() : result.getString("error");
            throw new IllegalStateException("Python 技能执行失败(" + scriptRelativePath + "): " + message);
        }
        return result;
    }

    /** python 可执行文件 */
    public static String pythonExecutable() {
        return System.getProperty("skill.python", DEFAULT_PYTHON);
    }

    /** skill-data 根目录：优先 -Dskill.data，其次从工作目录向上查找 */
    public static File dataRoot() {
        String configured = System.getProperty("skill.data");
        if (configured != null && !configured.trim().isEmpty()) {
            return new File(configured);
        }
        File dir = new File(System.getProperty("user.dir", ".")).getAbsoluteFile();
        for (int i = 0; i < MAX_UP_LEVELS && dir != null; i++) {
            File candidate = new File(dir, "skill-data");
            if (candidate.isDirectory()) {
                return candidate;
            }
            dir = dir.getParentFile();
        }
        return new File("skill-data").getAbsoluteFile();
    }

    private static JSONObject parse(String output) {
        if (output == null) {
            return null;
        }
        String text = output.trim();
        if (text.isEmpty()) {
            return null;
        }
        int begin = text.indexOf('{');
        int end = text.lastIndexOf('}');
        if (begin < 0 || end <= begin) {
            return null;
        }
        try {
            return JSON.parseObject(text.substring(begin, end + 1));
        } catch (Exception e) {
            return null;
        }
    }

    private static String readAll(InputStream in) throws IOException {
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        byte[] chunk = new byte[8192];
        int read;
        while ((read = in.read(chunk)) > 0) {
            buffer.write(chunk, 0, read);
        }
        return new String(buffer.toByteArray(), StandardCharsets.UTF_8);
    }

    private PyRunner() {
    }
}
