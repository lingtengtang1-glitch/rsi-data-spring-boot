package com.horsecoder.common.whuTalent.core.flow.bridge;

import java.io.File;

/**
 * 技能数据集的路径解析。
 * <p>
 * 目录约定（与本项目一起维护的 skill-data）：
 * <pre>
 * skill-data/
 * ├─ dataset/
 * │  ├─ dataset.json / index.json
 * │  ├─ skills/&lt;task&gt;/&lt;skill&gt;/SKILL.md + scripts/
 * │  ├─ tasks/&lt;task&gt;.md
 * │  ├─ verifier/&lt;task&gt;/
 * │  ├─ oracle/&lt;task&gt;/
 * │  └─ environment/&lt;task&gt;/
 * └─ experiment/（可选的实验结果汇总）
 * </pre>
 * <p>
 * 根目录解析优先级：
 * <ol>
 *   <li>系统属性 {@code -Dskill.dataset=&lt;skill-data 目录&gt;}</li>
 *   <li>环境变量 {@code SKILL_DATASET}</li>
 *   <li>从 {@code user.dir} 逐级向上找名为 {@code skill-data} 的目录</li>
 * </ol>
 */
public final class SkillPaths {

    private static volatile File root;

    private SkillPaths() {
    }

    /** skill-data 根目录 */
    public static File root() {
        if (root != null) {
            return root;
        }
        synchronized (SkillPaths.class) {
            if (root != null) {
                return root;
            }
            File found = fromProperty();
            if (found == null) {
                found = fromEnv();
            }
            if (found == null) {
                found = walkUp();
            }
            if (found == null) {
                found = fromCodeSource();
            }
            if (found == null) {
                throw new IllegalStateException(
                        "找不到 skill-data 目录。请设置 -Dskill.dataset=<路径> 或环境变量 SKILL_DATASET");
            }
            root = found;
            return root;
        }
    }

    /** 根目录下的 dataset 目录 */
    public static File dataset() {
        return new File(root(), "dataset");
    }

    /** 某个技能的目录：dataset/skills/&lt;task&gt;/&lt;skill&gt; */
    public static File skillDir(String task, String skill) {
        return new File(new File(new File(dataset(), "skills"), task), skill);
    }

    /** 某个技能的 scripts 目录 */
    public static File scriptsDir(String task, String skill) {
        return new File(skillDir(task, skill), "scripts");
    }

    /** 某个技能 scripts 目录下的具体脚本 */
    public static File script(String task, String skill, String fileName) {
        return new File(scriptsDir(task, skill), fileName);
    }

    /** 通用工具脚本：skill-data/tools/&lt;fileName&gt; */
    public static File tool(String fileName) {
        return new File(new File(root(), "tools"), fileName);
    }

    /** 任务题面：dataset/tasks/&lt;task&gt;.md */
    public static File taskFile(String task) {
        return new File(new File(dataset(), "tasks"), task + ".md");
    }

    /** 任务输入/运行环境目录：dataset/environment/&lt;task&gt; */
    public static File environmentDir(String task) {
        return new File(new File(dataset(), "environment"), task);
    }

    /** 任务输入文件：dataset/environment/&lt;task&gt;/&lt;fileName&gt; */
    public static File environment(String task, String fileName) {
        return new File(environmentDir(task), fileName);
    }

    /** 评分脚本：dataset/verifier/&lt;task&gt;/&lt;fileName&gt; */
    public static File verifier(String task, String fileName) {
        return new File(new File(new File(dataset(), "verifier"), task), fileName);
    }

    /** 参考解：dataset/oracle/&lt;task&gt;/&lt;fileName&gt; */
    public static File oracle(String task, String fileName) {
        return new File(new File(new File(dataset(), "oracle"), task), fileName);
    }

    /** 仅供测试：强制指定根目录 */
    public static void overrideRoot(File dir) {
        root = dir;
    }

    // ==================== 内部 ====================

    private static File fromProperty() {
        String p = System.getProperty("skill.dataset");
        return isDir(p) ? new File(p) : null;
    }

    private static File fromEnv() {
        String p = System.getenv("SKILL_DATASET");
        return isDir(p) ? new File(p) : null;
    }

    private static File walkUp() {
        File dir;
        try {
            dir = new File(System.getProperty("user.dir")).getAbsoluteFile();
        } catch (Exception e) {
            return null;
        }
        for (int i = 0; i < 8 && dir != null; i++) {
            File candidate = new File(dir, "skill-data");
            if (candidate.isDirectory()) {
                return candidate;
            }
            dir = dir.getParentFile();
        }
        return null;
    }

    /** 从当前 class 所在目录（如 core-flow/target/classes）逐级向上找 skill-data */
    private static File fromCodeSource() {
        try {
            File loc = new File(SkillPaths.class.getProtectionDomain()
                    .getCodeSource().getLocation().toURI()).getAbsoluteFile();
            File dir = loc.isDirectory() ? loc : loc.getParentFile();
            for (int i = 0; i < 8 && dir != null; i++) {
                File candidate = new File(dir, "skill-data");
                if (candidate.isDirectory()) {
                    return candidate;
                }
                dir = dir.getParentFile();
            }
        } catch (Exception ignored) {
            // 取不到就返回 null，交给上层报错
        }
        return null;
    }

    private static boolean isDir(String path) {
        if (path == null || path.trim().isEmpty()) {
            return false;
        }
        return new File(path).isDirectory();
    }
}
