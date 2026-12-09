package com.horsecoder.common.whuTalent.core.flow.bridge;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * Java 调用 Python 技能脚本的桥。
 * <p>
 * 支持两种形态（skillsbench 的技能脚本两种都有）：
 * <ul>
 *   <li>{@link #runScript}：脚本模式，等价于 {@code python xxx.py arg1 arg2}，
 *       适合 {@code check_fillable_fields.py} 这类直接读 sys.argv 的脚本</li>
 *   <li>{@link #callFunction}：函数模式，import 脚本后调用其中的函数，
 *       适合 {@code extract_form_field_info.write_field_info(pdf, out)} 这类库函数</li>
 * </ul>
 * <p>
 * 可通过系统属性配置：
 * <ul>
 *   <li>{@code -Dskill.python=C:\...\python.exe} 解释器路径（默认取 PATH 里的 python）</li>
 *   <li>{@code -Dskill.timeout.sec=120} 单次调用超时</li>
 * </ul>
 */
public class PythonBridge {

    private static final int DEFAULT_TIMEOUT_SEC = 120;

    /** 函数模式的运行器：从 stdin 读 JSON 参数，import 目标脚本并调用函数 */
    private static final String RUNNER_SRC =
            "import sys, json, io, os, traceback, contextlib, importlib.util\n"
                    + "payload = json.loads(sys.stdin.read())\n"
                    + "script = payload['script']\n"
                    + "fn = payload['function']\n"
                    + "args = payload.get('args', [])\n"
                    + "sys.path.insert(0, os.path.dirname(os.path.abspath(script)))\n"
                    + "buf = io.StringIO()\n"
                    + "try:\n"
                    + "    spec = importlib.util.spec_from_file_location('skill_script', script)\n"
                    + "    mod = importlib.util.module_from_spec(spec)\n"
                    + "    with contextlib.redirect_stdout(buf):\n"
                    + "        spec.loader.exec_module(mod)\n"
                    + "        out = getattr(mod, fn)(*args)\n"
                    + "    res = {'ok': True, 'result': out, 'stdout': buf.getvalue()}\n"
                    + "except Exception as e:\n"
                    + "    res = {'ok': False, 'error': type(e).__name__ + ': ' + str(e),\n"
                    + "           'traceback': traceback.format_exc(), 'stdout': buf.getvalue()}\n"
                    + "sys.stdout.write(json.dumps(res, ensure_ascii=False, default=str))\n";

    private static volatile File runnerFile;

    private PythonBridge() {
    }

    // ==================== 对外接口 ====================

    /**
     * 脚本模式：等价于 {@code python <script> <args...>}。
     *
     * @return 脚本的 stdout（去尾空白）
     */
    public static String runScript(File script, String... args) throws PythonSkillException {
        return runScript(script, null, args);
    }

    /** 脚本模式，可指定工作目录（脚本里有相对路径时很重要） */
    public static String runScript(File script, File workDir, String... args) throws PythonSkillException {
        if (script == null || !script.isFile()) {
            throw new PythonSkillException("脚本不存在: " + (script == null ? "null" : script.getPath()), (String) null);
        }
        List<String> cmd = new ArrayList<String>();
        cmd.add(python());
        cmd.add("-X");
        cmd.add("utf8");
        cmd.add(script.getAbsolutePath());
        if (args != null) {
            cmd.addAll(Arrays.asList(args));
        }
        File dir = workDir != null ? workDir : script.getParentFile();
        return exec(cmd, dir, null).trim();
    }

    /**
     * 函数模式：import 脚本后调用其中的函数。
     *
     * @return 函数返回值（转成字符串；返回 None 时为 null）
     */
    public static String callFunction(File script, String function, Object... args) throws PythonSkillException {
        if (script == null || !script.isFile()) {
            throw new PythonSkillException("脚本不存在: " + (script == null ? "null" : script.getPath()), (String) null);
        }
        File runner;
        try {
            runner = runner();
        } catch (IOException e) {
            throw new PythonSkillException("无法准备 Python 运行器: " + e.getMessage(), e);
        }

        Map<String, Object> payload = new LinkedHashMap<String, Object>();
        payload.put("script", script.getAbsolutePath());
        payload.put("function", function);
        payload.put("args", args == null ? new Object[0] : args);
        String payloadJson = JSON.toJSONString(payload);

        List<String> cmd = new ArrayList<String>();
        cmd.add(python());
        cmd.add("-X");
        cmd.add("utf8");
        cmd.add(runner.getAbsolutePath());

        String out = exec(cmd, script.getParentFile(), payloadJson);
        JSONObject obj;
        try {
            obj = JSON.parseObject(out);
        } catch (Exception e) {
            throw new PythonSkillException("Python 返回的不是合法 JSON: " + brief(out), (String) out);
        }
        if (obj == null) {
            throw new PythonSkillException("Python 返回为空", (String) out);
        }
        if (!obj.getBooleanValue("ok")) {
            throw new PythonSkillException(obj.getString("error"), obj.getString("traceback"));
        }
        String stdout = obj.getString("stdout");
        if (stdout != null && !stdout.trim().isEmpty()) {
            System.out.println("[PythonBridge] 脚本输出: " + stdout.trim());
        }
        Object result = obj.get("result");
        if (result == null) {
            return null;
        }
        return String.valueOf(result);
    }

    /** 当前使用的 Python 解释器 */
    public static String python() {
        String p = System.getProperty("skill.python");
        if (p == null || p.trim().isEmpty()) {
            p = System.getenv("SKILL_PYTHON");
        }
        if (p == null || p.trim().isEmpty()) {
            p = "python";
        }
        return p;
    }

    /** 当前超时秒数 */
    public static int timeoutSec() {
        String s = System.getProperty("skill.timeout.sec");
        if (s != null) {
            try {
                return Integer.parseInt(s.trim());
            } catch (NumberFormatException ignored) {
                // 走默认
            }
        }
        return DEFAULT_TIMEOUT_SEC;
    }

    // ==================== 内部实现 ====================

    private static synchronized File runner() throws IOException {
        if (runnerFile == null) {
            File f = File.createTempFile("skill_runner_", ".py");
            f.deleteOnExit();
            Files.write(f.toPath(), RUNNER_SRC.getBytes(StandardCharsets.UTF_8));
            runnerFile = f;
        }
        return runnerFile;
    }

    private static String exec(List<String> cmd, File workDir, String stdin) throws PythonSkillException {
        final ProcessBuilder pb = new ProcessBuilder(cmd);
        if (workDir != null) {
            pb.directory(workDir);
        }
        pb.redirectErrorStream(true);
        pb.environment().put("PYTHONIOENCODING", "utf-8");
        pb.environment().put("PYTHONUTF8", "1");

        final Process process;
        try {
            process = pb.start();
        } catch (IOException e) {
            throw new PythonSkillException("无法启动 Python（" + python() + "）: " + e.getMessage(), e);
        }

        ScheduledExecutorService watchdog = Executors.newSingleThreadScheduledExecutor();
        Future<?> killer = watchdog.schedule(new Runnable() {
            public void run() {
                process.destroyForcibly();
            }
        }, timeoutSec(), TimeUnit.SECONDS);

        try {
            OutputStream os = process.getOutputStream();
            if (stdin != null) {
                os.write(stdin.getBytes(StandardCharsets.UTF_8));
            }
            os.flush();
            os.close();

            String out = readAll(process.getInputStream());
            int code = process.waitFor();
            if (code != 0) {
                String msg = "Python 进程退出码 " + code + "，输出: " + brief(out);
                throw new PythonSkillException(msg, out);
            }
            return out;
        } catch (IOException e) {
            throw new PythonSkillException("与 Python 进程通信失败: " + e.getMessage(), e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new PythonSkillException("调用 Python 被中断", e);
        } finally {
            killer.cancel(false);
            watchdog.shutdownNow();
        }
    }

    private static String readAll(InputStream in) throws IOException {
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int n;
        while ((n = in.read(buf)) != -1) {
            bos.write(buf, 0, n);
        }
        return new String(bos.toByteArray(), StandardCharsets.UTF_8);
    }

    /** 截断长输出，但保留尾部——Python 的异常类型通常在最后一行 */
    private static String brief(String s) {
        if (s == null) {
            return "";
        }
        String t = s.trim();
        if (t.length() <= 600) {
            return t;
        }
        return t.substring(0, 200) + "\n...\n" + t.substring(t.length() - 380);
    }

    /** 供演示/调试：把参数转成 JSON 数组字符串 */
    public static String toJsonArgs(Object... args) {
        return JSON.toJSONString(args == null ? new JSONArray() : args);
    }
}
