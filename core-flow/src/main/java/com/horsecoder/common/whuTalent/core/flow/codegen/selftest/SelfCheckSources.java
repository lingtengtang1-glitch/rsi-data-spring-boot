package com.horsecoder.common.whuTalent.core.flow.codegen.selftest;

/**
 * 自检用的 Java 源码样本。
 * <p>
 * 用于验证「编译 → 加载 → 注册 → 执行」以及「编译错误能报出行号」。
 */
public class SelfCheckSources {

    /** 合法源码：一个最小可运行任务 */
    public static final String VALID_CLASS_NAME = "SelfCheckCompiledTask";

    public static final String VALID_SOURCE =
            "import com.horsecoder.common.whuTalent.core.flow.report.ChainRecorder;\n"
            + "import com.horsecoder.common.whuTalent.core.flow.report.ChainReport;\n"
            + "import com.horsecoder.common.whuTalent.core.flow.task.TaskGraph;\n"
            + "import com.horsecoder.common.whuTalent.core.flow.task.TaskOrchestration;\n"
            + "\n"
            + "public class SelfCheckCompiledTask implements TaskOrchestration {\n"
            + "    public String name() { return \"selfcheck-compiled-task\"; }\n"
            + "    public String title() { return \"【自检】编译加载任务\"; }\n"
            + "    public TaskGraph graph() {\n"
            + "        return new TaskGraph(name(), title())\n"
            + "                .node(\"n1-编译步骤\", \"selfcheck\", \"编译加载步骤\");\n"
            + "    }\n"
            + "    public ChainReport run() throws Exception {\n"
            + "        ChainRecorder rec = new ChainRecorder(name(), \"v1\");\n"
            + "        rec.stepOk(\"n1-编译步骤\", \"selfcheck\", \"-\", \"compiled-ok\");\n"
            + "        return rec.report();\n"
            + "    }\n"
            + "}\n";

    /** 非法源码：故意缺表达式，应报出编译错误与行号 */
    public static final String BROKEN_CLASS_NAME = "SelfCheckBrokenTask";

    public static final String BROKEN_SOURCE =
            "public class SelfCheckBrokenTask {\n"
            + "    public void broken() {\n"
            + "        int a = ;\n"
            + "    }\n"
            + "}\n";

    private SelfCheckSources() {
    }
}
