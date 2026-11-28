package com.horsecoder.common.whuTalent.core.test.bridge;

import com.horsecoder.common.whuTalent.core.flow.bridge.PythonBridge;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

/**
 * Java 调 Python 技能的演示。
 * <p>
 * 用真实的 skillsbench 技能脚本验证两种调用方式：
 * <ol>
 *   <li>脚本模式：check_fillable_fields.py（读 sys.argv[1]，打印结论）</li>
 *   <li>函数模式：extract_form_field_info.write_field_info(pdf, out.json)</li>
 * </ol>
 */
public class BridgeDemo {

    private static final String SKILL_DIR =
            "D:\\Projects\\tmp\\skillsbench-10\\dataset\\skills\\court-form-filling\\pdf\\scripts";
    private static final String PDF =
            "D:\\Projects\\tmp\\skillsbench-10\\dataset\\environment\\court-form-filling\\sc100-blank.pdf";

    public static void main(String[] args) throws Exception {
        System.out.println("Python 解释器: " + PythonBridge.python());
        System.out.println("超时(秒): " + PythonBridge.timeoutSec());
        System.out.println();

        // ---------- 1) 脚本模式 ----------
        System.out.println("========== 脚本模式 ==========");
        File check = new File(SKILL_DIR, "check_fillable_fields.py");
        String out1 = PythonBridge.runScript(check, PDF);
        System.out.println("check_fillable_fields.py 输出: " + out1);
        System.out.println();

        // ---------- 2) 函数模式 ----------
        System.out.println("========== 函数模式 ==========");
        File extract = new File(SKILL_DIR, "extract_form_field_info.py");
        File jsonOut = new File(System.getProperty("java.io.tmpdir"), "fields-" + System.nanoTime() + ".json");
        String ret = PythonBridge.callFunction(extract, "write_field_info", PDF, jsonOut.getAbsolutePath());
        System.out.println("write_field_info 返回值: " + ret);
        System.out.println("产物文件: " + jsonOut.getAbsolutePath() + "  存在=" + jsonOut.isFile());
        if (jsonOut.isFile()) {
            String json = new String(Files.readAllBytes(jsonOut.toPath()), StandardCharsets.UTF_8);
            System.out.println("产物内容前 400 字符:");
            System.out.println(json.length() > 400 ? json.substring(0, 400) + "..." : json);
        }
    }
}
