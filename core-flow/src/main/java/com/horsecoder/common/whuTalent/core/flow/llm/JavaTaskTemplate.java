package com.horsecoder.common.whuTalent.core.flow.llm;

/**
 * Java 编排类的固定骨架（作为提示词的一部分给大模型）。
 * <p>
 * 模型只需要填 TODO 部分：graph() 的节点/边、run() 里的步骤调用。
 * import 与类结构固定，避免生成出无法编译的代码。
 */
public class JavaTaskTemplate {

    /** 生成骨架，{@code className} 为类名，{@code taskName} 为任务标识 */
    public static String skeleton(String className, String taskName) {
        return "import java.io.File;\n"
                + "\n"
                + "import com.horsecoder.common.whuTalent.core.flow.Skill.code.*;\n"
                + "import com.horsecoder.common.whuTalent.core.flow.Skill.code.tools.*;\n"
                + "import com.horsecoder.common.whuTalent.core.flow.bridge.SkillPaths;\n"
                + "import com.horsecoder.common.whuTalent.core.flow.report.ChainRecorder;\n"
                + "import com.horsecoder.common.whuTalent.core.flow.report.ChainReport;\n"
                + "import com.horsecoder.common.whuTalent.core.flow.task.TaskGraph;\n"
                + "import com.horsecoder.common.whuTalent.core.flow.task.TaskOrchestration;\n"
                + "\n"
                + "public class " + className + " implements TaskOrchestration {\n"
                + "\n"
                + "    public String name()  { return \"" + taskName + "\"; }\n"
                + "    public String title() { return \"【AI】在此写任务标题\"; }\n"
                + "\n"
                + "    @Override\n"
                + "    public TaskGraph graph() {\n"
                + "        return new TaskGraph(name(), title())\n"
                + "                // TODO: 每个节点一行 .node(\"节点id\", \"技能类别\", \"节点标题\")\n"
                + "                // TODO: 每条依赖一行 .edge(\"上游节点id\", \"下游节点id\")\n"
                + "                ;\n"
                + "    }\n"
                + "\n"
                + "    public ChainReport run() throws Exception {\n"
                + "        File work = new File(new File(SkillPaths.root(), \"reports\"), name());\n"
                + "        work.mkdirs();\n"
                + "\n"
                + "        ChainRecorder rec = new ChainRecorder(name(), \"v1\");\n"
                + "\n"
                + "        // TODO: 每一步一行：\n"
                + "        // String out = rec.step(\"节点id\", \"技能类别\", \"输入说明\", () -> 方法调用());\n"
                + "\n"
                + "        ChainReport report = rec.report();\n"
                + "        rec.writeReports(work);\n"
                + "        return report;\n"
                + "    }\n"
                + "}\n";
    }

    /** 允许使用的 import（写进输出要求，提醒模型不要引入别的包） */
    public static final String ALLOWED_IMPORTS =
            "java.io.File、"
            + "com.horsecoder.common.whuTalent.core.flow.Skill.code.*、"
            + "com.horsecoder.common.whuTalent.core.flow.Skill.code.tools.*、"
            + "com.horsecoder.common.whuTalent.core.flow.bridge.SkillPaths、"
            + "com.horsecoder.common.whuTalent.core.flow.report.ChainRecorder、"
            + "com.horsecoder.common.whuTalent.core.flow.report.ChainReport、"
            + "com.horsecoder.common.whuTalent.core.flow.task.TaskGraph、"
            + "com.horsecoder.common.whuTalent.core.flow.task.TaskOrchestration";

    private JavaTaskTemplate() {
    }
}
